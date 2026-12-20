package com.smscom.app.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smscom.app.data.SmsRepository

/** Reçoit l'accusé d'envoi de chaque partie du SMS. */
class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SmsRepository.init(context)
        val id = intent.getStringExtra(SmsSender.EXTRA_BUTTON_ID) ?: return
        SmsRepository.onPartSent(id, ok = resultCode == Activity.RESULT_OK)
    }
}
