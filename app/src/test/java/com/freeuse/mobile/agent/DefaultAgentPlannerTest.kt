package com.freeuse.mobile.agent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class DefaultAgentPlannerTest {
    private val planner = DefaultAgentPlanner()
    @Test fun communicationRequiresApprovalAndUsesHighestRiskTier() {
        val intent = ParsedIntent("send mail", "send mail", "communication.send", 0.6)
        val step = planner.createPlan("task-1", intent).steps.single()
        assertEquals(RiskTier.R3, step.riskTier)
        assertTrue(step.approvalRequired)
    }
    @Test fun organizingIsLowRisk() {
        val intent = ParsedIntent("organize", "organize", "task.organize", 0.6)
        val step = planner.createPlan("task-2", intent).steps.single()
        assertEquals(RiskTier.R0, step.riskTier)
        assertEquals(false, step.approvalRequired)
    }
}
