package com.freeuse.mobile.agent
import java.util.UUID
enum class RiskTier { R0, R1, R2, R3 }
data class ParsedIntent(val originalText: String, val goal: String, val suggestedCapability: String, val confidence: Double)
data class AgentStep(
    val id: String = UUID.randomUUID().toString(),
    val agentId: String,
    val capabilityId: String,
    val input: Map<String, String>,
    val riskTier: RiskTier,
    val approvalRequired: Boolean,
    val dependsOn: List<String> = emptyList()
)
data class ExecutionPlan(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val summary: String,
    val steps: List<AgentStep>
)
data class StepResult(val stepId: String, val success: Boolean, val message: String, val verified: Boolean)
interface IntentParser { fun parse(userText: String): ParsedIntent }
interface AgentPlanner { fun createPlan(taskId: String, intent: ParsedIntent): ExecutionPlan }
interface CapabilityExecutor {
    val capabilityId: String
    suspend fun execute(step: AgentStep): StepResult
}
interface ApprovalStore { suspend fun isApproved(planId: String, stepId: String): Boolean }
interface AgentEventSink { suspend fun record(taskId: String, type: String, detail: String) }
