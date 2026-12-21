package com.smscom.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/** Stockage local (SharedPreferences + JSON) des boutons et des réponses. */
object SmsRepository {
    private const val PREFS = "smscom"
    private const val KEY_BUTTONS = "buttons"
    private const val KEY_REPLIES = "entries"
    private const val KEY_LAST_SEEN = "last_seen"
    private const val KEY_LAST_SENT = "last_sent"
    private const val KEY_CONFIRM_SEND = "confirm_send"
    private const val MAX_REPLIES = 200

    private lateinit var prefs: SharedPreferences

    private val _buttons = MutableStateFlow<List<SmsButton>>(emptyList())
    val buttons: StateFlow<List<SmsButton>> = _buttons.asStateFlow()

    private val _replies = MutableStateFlow<List<Reply>>(emptyList())
    /** Réponses reçues, la plus récente en premier. */
    val replies: StateFlow<List<Reply>> = _replies.asStateFlow()

    private val _sendStatus = MutableStateFlow<Map<String, SendStatus>>(emptyMap())
    val sendStatus: StateFlow<Map<String, SendStatus>> = _sendStatus.asStateFlow()

    private val _lastSeen = MutableStateFlow(0L)
    /** Horodatage de la dernière consultation des réponses (pour les « nouvelles »). */
    val lastSeen: StateFlow<Long> = _lastSeen.asStateFlow()

    private val _confirmBeforeSend = MutableStateFlow(true)
    /** Demander une confirmation avant chaque envoi (réglage). */
    val confirmBeforeSend: StateFlow<Boolean> = _confirmBeforeSend.asStateFlow()

    fun setConfirmBeforeSend(value: Boolean) {
        _confirmBeforeSend.value = value
        prefs.edit().putBoolean(KEY_CONFIRM_SEND, value).apply()
    }

    /** Vrai lorsque l'application est affichée à l'écran. */
    @Volatile
    var appVisible: Boolean = false

    /**
     * Date du dernier envoi de chaque bouton (identifiant → horodatage), persistée :
     * sert à rattacher une réponse au bouton réellement actionné, même si
     * plusieurs boutons visent le même numéro.
     */
    private var lastSent: Map<String, Long> = emptyMap()

    /** Parties de SMS dont on attend encore l'accusé d'envoi, par bouton. */
    private val pendingParts = HashMap<String, Int>()

