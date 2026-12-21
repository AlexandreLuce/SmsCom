package com.smscom.app.data

import java.util.UUID

/** Un bouton d'envoi de SMS préenregistré. */
data class SmsButton(
    val id: String = newId(),
    val name: String,
    val phone: String,
    val message: String,
    val colorIndex: Int = 0,
) {
    companion object {
        fun newId(): String = UUID.randomUUID().toString()
    }
}

/** Une réponse (SMS reçu) d'un destinataire enregistré dans un bouton. */
data class Reply(
    val id: String = UUID.randomUUID().toString(),
    /** Bouton auquel la réponse est rattachée (déterminé à la réception). */
    val buttonId: String? = null,
    val phone: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
)

enum class SendState { SENDING, SENT, FAILED }

data class SendStatus(val state: SendState, val timestamp: Long = System.currentTimeMillis())

/** Conserve uniquement les chiffres d'un numéro. */
private fun digits(s: String) = s.filter { it.isDigit() }

/**
 * Indique si deux numéros désignent le même correspondant, quel que soit le
 * format (espaces, « 06… » ou « +33 6… »). Les numéros complets sont comparés
 * sur leurs 9 derniers chiffres ; les numéros courts doivent être identiques.
 */
fun samePhone(a: String, b: String): Boolean {
    val da = digits(a)
    val db = digits(b)
    if (da.isEmpty() || db.isEmpty()) return false
    if (da.length < 9 || db.length < 9) return da == db
    return da.takeLast(9) == db.takeLast(9)
}

/**
 * Détermine le bouton auquel rattacher une réponse venant de [phone].
 * Plusieurs boutons peuvent viser le même numéro : on retient celui qui a été
 * envoyé le plus récemment ([lastSent] : identifiant du bouton → horodatage),
 * sinon le premier bouton correspondant.
 */
fun pickButtonForReply(buttons: List<SmsButton>, phone: String, lastSent: Map<String, Long>): SmsButton? {
    val candidates = buttons.filter { samePhone(it.phone, phone) }
    return candidates.maxByOrNull { lastSent[it.id] ?: 0L }
        ?.takeIf { (lastSent[it.id] ?: 0L) > 0L }
        ?: candidates.firstOrNull()
}

/**
 * Mise en forme lisible d'un numéro français pour l'affichage :
 * « 0612345678 » → « 06 12 34 56 78 », « +33612345678 » → « +33 6 12 34 56 78 ».
 * Les autres formats sont laissés tels quels.
 */
fun formatPhone(raw: String): String {
    val trimmed = raw.trim()
    val d = trimmed.filter { it.isDigit() }
    return when {
        trimmed.startsWith("+33") && d.length == 11 ->
            "+33 ${d[2]} " + d.substring(3).chunked(2).joinToString(" ")
        !trimmed.startsWith("+") && d.length == 10 && d.startsWith("0") ->
            d.chunked(2).joinToString(" ")
        else -> trimmed
    }
}

private const val GSM_CHARS =
    "@£\$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?" +
        "¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà"
private const val GSM_EXT_CHARS = "^{}\\[~]|€\u000C"

/** Estime le nombre de SMS nécessaires (alphabet GSM 7 bits ou Unicode). */
fun smsSegments(text: String): Int {
    if (text.isEmpty()) return 1
    val gsm = text.all { it in GSM_CHARS || it in GSM_EXT_CHARS }
    return if (gsm) {
        val len = text.sumOf { if (it in GSM_EXT_CHARS) 2L else 1L }.toInt()
        if (len <= 160) 1 else (len + 152) / 153
    } else {
        val len = text.length // unités UTF-16, comme l'encodage UCS-2 des SMS
        if (len <= 70) 1 else (len + 66) / 67
    }
}
