package com.smscom.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/** Stockage local (SharedPreferences + JSON) des boutons et de l'historique. */
object SmsRepository {
    private const val PREFS = "smscom"
    private const val KEY_BUTTONS = "buttons"
    private const val KEY_ENTRIES = "entries"
    private const val KEY_LAST_SEEN = "last_seen"
    private const val MAX_ENTRIES = 200

    private lateinit var prefs: SharedPreferences

    private val _buttons = MutableStateFlow<List<SmsButton>>(emptyList())
    val buttons: StateFlow<List<SmsButton>> = _buttons.asStateFlow()

    private val _entries = MutableStateFlow<List<SmsEntry>>(emptyList())
    /** Historique, le plus récent en premier. */
    val entries: StateFlow<List<SmsEntry>> = _entries.asStateFlow()

    private val _sendStatus = MutableStateFlow<Map<String, SendStatus>>(emptyMap())
    val sendStatus: StateFlow<Map<String, SendStatus>> = _sendStatus.asStateFlow()

    private val _lastSeen = MutableStateFlow(0L)
    /** Horodatage de la dernière consultation des réponses (pour les « nouveaux »). */
    val lastSeen: StateFlow<Long> = _lastSeen.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _buttons.value = readButtons()
        _entries.value = readEntries()
        _lastSeen.value = prefs.getLong(KEY_LAST_SEEN, 0L)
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
    }

    fun setEnabled(id: String, enabled: Boolean) {
        _buttons.update { list -> list.map { if (it.id == id) it.copy(enabled = enabled) else it } }
        saveButtons()
    }

    fun buttonForPhone(phone: String): SmsButton? =
        _buttons.value.firstOrNull { samePhone(it.phone, phone) }

    // ---- Historique ----

    fun addEntry(entry: SmsEntry) {
        _entries.update { (listOf(entry) + it).take(MAX_ENTRIES) }
        saveEntries()
    }

    fun clearReplies() {
        _entries.update { list -> list.filterNot { it.incoming } }
        saveEntries()
    }

    fun deleteEntry(id: String) {
        _entries.update { list -> list.filterNot { it.id == id } }
        saveEntries()
    }

    fun markRepliesSeen() {
        val now = System.currentTimeMillis()
        _lastSeen.value = now
        prefs.edit().putLong(KEY_LAST_SEEN, now).apply()
    }

    // ---- Statut d'envoi (non persistant) ----

    fun setSendStatus(buttonId: String, state: SendState) {
        _sendStatus.update { it + (buttonId to SendStatus(state)) }
    }

    // ---- Sérialisation ----

    private fun saveButtons() {
        val arr = JSONArray()
        _buttons.value.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id); put("name", b.name); put("phone", b.phone)
                put("message", b.message); put("color", b.colorIndex); put("enabled", b.enabled)
            })
        }
        prefs.edit().putString(KEY_BUTTONS, arr.toString()).apply()
    }

    private fun readButtons(): List<SmsButton> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_BUTTONS, "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SmsButton(
                id = o.getString("id"),
                name = o.getString("name"),
                phone = o.getString("phone"),
                message = o.getString("message"),
                colorIndex = o.optInt("color", 0),
                enabled = o.optBoolean("enabled", true),
            )
        }
    }.getOrDefault(emptyList())

    private fun saveEntries() {
        val arr = JSONArray()
        _entries.value.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id); put("phone", e.phone); put("body", e.body)
                put("ts", e.timestamp); put("in", e.incoming)
            })
        }
        prefs.edit().putString(KEY_ENTRIES, arr.toString()).apply()
    }

    private fun readEntries(): List<SmsEntry> = runCatching {
        val arr = JSONArray(prefs.getString(KEY_ENTRIES, "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SmsEntry(
                id = o.getString("id"),
                phone = o.getString("phone"),
                body = o.getString("body"),
                timestamp = o.getLong("ts"),
                incoming = o.getBoolean("in"),
            )
        }
    }.getOrDefault(emptyList())
}
