package app.smsbombshield.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Call rejection for phones where another app (for example Truecaller) holds the call-screening role.
 * Does nothing when this app holds the role, because [BombCallScreeningService] handles calls then.
 */
class CallStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        if (intent.getStringExtra(TelephonyManager.EXTRA_STATE) != TelephonyManager.EXTRA_STATE_RINGING) return
        // Android sends RINGING first without a number, then again with it.
        @Suppress("DEPRECATION")
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: return
        val app = context.applicationContext
        if (CallSetup.hasRole(app) || !CallSetup.hasPhonePermissions(app)) return

        val now = System.currentTimeMillis()
        synchronized(Companion) {
            if (number == lastNumber && now - lastAt < DEDUP_MS) return
            lastNumber = number
            lastAt = now
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (ShieldEngine(app).onCall(number)) {
                    try {
                        app.getSystemService(TelecomManager::class.java).endCall()
                    } catch (_: SecurityException) {
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val DEDUP_MS = 4_000L
        var lastNumber: String? = null
        var lastAt = 0L
    }
}
