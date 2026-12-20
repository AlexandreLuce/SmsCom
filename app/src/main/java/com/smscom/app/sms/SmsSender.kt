package com.smscom.app.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import com.smscom.app.data.SendState
import com.smscom.app.data.SmsButton
import com.smscom.app.data.SmsEntry
import com.smscom.app.data.SmsRepository
import java.util.concurrent.atomic.AtomicInteger

object SmsSender {
    const val ACTION_SENT = "com.smscom.app.SMS_SENT"
    const val EXTRA_BUTTON_ID = "button_id"
    const val EXTRA_PART = "part"
    const val EXTRA_PARTS = "parts"

    private val requestCodes = AtomicInteger((System.currentTimeMillis() % 100_000).toInt())

    fun send(context: Context, button: SmsButton) {
        SmsRepository.setSendStatus(button.id, SendState.SENDING)
        try {
            val sms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION") SmsManager.getDefault()
            }
            val parts = sms.divideMessage(button.message)
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            parts.indices.forEach { i ->
                val intent = Intent(context, SmsSentReceiver::class.java).apply {
                    action = ACTION_SENT
                    putExtra(EXTRA_BUTTON_ID, button.id)
                    putExtra(EXTRA_PART, i)
                    putExtra(EXTRA_PARTS, parts.size)
                }
                sentIntents += PendingIntent.getBroadcast(
                    context, requestCodes.incrementAndGet(), intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT,
                )
            }
            val dest = button.phone.filter { it.isDigit() || it == '+' }
            if (parts.size == 1) {
                sms.sendTextMessage(dest, null, button.message, sentIntents[0], null)
            } else {
                sms.sendMultipartTextMessage(dest, null, parts, sentIntents, null)
            }
            SmsRepository.addEntry(SmsEntry(phone = button.phone, body = button.message, incoming = false))
        } catch (e: Exception) {
            SmsRepository.setSendStatus(button.id, SendState.FAILED)
        }
    }
}
