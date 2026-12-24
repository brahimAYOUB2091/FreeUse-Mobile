package com.freeuse.mobile.agent

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentOrchestratorClarificationTest {
    @Test
    fun unknownRequestDoesNotCallPlannerOrCreatePlan() = runBlocking {
        assertNeedsClarificationWithoutPlanning("Pay 500 dollars", ClarificationReason.UNSAFE_OR_UNSUPPORTED_ACTION)
    }

    @Test
    fun ambiguousRequestDoesNotCallPlannerOrCreatePlan() = runBlocking {
        assertNeedsClarificationWithoutPlanning(
            "Create a PDF report and send it by email",
            ClarificationReason.AMBIGUOUS_INTENT
        )
    }

    private suspend fun assertNeedsClarificationWithoutPlanning(
        request: String,
        expectedReason: ClarificationReason
    ) {
        var plannerCalled = false
        val planner = object : AgentPlanner {
            override fun createPlan(taskId: String, intent: ParsedIntent): ExecutionPlan {
                plannerCalled = true
                error("Planner must not be called for a request needing clarification.")
            }
        }
        val orchestrator = AgentOrchestrator(
            parser = RuleBasedIntentParser(),
            planner = planner,
            executors = emptyMap(),
            approvals = DefaultApprovalStore(),
            events = NoopAgentEventSink()
        )

        val result = orchestrator.prepare("task-test", request)

        assertTrue(result is PlanningResult.NeedsClarification)
        assertFalse(plannerCalled)
        assertTrue(result is PlanningResult.NeedsClarification &&
            result.reason == expectedReason)
    }
}
