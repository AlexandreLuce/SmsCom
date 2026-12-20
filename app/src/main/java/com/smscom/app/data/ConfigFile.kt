package com.smscom.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Enregistrement / chargement de la configuration des boutons dans un fichier JSON
 * choisi par l'utilisateur (téléphone, carte SD, Google Drive…).
 */
object ConfigFile {
    private const val FORMAT = "SmsCom"
    private const val VERSION = 1

    /** Nom de fichier proposé, ex. « SmsCom-boutons-2026-12-20.json ». */
    fun suggestedName(): String =
        "SmsCom-boutons-${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())}.json"

    fun toJson(buttons: List<SmsButton>): String = JSONObject().apply {
        put("format", FORMAT)
        put("version", VERSION)
        put("exportedAt", System.currentTimeMillis())
        put("buttons", buttonsToJson(buttons))
    }.toString(2)

    /**
     * Lit un fichier de configuration. Accepte l'objet complet ou une simple liste
     * de boutons. Lève une exception si le contenu n'est pas valide.
     */
    fun fromJson(text: String): List<SmsButton> {
        val trimmed = text.trim()
        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed)
        else JSONObject(trimmed).getJSONArray("buttons")
        val buttons = buttonsFromJson(arr)
        require(buttons.all { it.name.isNotBlank() && it.phone.isNotBlank() && it.message.isNotBlank() }) {
            "Bouton incomplet"
        }
        return buttons
    }

    fun write(context: Context, uri: Uri, buttons: List<SmsButton>) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(toJson(buttons).toByteArray(Charsets.UTF_8))
        } ?: error("Impossible d'écrire le fichier")
    }

    fun read(context: Context, uri: Uri): List<SmsButton> {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            // Garde-fou : une configuration fait quelques Ko au plus.
            val bytes = input.readBytes()
            require(bytes.size < 2_000_000) { "Fichier trop volumineux" }
            bytes.toString(Charsets.UTF_8)
        } ?: error("Impossible de lire le fichier")
        return fromJson(text)
    }
}

internal fun buttonsToJson(buttons: List<SmsButton>): JSONArray = JSONArray().apply {
    buttons.forEach { b ->
        put(JSONObject().apply {
            put("id", b.id); put("name", b.name); put("phone", b.phone)
            put("message", b.message); put("color", b.colorIndex)
        })
    }
}

internal fun buttonsFromJson(arr: JSONArray): List<SmsButton> = List(arr.length()) { i ->
    val o = arr.getJSONObject(i)
    SmsButton(
        id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
        name = o.getString("name"),
        phone = o.getString("phone"),
        message = o.getString("message"),
        colorIndex = o.optInt("color", 0),
    )
}
