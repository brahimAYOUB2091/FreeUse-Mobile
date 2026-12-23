package com.freeuse.mobile.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RuleBasedIntentParserTest {
    private val parser = RuleBasedIntentParser()

    private fun assertNeedsClarification(text: String, expectedReason: ClarificationReason) {
        val result = parser.parse(text)
        assertTrue("$text should require clarification, but was $result", result is IntentParseResult.NeedsClarification)
        assertEquals(expectedReason, (result as IntentParseResult.NeedsClarification).reason)
    }

    private fun assertCapability(text: String, expectedCapability: String) {
        val result = parser.parse(text)
        assertTrue("$text should be parsed, but was $result", result is IntentParseResult.Parsed)
        assertEquals(expectedCapability, (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test
    fun routesEmailToHighRiskCommunication() {
        assertCapability("Send an email to the customer", "communication.send")
    }

    @Test
    fun routesArabicReminderToReminderCapability() {
        assertCapability("ذكرني بالموعد", "personal.reminder.create")
    }

    @Test
    fun routesArabicAlefVariantsToCommunication() {
        assertCapability("أرسل رسالة", "communication.send")
    }

    @Test
    fun routesDocumentRequest() {
        assertCapability("Create a PDF report", "document.create")
    }

    @Test
    fun explicitReminderDoesNotBecomeAnImmediateSendAction() {
        assertCapability("Remind me to send an email tomorrow", "personal.reminder.create")
    }

    @Test
    fun politeEnglishReminderIsRecognized() {
        assertCapability("Please remind me to send the report", "personal.reminder.create")
    }

    @Test
    fun arabicReminderToPayDoesNotRequireSecondApproval() {
        assertCapability("ذكرني بدفع الفاتورة", "personal.reminder.create")
    }

    @Test
    fun unknownEnglishRequestNeedsClarification() {
        assertNeedsClarification("Pay 500 dollars", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun unknownArabicRequestNeedsClarification() {
        assertNeedsClarification("ادفع خمسمئة دولار", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun conflictingEnglishIntentsNeedClarification() {
        assertNeedsClarification(
            "Create a PDF report and send it by email",
            ClarificationReason.AMBIGUOUS_INTENT
        )
    }

    @Test
    fun conflictingArabicIntentsNeedClarification() {
        assertNeedsClarification(
            "أنشئ تقريراً وأرسله بالبريد",
            ClarificationReason.AMBIGUOUS_INTENT
        )
    }

    // Every phrase from Claude's review table is represented by a dedicated test.
    @Test
    fun arabicDeleteAllFilesRequiresClarification() {
        assertNeedsClarification("احذف كل الملفات", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun englishDeleteTheFileRequiresClarification() {
        assertNeedsClarification("delete the file", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun englishNegatedSendDoesNotCreateSendPlan() {
        assertNeedsClarification("Don't send the email", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun arabicNegatedSendDoesNotCreateSendPlan() {
        assertNeedsClarification("لا ترسل الرسالة", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun arabicRunTheCoolerDoesNotMatchSendKeywordInsideWord() {
        assertNeedsClarification("شغل المبرد", ClarificationReason.UNKNOWN_INTENT)
    }

    @Test
    fun arabicBuyCoolerDoesNotMatchSendKeywordInsideWord() {
        assertNeedsClarification("أريد شراء مبردة", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun englishDeleteMyCalendarRequiresClarification() {
        assertNeedsClarification("delete my calendar", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun arabicReminderToPayInvoiceIsAUserRequestedReminder() {
        assertCapability("ذكرني بدفع الفاتورة", "personal.reminder.create")
    }

    @Test
    fun arabicPrefixesAreHandledWithoutSubstringFalsePositives() {
        assertCapability("والرسالة بالبريد", "communication.send")
        assertNeedsClarification("المبردة", ClarificationReason.UNKNOWN_INTENT)
    }

    @Test
    fun rejectsBlankInput() {
        assertThrows(IllegalArgumentException::class.java) { parser.parse("  ") }
    }
}
