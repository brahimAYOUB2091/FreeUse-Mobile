package com.freeuse.mobile.agent

class RuleBasedIntentParser : IntentParser {
    private data class IntentRule(
        val capabilityId: String,
        val keywords: List<String>
    )

    private val rules = listOf(
        IntentRule(
            "communication.send",
            listOf("email", "e-mail", "send", "reply", "message", "رسالة", "بريد", "ارسل", "رد")
        ),
        IntentRule(
            "document.create",
            listOf("document", "pdf", "report", "file", "ملف", "مستند", "تقرير")
        ),
        IntentRule(
            "research.search",
            listOf("research", "search", "find", "بحث", "ابحث")
        ),
        IntentRule(
            "personal.schedule",
            listOf("schedule", "calendar", "appointment", "موعد", "جدول")
        ),
        IntentRule(
            "personal.reminder.create",
            listOf("تذكير")
        ),
        IntentRule(
            "task.organize",
            listOf("organize", "sort", "رتب", "نظم")
        )
    )

    private val destructiveOrPaymentEnglish =
        Regex("""\b(delete|remove|erase|pay|purchase|buy)\b""")
    private val negatedCommunicationEnglish =
        Regex("""\b(?:don't|do not|never|cannot|can't)\s+(?:send|email|reply|message)\b""")

    private val destructiveOrPaymentArabic = setOf(
        "احذف", "حذف", "امسح", "الغ", "ادفع", "دفع", "اشتري", "شراء"
    )
    private val communicationArabic = setOf("ارسل", "ترسل", "ابعث", "تبعت", "رد")
    private val negationArabic = setOf("لا", "لم", "لن", "ما")

    override fun parse(userText: String): IntentParseResult {
        val original = userText.trim()
        require(original.isNotEmpty()) { "Please enter a task first." }

        val normalized = normalize(original)
        val tokens = arabicTokens(normalized)

        // Explicit reminders are user-authorized scheduling requests. Their payload
        // must not be reinterpreted as an immediate send, payment, or delete action.
        if (startsWithExplicitReminder(normalized)) {
            return parsed(original, "personal.reminder.create")
        }

        if (isNegatedCommunication(normalized, tokens) ||
            destructiveOrPaymentEnglish.containsMatchIn(normalized) ||
            tokens.any { stripKnownArabicPrefixes(it) in destructiveOrPaymentArabic }
        ) {
            return clarification(original, ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
        }

        val matches = rules.filter { rule ->
            rule.keywords.any { keyword -> containsKeyword(normalized, keyword) }
        }

        return when (matches.size) {
            0 -> clarification(original, ClarificationReason.UNKNOWN_INTENT)
            1 -> parsed(original, matches.single().capabilityId)
            else -> clarification(original, ClarificationReason.AMBIGUOUS_INTENT)
        }
    }

    private fun parsed(original: String, capabilityId: String) =
        IntentParseResult.Parsed(
            ParsedIntent(
                originalText = original,
                goal = original,
                suggestedCapability = capabilityId,
                confidence = 0.9
            )
        )

    private fun clarification(
        original: String,
        reason: ClarificationReason
    ): IntentParseResult.NeedsClarification {
        val arabic = original.any { it in '\u0600'..'\u06FF' }
        val question = when (reason) {
            ClarificationReason.UNKNOWN_INTENT ->
                if (arabic) "ما الذي تريد من FreeUse فعله تحديداً؟"
                else "What would you like FreeUse to do?"
            ClarificationReason.AMBIGUOUS_INTENT ->
                if (arabic) "هل يمكنك توضيح الإجراء المقصود؟ يبدو أن الطلب يحتمل أكثر من نوع مهمة."
                else "Could you clarify the intended action? This request matches more than one task type."
            ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION ->
                if (arabic) "هل يمكنك توضيح طلبك؟ لا أستطيع افتراض تنفيذ حذف أو دفع أو إجراء منفي."
                else "Could you clarify? I will not infer a delete, payment, or negated action."
        }
        return IntentParseResult.NeedsClarification(original, reason, question)
    }

    private fun startsWithExplicitReminder(text: String): Boolean {
        val withoutPolitePrefix = text
            .removePrefix("please ")
            .removePrefix("could you ")
            .removePrefix("can you ")
        val prefixes = listOf(
            "remind me",
            "remember to",
            "set a reminder",
            "ذكرني",
            "تذكرني",
            "لا تنسى",
            "لا تنس"
        )
        return prefixes.any { withoutPolitePrefix.startsWith(it) }
    }

    private fun isNegatedCommunication(text: String, tokens: List<String>): Boolean {
        if (negatedCommunicationEnglish.containsMatchIn(text)) return true
        return tokens.indices.any { index ->
            tokens[index] in negationArabic &&
                tokens.drop(index + 1).take(3).any { it in communicationArabic }
        }
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        val isArabic = keyword.any { it in '\u0600'..'\u06FF' }
        if (isArabic) {
            return arabicTokens(text).any { token -> stripKnownArabicPrefixes(token) == keyword }
        }

        val pattern = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(keyword)}(?![\\p{L}\\p{N}])")
        return pattern.containsMatchIn(text)
    }

    private fun arabicTokens(text: String): List<String> =
        text.split(Regex("[^\\p{IsArabic}\\p{IsDigit}]+")).filter { it.isNotBlank() }

    private fun stripKnownArabicPrefixes(rawToken: String): String {
        var token = rawToken
        var changed = true
        while (changed && token.length > 2) {
            changed = false
            when {
                token.startsWith("ال") && token.length > 3 -> {
                    token = token.drop(2)
                    changed = true
                }
                token.startsWith("بال") && token.length > 4 -> {
                    token = token.drop(1)
                    changed = true
                }
                token.first() in listOf('و', 'ف', 'ك', 'ل') && token.length > 3 -> {
                    token = token.drop(1)
                    changed = true
                }
            }
        }
        return token
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("[أإآٱ]"), "ا")
            .replace('ى', 'ي')
}
