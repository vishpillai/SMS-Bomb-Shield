package app.smsbombshield.system

import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.smsbombshield.core.AllowList
import app.smsbombshield.core.KnownBanks
import app.smsbombshield.core.ShieldPrefs

/** Dismisses default-SMS-app notifications while Bomb Mode is on. Messages stay in the inbox. */
class SmsNotificationSilencer : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val prefs = ShieldPrefs(applicationContext)
        if (!prefs.isBombActive()) return
        if (sbn.packageName != Telephony.Sms.getDefaultSmsPackage(applicationContext)) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        if (KnownBanks.isBankSender(title)) return
        if (AllowList.matches(title, prefs.allowList)) return
        if (ContactChecker.isContact(applicationContext, title)) return

        cancelNotification(sbn.key)
    }
}
