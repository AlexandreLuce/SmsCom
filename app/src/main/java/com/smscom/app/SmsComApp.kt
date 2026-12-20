package com.smscom.app

import android.app.Application
import com.smscom.app.data.SmsRepository
import com.smscom.app.sms.ReplyNotifier

class SmsComApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SmsRepository.init(this)
        ReplyNotifier.createChannel(this)
    }
}
