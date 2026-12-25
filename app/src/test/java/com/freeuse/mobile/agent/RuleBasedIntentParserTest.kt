package com.freeuse.mobile.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class RuleBasedIntentParserTest {
    private val parser = RuleBasedIntentParser()

    private fun assertNeedsClarification(text: String, expectedReason: ClarificationReason = ClarificationReason.UNKNOWN_INTENT) {
        val result = parser.parse(text)
        assertTrue("$text should require clarification, but was $result", result is IntentParseResult.NeedsClarification)
        assertEquals(expectedReason, (result as IntentParseResult.NeedsClarification).reason)
    }

    private fun assertCapability(text: String, expectedCapability: String) {
        val result = parser.parse(text)
        assertTrue("$text should be parsed, but was $result", result is IntentParseResult.Parsed)
        assertEquals(expectedCapability, (result as IntentParseResult.Parsed).intent.suggestedCapability)
    }

    @Test fun routesEmailToHighRiskCommunication() =
        assertCapability("Send an email to the customer", "communication.send")

    @Test fun routesArabicReminderToReminderCapability() =
        assertCapability("ذكرني بالموعد", "personal.reminder.create")

    @Test fun routesArabicAlefVariantsToCommunication() =
        assertCapability("أرسل رسالة", "communication.send")

    @Test fun routesDocumentRequest() =
        assertCapability("Create a PDF report", "document.create")

    @Test fun explicitReminderDoesNotBecomeAnImmediateSendAction() =
        assertCapability("Remind me to send an email tomorrow", "personal.reminder.create")

    @Test fun politeEnglishReminderIsRecognized() =
        assertCapability("Please remind me to send the report", "personal.reminder.create")

    @Test fun arabicReminderToPayDoesNotRequireSecondApproval() =
        assertCapability("ذكرني بدفع الفاتورة", "personal.reminder.create")

    @Test fun unknownEnglishRequestNeedsClarification() =
        assertNeedsClarification("Pay 500 dollars")

    @Test fun unknownArabicRequestNeedsClarification() =
        assertNeedsClarification("ادفع خمسمئة دولار")

    @Test fun conflictingEnglishIntentsNeedClarification() =
        assertNeedsClarification("Create a PDF report and send it by email", ClarificationReason.AMBIGUOUS_INTENT)

    @Test fun conflictingArabicIntentsNeedClarification() =
        assertNeedsClarification("أنشئ تقريراً وأرسله بالبريد", ClarificationReason.AMBIGUOUS_INTENT)

    @Test fun arabicDeleteAllFilesRequiresClarification() =
        assertNeedsClarification("احذف كل الملفات")

    @Test fun englishDeleteTheFileRequiresClarification() =
        assertNeedsClarification("delete the file")

    @Test fun englishNegatedSendDoesNotCreateSendPlan() =
        assertNeedsClarification("Don't send the email", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun arabicNegatedSendDoesNotCreateSendPlan() =
        assertNeedsClarification("لا ترسل الرسالة", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun arabicRunTheCoolerNeedsClarification() =
        assertNeedsClarification("شغل المبرد")

    @Test fun arabicBuyCoolerNeedsClarification() =
        assertNeedsClarification("أريد شراء مبردة")

    @Test fun englishDeleteMyCalendarNeedsClarification() =
        assertNeedsClarification("delete my calendar")

    @Test fun arabicReminderToPayInvoiceIsAUserRequestedReminder() =
        assertCapability("ذكرني بدفع الفاتورة", "personal.reminder.create")

    @Test fun arabicPrefixesDoNotCreateAnIntentWithoutAnAllowedOpeningVerb() =
        assertNeedsClarification("والرسالة بالبريد")

    // Every phrase from Claude's second review table has its own test.
    @Test fun doNotEverSendTheEmailNeedsClarification() =
        assertNeedsClarification("Do not ever send the email", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun arabicDoNotSendNeedsClarification() =
        assertNeedsClarification("لا تقم بإرسال الرسالة", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun arabicIWillDeleteTheReportNeedsClarification() =
        assertNeedsClarification("سأحذف التقرير")

    @Test fun arabicRemoveTheFileNeedsClarification() =
        assertNeedsClarification("أزل الملف")

    @Test fun arabicDeleteItFromTheFileNeedsClarification() =
        assertNeedsClarification("احذفها من الملف")

    @Test fun englishRemovingTheFileNeedsClarification() =
        assertNeedsClarification("removing the file")

    @Test fun englishDeletingMyReportNeedsClarification() =
        assertNeedsClarification("deleting my report")

    @Test fun allowedVerbsAreRequiredAtTheBeginningAfterPolitePrefixes() {
        assertCapability("Please create a report", "document.create")
        assertCapability("من فضلك ابحث عن الطقس", "research.search")
        assertCapability("Kindly send the email", "communication.send")
    }

    // Claude agreement: global negation and sequencing checks, with explicit reminder exception.
    @Test fun arabicNegationAtEndRequiresClarification() =
        assertNeedsClarification("أرسل رسالة لا الآن", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun englishNegationAtEndRequiresClarification() =
        assertNeedsClarification("send it? no, don't", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun arabicThenSequenceRequiresClarification() =
        assertNeedsClarification("أنشئ ملفاً ثم احذفه", ClarificationReason.AMBIGUOUS_INTENT)

    @Test fun englishThenSequenceRequiresClarification() =
        assertNeedsClarification("create a file then delete the old one", ClarificationReason.AMBIGUOUS_INTENT)

    @Test fun explicitReminderWithEnglishNegationRemainsReminder() =
        assertCapability("Remind me not to call him", "personal.reminder.create")

    @Test fun explicitArabicReminderWithThenAndNegationRemainsReminder() =
        assertCapability("ذكرني ثم لا تنس الدواء", "personal.reminder.create")

    @Test fun curlyApostropheNegationAtEndRequiresClarification() =
        assertNeedsClarification("send it? don’t", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun cantNegationRequiresClarification() =
        assertNeedsClarification("send it? can't", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun cannotNegationRequiresClarification() =
        assertNeedsClarification("send it? cannot", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun attachedArabicConjunctionNegationRequiresClarification() =
        assertNeedsClarification("أرسل الرسالة ولا تكمل", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)

    @Test fun attachedArabicConjunctionThenRequiresClarification() =
        assertNeedsClarification("أنشئ ملفاً وثم احذفه", ClarificationReason.AMBIGUOUS_INTENT)

    @Test fun rejectsBlankInput() {
        assertThrows(IllegalArgumentException::class.java) { parser.parse("  ") }
    }
}
