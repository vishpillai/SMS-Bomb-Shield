package app.smsbombshield.system

import android.content.Context
import app.smsbombshield.core.AllowList
import app.smsbombshield.core.FloodConfig
import app.smsbombshield.core.FloodDetector
import app.smsbombshield.core.KnownBanks
import app.smsbombshield.core.Sample
import app.smsbombshield.core.SensitiveSmsClassifier
import app.smsbombshield.core.ShieldPrefs
import app.smsbombshield.data.AppDatabase
import app.smsbombshield.data.BombEvent
import app.smsbombshield.data.EventType

/** Decides what to do with each incoming SMS or call. */
class ShieldEngine(private val context: Context) {
    private val prefs = ShieldPrefs(context)
    private val dao = AppDatabase.get(context).events()

    suspend fun onSms(sender: String, body: String, now: Long = System.currentTimeMillis()) {
        // Known bank headers always pass through: never counted, never silenced.
        if (KnownBanks.isBankSender(sender)) return
        if (AllowList.matches(sender, prefs.allowList)) return
        if (ContactChecker.isContact(context, sender)) return

        val wasActive = prefs.isBombActive(now)
        val sensitive = SensitiveSmsClassifier.isSensitive(sender, body)
        dao.insert(BombEvent(0, now, EventType.SMS, sender, body.take(MAX_BODY), sensitive, wasActive))

        val active = evaluateFlood(now)
        if (active && sensitive) Notifier.fraudAlert(context, sender)
    }

    /** Returns true when the call should be rejected. */
    suspend fun onCall(number: String, now: Long = System.currentTimeMillis()): Boolean {
        if (AllowList.matches(number, prefs.allowList)) return false
        if (ContactChecker.isContact(context, number)) return false

        // The call is judged before it is stored, so it is passed in as a pending sample.
        val flooded = evaluateFlood(now, Sample(now, number))
        val reject = prefs.rejectCalls && flooded
        dao.insert(BombEvent(0, now, EventType.CALL, number.ifBlank { "Unknown" }, null, false, reject))
        return reject
    }

    /** Starts Bomb Mode when auto-detect is on and the recent event count crosses the threshold. */
    private suspend fun evaluateFlood(now: Long, pending: Sample? = null): Boolean {
        if (prefs.isBombActive(now)) return true
        if (!prefs.autoDetect) return false
        val config = FloodConfig()
        val stored = dao.since(now - config.windowMs).map { Sample(it.timestamp, it.sender) }
        if (!FloodDetector.isFlood(stored + listOfNotNull(pending), now, config)) return false
        prefs.activate(now = now)
        Notifier.bombModeStarted(context)
        return true
    }

    private companion object {
        const val MAX_BODY = 300
    }
}
