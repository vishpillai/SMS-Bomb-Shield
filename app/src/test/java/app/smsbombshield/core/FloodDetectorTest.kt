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

class KnownBanksTest {
    @Test fun recognisesBankHeaders() {
        listOf("VM-HDFCBK", "AD-ICICIB-S", "JD-SBIINB", "AX-AXISBK", "VK-KOTAKB-T", "CP-PNBSMS", "SBIUPI")
            .forEach { assertTrue(it, KnownBanks.isBankSender(it)) }
    }

    @Test fun rejectsEverythingElse() {
        // Senders seen in a real flood, plus spoof attempts that only mention a bank.
        listOf(
            "JK-BIGBKT-S", "CP-BLSTN-S", "VM-MESHOT-S", "AX-ALNLGN-T", "JD-LSMEAT-S", "CP-RCLABL-S",
            "TX-MSILAS-S", "VM-APNAEM-T", "JX-BHLOTP-S", "+919876543210", "HDFC Bank", "BOBBLE", "",
        ).forEach { assertFalse(it, KnownBanks.isBankSender(it)) }
    }
}

class ClassifierTest {
    @Test fun flagsBankMessages() {
        assertTrue(SensitiveSmsClassifier.isSensitive("VM-HDFCBK", "Rs 5000 debited from A/c XX1234"))
        assertTrue(SensitiveSmsClassifier.isSensitive("AD-ICICIB", "123456 is your OTP for txn of Rs 500"))
        assertTrue(SensitiveSmsClassifier.isSensitive("JK-ABCDEF", "Rs 200 credited to a/c XX9876 via UPI"))
    }

    @Test fun ignoresOtpsAndPromosFromOtherServices() {
        assertFalse(SensitiveSmsClassifier.isSensitive("VM-SWIGGY", "123456 is your OTP to login to Swiggy"))
        assertFalse(SensitiveSmsClassifier.isSensitive("AX-AMAZON", "Your account password reset code is 4821"))
        assertFalse(SensitiveSmsClassifier.isSensitive("BP-FLIPKT", "Payment of Rs 499 received. Pay with UPI next time!"))
        assertFalse(SensitiveSmsClassifier.isSensitive("VK-SWIGGY", "Rs 50 cashback credited to your wallet"))
        assertFalse(SensitiveSmsClassifier.isSensitive("+919999999999", "Happy birthday, see you soon!"))
    }

    @Test fun allowListMatchesCaseInsensitiveSubstring() {
        assertTrue(AllowList.matches("VM-HDFCBK", setOf("hdfcbk")))
        assertFalse(AllowList.matches("VM-SWIGGY", setOf("hdfcbk", " ")))
    }
}
