package app.smsbombshield.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloodDetectorTest {
    private val now = 1_000_000_000L

    private fun burst(count: Int, ageMs: Long) =
        (0 until count).map { Sample(now - ageMs + it, "S$it") }

    @Test fun triggersAtThresholdInsideWindow() {
        assertTrue(FloodDetector.isFlood(burst(10, 60_000), now))
    }

    @Test fun staysOffBelowThreshold() {
        assertFalse(FloodDetector.isFlood(burst(9, 60_000), now))
    }

    @Test fun ignoresEventsOlderThanWindow() {
        assertFalse(FloodDetector.isFlood(burst(20, 6 * 60_000), now))
    }

    @Test fun countsRepeatedSingleSender() {
        val samples = (0 until 10).map { Sample(now - 1_000L * it, "+911234567890") }
        assertTrue(FloodDetector.isFlood(samples, now))
    }
}

class ClassifierTest {
    @Test fun flagsBankAndLoginMessages() {
        assertTrue(SensitiveSmsClassifier.isSensitive("Rs 5000 debited from A/c XX1234"))
        assertTrue(SensitiveSmsClassifier.isSensitive("123456 is your OTP to login to Swiggy"))
    }

    @Test fun ignoresPlainText() {
        assertFalse(SensitiveSmsClassifier.isSensitive("Happy birthday, see you soon!"))
    }

    @Test fun allowListMatchesCaseInsensitiveSubstring() {
        assertTrue(AllowList.matches("VM-HDFCBK", setOf("hdfcbk")))
        assertFalse(AllowList.matches("VM-SWIGGY", setOf("hdfcbk", " ")))
    }
}
