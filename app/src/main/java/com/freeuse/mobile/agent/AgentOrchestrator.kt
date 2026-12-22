package com.freeuse.mobile.agent
class AgentOrchestrator(
    private val parser: IntentParser,
    private val planner: AgentPlanner,
    private val executors: Map<String, CapabilityExecutor>,
    private val approvals: ApprovalStore,
    private val events: AgentEventSink
) {
    suspend fun prepare(taskId: String, userText: String): ExecutionPlan {
        val intent = parser.parse(userText)
        val plan = planner.createPlan(taskId, intent)
        events.record(taskId, "plan.created", plan.summary)
        plan.steps.forEach { step ->
            events.record(taskId, "step.ready", "${step.capabilityId}; risk=${step.riskTier}")
        }
        return plan
    }
    suspend fun execute(plan: ExecutionPlan): List<StepResult> {
        val results = mutableListOf<StepResult>()
        for (step in plan.steps) {
            if (step.approvalRequired && !approvals.isApproved(plan.id, step.id)) {
                events.record(plan.taskId, "approval.required", step.capabilityId)
                break
            }
            val executor = executors[step.capabilityId]
            if (executor == null) {
                val message = "No executor is connected for ${step.capabilityId}; no external action was taken."
                events.record(plan.taskId, "step.not_configured", message)
                results += StepResult(step.id, false, message, false)
                break
            }
            val result = executor.execute(step)
            results += result
            events.record(plan.taskId, if (result.success && result.verified) "step.verified" else "step.result", result.message)
            if (!result.success || !result.verified) break
        }
        return results
    }
}
