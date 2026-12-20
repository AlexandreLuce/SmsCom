package com.smscom.app.sms

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.smscom.app.MainActivity
import com.smscom.app.R
import com.smscom.app.data.Reply
import com.smscom.app.data.SmsButton
import com.smscom.app.ui.theme.buttonColor

/** Notification affichée quand un destinataire répond. */
object ReplyNotifier {
    private const val CHANNEL_ID = "replies"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Réponses", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Réponses reçues des destinataires de vos boutons"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun notify(context: Context, button: SmsButton, reply: Reply) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(buttonColor(button.colorIndex).toArgb())
            .setContentTitle(button.name)
            .setContentText(reply.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reply.body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setWhen(reply.timestamp)
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        // Une notification par bouton : une nouvelle réponse remplace la précédente.
        NotificationManagerCompat.from(context).notify(button.id.hashCode(), notification)
    }

    fun cancelAll(context: Context) = NotificationManagerCompat.from(context).cancelAll()
}
