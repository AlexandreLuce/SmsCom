package com.smscom.app.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import com.smscom.app.data.SmsButton
import com.smscom.app.data.SmsRepository
import java.util.concurrent.atomic.AtomicInteger

object SmsSender {
    const val ACTION_SENT = "com.smscom.app.SMS_SENT"
    const val EXTRA_BUTTON_ID = "button_id"

    private val requestCodes = AtomicInteger((System.currentTimeMillis() % 100_000).toInt())

    fun send(context: Context, button: SmsButton) {
        try {
            val sms: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION") SmsManager.getDefault()
            } ?: error("SMS indisponible")
            val dest = button.phone.filter { it.isDigit() || it == '+' }
            val parts = sms.divideMessage(button.message)
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            repeat(parts.size) {
                val intent = Intent(context, SmsSentReceiver::class.java)
                    .setAction(ACTION_SENT)
                    .putExtra(EXTRA_BUTTON_ID, button.id)
                sentIntents += PendingIntent.getBroadcast(
                    context, requestCodes.incrementAndGet(), intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT,
                )
            }
            SmsRepository.startSending(button.id, parts.size)
            if (parts.size == 1) {
                sms.sendTextMessage(dest, null, button.message, sentIntents[0], null)
            } else {
                sms.sendMultipartTextMessage(dest, null, parts, sentIntents, null)
            }
        } catch (e: Exception) {
            SmsRepository.markFailed(button.id)
        }
    }
}
