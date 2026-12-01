package app.smsbombshield.core

import android.content.Context
import android.content.SharedPreferences

class ShieldPrefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("shield", Context.MODE_PRIVATE)

    var bombUntil: Long
        get() = sp.getLong("bombUntil", 0L)
        private set(value) = sp.edit().putLong("bombUntil", value).apply()

    var autoDetect: Boolean
        get() = sp.getBoolean("autoDetect", true)
        set(value) = sp.edit().putBoolean("autoDetect", value).apply()

    var rejectCalls: Boolean
        get() = sp.getBoolean("rejectCalls", true)
        set(value) = sp.edit().putBoolean("rejectCalls", value).apply()

    var allowList: Set<String>
        get() = sp.getStringSet("allowList", emptySet()) ?: emptySet()
        set(value) = sp.edit().putStringSet("allowList", value).apply()

    fun isBombActive(now: Long = System.currentTimeMillis()): Boolean = bombUntil > now

    fun activate(durationMs: Long = DEFAULT_DURATION_MS, now: Long = System.currentTimeMillis()) {
        bombUntil = now + durationMs
    }

    fun deactivate() {
        bombUntil = 0L
    }

    companion object {
        const val DEFAULT_DURATION_MS = 30 * 60_000L
    }
}
