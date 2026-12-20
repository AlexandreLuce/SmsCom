package com.smscom.app

import android.app.Application
import com.smscom.app.data.SmsRepository

class SmsComApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SmsRepository.init(this)
    }
}
