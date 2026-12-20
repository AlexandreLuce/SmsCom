package com.smscom.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.smscom.app.data.SmsEntry
import com.smscom.app.data.SmsRepository

/**
 * Capte les SMS entrants. Seuls les messages provenant d'un numéro
 * enregistré dans un bouton sont conservés et affichés.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        SmsRepository.init(context)
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        messages
            .filter { it.originatingAddress != null }
            .groupBy { it.originatingAddress!! }
            .forEach { (from, parts) ->
                if (SmsRepository.buttonForPhone(from) == null) return@forEach
                val body = parts.joinToString("") { it.messageBody ?: "" }
                val ts = System.currentTimeMillis()
                SmsRepository.addEntry(
                    SmsEntry(phone = from, body = body, timestamp = ts, incoming = true)
                )
            }
    }
}