    @Synchronized
    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _buttons.value = readButtons()
        _replies.value = readReplies()
        _lastSeen.value = prefs.getLong(KEY_LAST_SEEN, 0L)
        lastSent = readLastSent()
        _confirmBeforeSend.value = prefs.getBoolean(KEY_CONFIRM_SEND, true)
    }

    // ---- Boutons ----

    fun upsertButton(button: SmsButton) {
        _buttons.update { list ->
            if (list.any { it.id == button.id }) list.map { if (it.id == button.id) button else it }
            else list + button
        }
        saveButtons()
    }

    fun deleteButton(id: String) {
        _buttons.update { list -> list.filterNot { it.id == id } }
        _sendStatus.update { it - id }
        saveButtons()
        if (id in lastSent) { lastSent = lastSent - id; saveLastSent() }
    }

    /** Applique un nouvel ordre d'affichage (identifiants des boutons dans l'ordre voulu). */
    fun reorderButtons(ids: List<String>) {
        _buttons.update { list ->
            val byId = list.associateBy { it.id }
            val reordered = ids.mapNotNull { byId[it] }
            reordered + list.filter { it.id !in ids } // sécurité : rien n'est perdu
        }
        saveButtons()
    }

    /** Remplace tous les boutons par ceux d'une configuration chargée. */
    fun replaceButtons(list: List<SmsButton>) {
        _buttons.value = list.distinctBy { it.id }
        _sendStatus.value = emptyMap()
        saveButtons()
    }

    /**
     * Ajoute les boutons d'une configuration chargée aux boutons existants.
     * Un bouton déjà présent (même identifiant) est mis à jour.
     */
    fun mergeButtons(list: List<SmsButton>) {
        _buttons.update { current ->
            val incoming = list.associateBy { it.id }
            current.map { incoming[it.id] ?: it } +
                list.filter { b -> current.none { it.id == b.id } }.distinctBy { it.id }
        }
        saveButtons()
    }

    /** Bouton auquel rattacher une réponse venant de [phone] (voir [pickButtonForReply]). */
    @Synchronized
    fun buttonForReply(phone: String): SmsButton? = pickButtonForReply(_buttons.value, phone, lastSent)

    /** Bouton d'une réponse : celui enregistré à la réception, sinon déduit du numéro. */
    fun buttonOf(reply: Reply): SmsButton? =
        _buttons.value.firstOrNull { it.id == reply.buttonId } ?: buttonForReply(reply.phone)

    // ---- Réponses ----

    fun addReply(reply: Reply) {
        _replies.update { (listOf(reply) + it).take(MAX_REPLIES) }
        saveReplies()
    }

    fun clearReplies() {
        _replies.value = emptyList()
        saveReplies()
    }

    fun deleteReply(id: String) {
        _replies.update { list -> list.filterNot { it.id == id } }
        saveReplies()
    }

    fun markRepliesSeen() {
        val now = System.currentTimeMillis()
        _lastSeen.value = now
        prefs.edit().putLong(KEY_LAST_SEEN, now).apply()
    }

    // ---- Statut d'envoi (non persistant) ----

    @Synchronized
    fun startSending(buttonId: String, parts: Int) {
        lastSent = lastSent + (buttonId to System.currentTimeMillis())
        saveLastSent()
        pendingParts[buttonId] = parts
        _sendStatus.update { it + (buttonId to SendStatus(SendState.SENDING)) }
    }

    /** Enregistre l'accusé d'envoi d'une partie ; « Envoyé » une fois toutes les parties parties. */
    @Synchronized
    fun onPartSent(buttonId: String, ok: Boolean) {
        if (_sendStatus.value[buttonId]?.state != SendState.SENDING) return
        if (!ok) {
            pendingParts.remove(buttonId)
            _sendStatus.update { it + (buttonId to SendStatus(SendState.FAILED)) }
            return
        }
        val left = (pendingParts[buttonId] ?: 1) - 1
        if (left > 0) {
            pendingParts[buttonId] = left
        } else {
            pendingParts.remove(buttonId)
            _sendStatus.update { it + (buttonId to SendStatus(SendState.SENT)) }
        }
    }

    @Synchronized
    fun markFailed(buttonId: String) {
        pendingParts.remove(buttonId)
        _sendStatus.update { it + (buttonId to SendStatus(SendState.FAILED)) }
    }

    // ---- Sérialisation ----

    private fun saveButtons() {
        prefs.edit().putString(KEY_BUTTONS, buttonsToJson(_buttons.value).toString()).apply()
    }

    private fun readButtons(): List<SmsButton> = runCatching {
        buttonsFromJson(JSONArray(prefs.getString(KEY_BUTTONS, "[]")))
    }.getOrDefault(emptyList())

    private fun saveLastSent() {
        val o = JSONObject()
        lastSent.forEach { (id, ts) -> o.put(id, ts) }
        prefs.edit().putString(KEY_LAST_SENT, o.toString()).apply()
    }

    private fun readLastSent(): Map<String, Long> = runCatching {
        val o = JSONObject(prefs.getString(KEY_LAST_SENT, "{}") ?: "{}")
        o.keys().asSequence().associateWith { o.getLong(it) }
    }.getOrDefault(emptyMap())

    private fun saveReplies() {
        val arr = JSONArray()
        _replies.value.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("phone", r.phone); put("body", r.body); put("ts", r.timestamp)
                r.buttonId?.let { put("button", it) }
            })
        }
        prefs.edit().putString(KEY_REPLIES, arr.toString()).apply()
    }

    private fun readReplies(): List<Reply> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_REPLIES, "[]"))
        (0 until arr.length())
            .map { arr.getJSONObject(it) }
            // La version 1.0 enregistrait aussi les SMS envoyés (« in » = false) : on les ignore.
            .filter { it.optBoolean("in", true) }
            .map { o ->
                Reply(
                    id = o.getString("id"),
                    buttonId = o.optString("button").ifBlank { null },
                    phone = o.getString("phone"),
                    body = o.getString("body"),
                    timestamp = o.getLong("ts"),
                )
            }
    }.getOrDefault(emptyList())
}
