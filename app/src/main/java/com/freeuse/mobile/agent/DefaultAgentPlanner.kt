package com.freeuse.mobile.agent

class DefaultAgentPlanner(
    private val capabilities: CapabilityRegistry = DefaultCapabilityRegistry()
) : AgentPlanner {
    override fun createPlan(taskId: String, intent: ParsedIntent): ExecutionPlan {
        val capability = requireNotNull(capabilities.find(intent.suggestedCapability)) {
            "Capability is not registered: ${intent.suggestedCapability}"
        }

        val step = AgentStep(
            agentId = capability.agentId,
            capabilityId = capability.capabilityId,
            input = mapOf("goal" to intent.goal),
            riskTier = capability.riskTier,
            approvalRequired = capability.approvalRequired
        )
        return ExecutionPlan(
            taskId = taskId,
            summary = "Prepared a ${capability.agentId}-agent step for: ${intent.goal}",
            steps = listOf(step)
        )
    }
}
