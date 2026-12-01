package app.smsbombshield.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        // Multipart messages arrive as several parts from one sender.
        val bySender = messages.groupBy { it.originatingAddress.orEmpty() }
            .mapValues { (_, parts) -> parts.joinToString("") { it.messageBody.orEmpty() } }

        val pending = goAsync()
        val engine = ShieldEngine(context.applicationContext)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                bySender.forEach { (sender, body) -> engine.onSms(sender, body) }
            } finally {
                pending.finish()
            }
        }
    }
}
