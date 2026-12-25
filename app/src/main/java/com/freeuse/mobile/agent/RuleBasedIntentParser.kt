package com.freeuse.mobile.agent

class RuleBasedIntentParser : IntentParser {
    private data class IntentRule(
        val capabilityId: String,
        val leadingVerbs: Set<String>,
        val secondaryKeywords: List<String>
    )

    private val rules = listOf(
        IntentRule(
            "communication.send",
            setOf("send", "reply", "message", "email", "ارسل", "ابعث", "رد"),
            listOf("email", "e-mail", "send", "reply", "message", "رسالة", "بريد", "ارسل", "رد")
        ),
        IntentRule(
            "document.create",
            setOf("create", "make", "write", "draft", "انشئ", "اكتب"),
            listOf("document", "pdf", "report", "file", "ملف", "مستند", "تقرير")
        ),
        IntentRule(
            "research.search",
            setOf("search", "find", "research", "ابحث"),
            listOf("research", "search", "find", "بحث", "ابحث")
        ),
        IntentRule(
            "personal.schedule",
            setOf("schedule", "book", "جدول", "حدد"),
            listOf("schedule", "calendar", "appointment", "موعد", "جدول")
        ),
        IntentRule(
            "task.organize",
            setOf("organize", "sort", "رتب", "نظم"),
            listOf("organize", "sort", "رتب", "نظم")
        )
    )

    private val politePrefixes = listOf(
        "please", "could you", "can you", "would you", "kindly",
        "من فضلك", "لو سمحت", "رجاء", "يرجى"
    )

    override fun parse(userText: String): IntentParseResult {
        val original = userText.trim()
        require(original.isNotEmpty()) { "Please enter a task first." }

        val normalized = normalize(original)
        if (startsWithExplicitReminder(normalized)) {
            return parsed(original, "personal.reminder.create")
        }

        val command = removePolitePrefixes(normalized)
        if (containsNegation(command)) {
            return clarification(original, ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
        }
        if (containsSequenceMarker(command)) {
            return clarification(original, ClarificationReason.AMBIGUOUS_INTENT)
        }

        val firstToken = command.split(Regex("[^\\p{L}\\p{N}]+"))
            .firstOrNull { it.isNotBlank() }
            ?: return clarification(original, ClarificationReason.UNKNOWN_INTENT)

        if (isNegatedOpening(command, firstToken)) {
            return clarification(original, ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
        }

        val rule = rules.singleOrNull { firstToken in it.leadingVerbs }
            ?: return clarification(original, ClarificationReason.UNKNOWN_INTENT)

        val matchingRules = rules.filter { candidate ->
            candidate.secondaryKeywords.any { keyword -> containsKeyword(command, keyword) }
        }

        return if (matchingRules.size > 1) {
            clarification(original, ClarificationReason.AMBIGUOUS_INTENT)
        } else {
            parsed(original, rule.capabilityId)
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
                if (arabic) "ما الفعل الذي تريد من FreeUse تنفيذه؟"
                else "What action would you like FreeUse to perform?"
            ClarificationReason.AMBIGUOUS_INTENT ->
                if (arabic) "هل يمكنك توضيح الإجراء المقصود؟ يبدو أن الطلب يحتمل أكثر من نوع مهمة."
                else "Could you clarify the intended action? This request matches more than one task type."
            ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION ->
                if (arabic) "هل يمكنك توضيح طلبك؟ لن أفترض تنفيذ إجراء منفي."
                else "Could you clarify? I will not infer a negated action."
        }
        return IntentParseResult.NeedsClarification(original, reason, question)
    }

    private fun startsWithExplicitReminder(text: String): Boolean {
        val command = removePolitePrefixes(text)
        return listOf(
            "remind me", "remember to", "set a reminder",
            "ذكرني", "تذكرني", "لا تنسى", "لا تنس"
        ).any { command.startsWith(it) }
    }

    private fun removePolitePrefixes(input: String): String {
        var value = input.trim()
        var changed: Boolean
        do {
            changed = false
            val prefix = politePrefixes.firstOrNull { value.startsWith("$it ") }
            if (prefix != null) {
                value = value.removePrefix("$prefix ").trimStart()
                changed = true
            }
        } while (changed)
        return value
    }

    private fun containsNegation(command: String): Boolean {
        val englishNegation = Regex(
            "(?<![\\\\p{L}\\\\p{N}])(?:not|don't|dont|never|no)(?![\\\\p{L}\\\\p{N}])"
        )
        if (englishNegation.containsMatchIn(command)) return true

        val arabicNegations = setOf("لا", "لن", "لم")
        return arabicTokens(command).any { it in arabicNegations }
    }

    private fun containsSequenceMarker(command: String): Boolean {
        val englishThen = Regex("(?<![\\\\p{L}\\\\p{N}])then(?![\\\\p{L}\\\\p{N}])")
        return englishThen.containsMatchIn(command) || "ثم" in arabicTokens(command)
    }

    private fun containsKeyword(text: String, keyword: String): Boolean {
        val isArabic = keyword.any { it in '\u0600'..'\u06FF' }
        if (isArabic) {
            return arabicTokens(text).any { token ->
                val normalizedToken = stripKnownArabicPrefixes(token)
                normalizedToken == keyword || normalizedToken == "${keyword}ا"
            }
        }
        val pattern = Regex("(?<![\\p{L}\\p{N}])${Regex.escape(keyword)}(?![\\p{L}\\p{N}])")
        return pattern.containsMatchIn(text)
    }

    private fun arabicTokens(text: String): List<String> =
        text.split(Regex("[^\\p{IsArabic}\\p{IsDigit}]+")).filter { it.isNotBlank() }

    private fun stripKnownArabicPrefixes(rawToken: String): String {
        var token = rawToken
        if (token.startsWith("بال") && token.length > 4) token = token.drop(1)
        if (token.startsWith("ال") && token.length > 3) token = token.drop(2)
        if (token.firstOrNull() in listOf('و', 'ف', 'ك', 'ل') && token.length > 3) token = token.drop(1)
        return token
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
            .replace(Regex("[أإآٱ]"), "ا")
            .replace('ى', 'ي')
}
