package com.freeuse.mobile.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RuleBasedIntentParserTest {
    private val parser = RuleBasedIntentParser()

    @Test
    fun routesEmailToHighRiskCommunication() {
        val result = parser.parse("Send an email to the customer")
        assertEquals("communication.send", (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test
    fun routesArabicReminderToPersonalSchedule() {
        val result = parser.parse("ذكرني بالموعد")
        assertEquals("personal.schedule", (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test
    fun routesArabicAlefVariantsToCommunication() {
        val result = parser.parse("أرسل رسالة")
        assertEquals("communication.send", (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test
    fun routesDocumentRequest() {
        val result = parser.parse("Create a PDF report")
        assertEquals("document.create", (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test
    fun explicitReminderDoesNotBecomeAnImmediateSendAction() {
        val result = parser.parse("Remind me to send an email tomorrow")
        assertEquals("personal.schedule", (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test
    fun unknownEnglishRequestNeedsClarification() {
        val result = parser.parse("Pay 500 dollars")
        assertTrue(result is IntentParseResult.NeedsClarification)
        assertEquals(
            ClarificationReason.UNKNOWN_INTENT,
            (result as IntentParseResult.NeedsClarification).reason
        )
    }

    @Test
    fun unknownArabicRequestNeedsClarification() {
        val result = parser.parse("ادفع خمسمئة دولار")
        assertTrue(result is IntentParseResult.NeedsClarification)
        assertEquals(
            ClarificationReason.UNKNOWN_INTENT,
            (result as IntentParseResult.NeedsClarification).reason
        )
    }

    @Test
    fun conflictingEnglishIntentsNeedClarification() {
        val result = parser.parse("Create a PDF report and send it by email")
        assertTrue(result is IntentParseResult.NeedsClarification)
        assertEquals(
            ClarificationReason.AMBIGUOUS_INTENT,
            (result as IntentParseResult.NeedsClarification).reason
        )
    }

    @Test
    fun conflictingArabicIntentsNeedClarification() {
        val result = parser.parse("أنشئ تقريراً وأرسله بالبريد")
        assertTrue(result is IntentParseResult.NeedsClarification)
        assertEquals(
            ClarificationReason.AMBIGUOUS_INTENT,
            (result as IntentParseResult.NeedsClarification).reason
        )
    }

    @Test
    fun rejectsBlankInput() {
        assertThrows(IllegalArgumentException::class.java) { parser.parse("  ") }
    }
}
