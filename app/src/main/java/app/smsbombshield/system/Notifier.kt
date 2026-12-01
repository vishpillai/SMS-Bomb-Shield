package app.smsbombshield.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

object Notifier {
    private const val CHANNEL_ALERTS = "alerts"
    private const val ID_BOMB_MODE = 1
    private const val ID_FRAUD = 2

    fun bombModeStarted(context: Context) = post(
        context, ID_BOMB_MODE, "Bomb Mode is ON",
        "Flood detected. Unknown calls are rejected and SMS alerts are silenced.",
    )

    fun fraudAlert(context: Context, sender: String) = post(
        context, ID_FRAUD, "Bank or login message during a flood",
        "$sender sent a sensitive message while you are being flooded. " +
            "If you did not start this, someone may be trying to take over an account. Do not share any OTP.",
    )

    private fun post(context: Context, id: Int, title: String, text: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, "Shield alerts", NotificationManager.IMPORTANCE_HIGH),
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
