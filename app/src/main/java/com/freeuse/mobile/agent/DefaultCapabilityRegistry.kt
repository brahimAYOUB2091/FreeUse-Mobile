package com.freeuse.mobile.agent

class DefaultCapabilityRegistry : CapabilityRegistry {
    private val definitions = listOf(
        CapabilityDefinition("task.organize", "personal", RiskTier.R0, false),
        CapabilityDefinition("document.create", "document", RiskTier.R1, false),
        CapabilityDefinition("research.search", "research", RiskTier.R1, false),
        CapabilityDefinition("personal.schedule", "personal", RiskTier.R2, true),
        // A user-requested reminder is not an external action and needs no second approval.
        CapabilityDefinition("personal.reminder.create", "personal", RiskTier.R2, false),
        CapabilityDefinition("communication.send", "business", RiskTier.R3, true)
    ).associateBy(CapabilityDefinition::capabilityId)

    override fun find(capabilityId: String): CapabilityDefinition? = definitions[capabilityId]
}
