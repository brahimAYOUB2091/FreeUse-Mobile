package com.freeuse.mobile.agent
class RuleBasedIntentParser : IntentParser {
    override fun parse(userText: String): ParsedIntent {
        val text = userText.trim()
        require(text.isNotEmpty()) { "Please enter a task first." }
        val normalized = text.lowercase()
        val capability = when {
            listOf("email", "e-mail", "send", "reply", "رسالة", "بريد", "أرسل").any(normalized::contains) -> "communication.send"
            listOf("document", "pdf", "report", "ملف", "مستند", "تقرير").any(normalized::contains) -> "document.create"
            listOf("research", "search", "find", "بحث", "ابحث").any(normalized::contains) -> "research.search"
            listOf("schedule", "remind", "calendar", "موعد", "ذكرني", "جدول").any(normalized::contains) -> "personal.schedule"
            else -> "task.organize"
        }
        return ParsedIntent(text, text, capability, 0.62)
    }
}
