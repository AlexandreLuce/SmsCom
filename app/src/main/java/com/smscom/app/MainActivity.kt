package com.smscom.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.smscom.app.data.SmsRepository
import com.smscom.app.sms.ReplyNotifier
import com.smscom.app.ui.HomeScreen
import com.smscom.app.ui.theme.SmsComTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmsComTheme {
                HomeScreen()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        SmsRepository.appVisible = true
        // Les réponses sont visibles dans l'application : inutile de garder les notifications.
        ReplyNotifier.cancelAll(this)
    }

    override fun onStop() {
        super.onStop()
        SmsRepository.appVisible = false
        SmsRepository.markRepliesSeen()
    }
}
