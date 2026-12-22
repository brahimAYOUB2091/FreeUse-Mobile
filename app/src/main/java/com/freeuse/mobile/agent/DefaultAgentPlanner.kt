package com.freeuse.mobile.agent
class DefaultAgentPlanner : AgentPlanner {
    override fun createPlan(taskId: String, intent: ParsedIntent): ExecutionPlan {
        val (agent, risk, approval) = when (intent.suggestedCapability) {
            "communication.send" -> Triple("business", RiskTier.R3, true)
            "document.create" -> Triple("document", RiskTier.R1, false)
            "research.search" -> Triple("research", RiskTier.R1, false)
            "personal.schedule" -> Triple("personal", RiskTier.R2, true)
            else -> Triple("personal", RiskTier.R0, false)
        }
        val step = AgentStep(
            agentId = agent, capabilityId = intent.suggestedCapability,
            input = mapOf("goal" to intent.goal), riskTier = risk, approvalRequired = approval
        )
        return ExecutionPlan(taskId = taskId, summary = "Prepared a $agent-agent step for: ${intent.goal}", steps = listOf(step))
    }
}
