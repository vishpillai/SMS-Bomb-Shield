package app.smsbombshield.system

import app.smsbombshield.data.BombEvent
import app.smsbombshield.data.EventType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvidenceExporterTest {
    private fun row(sender: String) =
        EvidenceExporter.toCsv(listOf(BombEvent(1, 0L, EventType.CALL, sender, null, false, true)))

    @Test fun keepsPhoneNumbersIntact() {
        assertTrue(row("+912235282642").contains("\"+912235282642\""))
    }

    @Test fun neutralisesFormulaSenders() {
        assertTrue(row("=HYPERLINK(\"x\")").contains("\"'=HYPERLINK"))
        assertFalse(row("-cmd").contains("\"-cmd\""))
    }
}
