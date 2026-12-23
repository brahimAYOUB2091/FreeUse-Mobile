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
            listOf("schedule", "remind", "calendar", "appointment", "موعد", "ذكرني", "جدول", "تذكير")
        ),
        IntentRule(
            "task.organize",
            listOf("organize", "sort", "رتب", "نظم")
        )
    )

    override fun parse(userText: String): IntentParseResult {
        val original = userText.trim()
        require(original.isNotEmpty()) { "Please enter a task first." }

        val normalized = normalize(original)

        // A clear reminder command describes a scheduled intention; words inside
        // its payload (for example, "send an email") must not trigger sending.
        if (startsWithExplicitReminder(normalized)) {
            return parsed(original, "personal.schedule")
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
        }
        return IntentParseResult.NeedsClarification(original, reason, question)
    }

    private fun startsWithExplicitReminder(text: String): Boolean {
        val prefixes = listOf(
            "remind me",
            "remember to",
            "set a reminder",
            "ذكرني",
            "تذكرني",
            "لا تنسى",
            "لا تنس"
        )
        return prefixes.any { text.startsWith(it) }
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        val isArabic = keyword.any { it in '\u0600'..'\u06FF' }
        if (isArabic) return text.contains(keyword)

        val pattern = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(keyword)}(?![\\p{L}\\p{N}])")
        return pattern.containsMatchIn(text)
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("[أإآٱ]"), "ا")
            .replace('ى', 'ي')
}
