package app.smsbombshield.core

data class Sample(val timestamp: Long, val sender: String)

data class FloodConfig(
    val threshold: Int = 10,
    val windowMs: Long = 5 * 60_000L,
)

object FloodDetector {
    /** True when at least [FloodConfig.threshold] events landed inside the trailing window ending at [now]. */
    fun isFlood(samples: List<Sample>, now: Long, config: FloodConfig = FloodConfig()): Boolean {
        val from = now - config.windowMs
        return samples.count { it.timestamp in from..now } >= config.threshold
    }
}
