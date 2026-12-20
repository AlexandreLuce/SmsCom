package com.smscom.app.data

import java.util.UUID

/** Un bouton d'envoi de SMS préenregistré. */
data class SmsButton(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val phone: String,
    val message: String,
    val colorIndex: Int = 0,
    val enabled: Boolean = true,
)

/** Un SMS reçu d'un destinataire connu, ou envoyé par l'application. */
data class SmsEntry(
    val id: String = UUID.randomUUID().toString(),
    val phone: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val incoming: Boolean,
)

enum class SendState { SENDING, SENT, FAILED }

data class SendStatus(val state: SendState, val timestamp: Long = System.currentTimeMillis())

/**
 * Compare deux numéros en ignorant le format (espaces, indicatif +33 / 0, etc.)
 * en se basant sur les 9 derniers chiffres.
 */
fun samePhone(a: String, b: String): Boolean {
    val da = a.filter { it.isDigit() }
    val db = b.filter { it.isDigit() }
    if (da.isEmpty() || db.isEmpty()) return false
    val n = minOf(9, da.length, db.length)
    return da.takeLast(n) == db.takeLast(n)
}
