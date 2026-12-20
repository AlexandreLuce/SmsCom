package com.smscom.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.smscom.app.data.Reply
import com.smscom.app.data.SmsRepository

/**
 * Capte les SMS entrants. Seuls les messages provenant d'un numéro
 * enregistré dans un bouton sont conservés, affichés et notifiés.
 */
class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        SmsRepository.init(context)
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        messages
            .filter { it?.originatingAddress != null }
            .groupBy { it.originatingAddress!! }
            .forEach { (from, parts) ->
                // Rattachée au dernier bouton envoyé vers ce numéro.
                val button = SmsRepository.buttonForReply(from) ?: return@forEach
                val reply = Reply(
                    buttonId = button.id,
                    phone = from,
                    body = parts.joinToString("") { it.messageBody.orEmpty() },
                )
                SmsRepository.addReply(reply)
                if (!SmsRepository.appVisible) ReplyNotifier.notify(context, button, reply)
            }
    }
}
