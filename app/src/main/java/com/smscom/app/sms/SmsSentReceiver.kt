package com.smscom.app.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smscom.app.data.SendState
import com.smscom.app.data.SmsRepository

/** Reçoit le résultat d'envoi de chaque partie du SMS. */
class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SmsRepository.init(context)
        val id = intent.getStringExtra(SmsSender.EXTRA_BUTTON_ID) ?: return
        val part = intent.getIntExtra(SmsSender.EXTRA_PART, 0)
        val parts = intent.getIntExtra(SmsSender.EXTRA_PARTS, 1)
        if (resultCode != Activity.RESULT_OK) {
            SmsRepository.setSendStatus(id, SendState.FAILED)
        } else if (part == parts - 1 &&
            SmsRepository.sendStatus.value[id]?.state != SendState.FAILED
        ) {
            SmsRepository.setSendStatus(id, SendState.SENT)
        }
    }
}
