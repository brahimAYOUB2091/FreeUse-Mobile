package com.freeuse.mobile.agent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
class RuleBasedIntentParserTest {
    private val parser = RuleBasedIntentParser()
    @Test fun routesEmailToHighRiskCommunication() {
        assertEquals("communication.send", parser.parse("Send an email to the customer").suggestedCapability)
    }
    @Test fun routesArabicReminderToPersonalSchedule() {
        assertEquals("personal.schedule", parser.parse("ذكرني بالموعد").suggestedCapability)
    }
    @Test fun routesDocumentRequest() {
        assertEquals("document.create", parser.parse("Create a PDF report").suggestedCapability)
    }
    @Test fun rejectsBlankInput() {
        assertThrows(IllegalArgumentException::class.java) { parser.parse("  ") }
    }
}
