package com.freeuse.mobile.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class DefaultAgentPlannerTest {
    private val planner = DefaultAgentPlanner()

    @Test
    fun communicationRequiresApprovalAndUsesHighestRiskTier() {
        val intent = ParsedIntent("send mail", "send mail", "communication.send", 0.9)
        val step = planner.createPlan("task-1", intent).steps.single()
        assertEquals(RiskTier.R3, step.riskTier)
        assertTrue(step.approvalRequired)
    }

    @Test
    fun organizingIsLowRiskOnlyWhenExplicitlyRecognized() {
        val intent = ParsedIntent("organize", "organize", "task.organize", 0.9)
        val step = planner.createPlan("task-2", intent).steps.single()
        assertEquals(RiskTier.R0, step.riskTier)
        assertFalse(step.approvalRequired)
    }

    @Test
    fun documentAndResearchCapabilitiesUseRegistryPolicy() {
        val document = planner.createPlan(
            "task-3",
            ParsedIntent("create pdf", "create pdf", "document.create", 0.9)
        ).steps.single()
        val research = planner.createPlan(
            "task-4",
            ParsedIntent("search", "search", "research.search", 0.9)
        ).steps.single()

        assertEquals(RiskTier.R1, document.riskTier)
        assertFalse(document.approvalRequired)
        assertEquals(RiskTier.R1, research.riskTier)
        assertFalse(research.approvalRequired)
    }

    @Test
    fun scheduleCapabilityUsesRegistryPolicy() {
        val step = planner.createPlan(
            "task-5",
            ParsedIntent("schedule appointment", "schedule appointment", "personal.schedule", 0.9)
        ).steps.single()
        assertEquals(RiskTier.R2, step.riskTier)
        assertTrue(step.approvalRequired)
    }

    @Test
    fun reminderCapabilityUsesRegistryPolicyWithoutSecondApproval() {
        val step = planner.createPlan(
            "task-6",
            ParsedIntent("remind me to pay invoice", "remind me to pay invoice", "personal.reminder.create", 0.9)
        ).steps.single()
        assertEquals(RiskTier.R2, step.riskTier)
        assertFalse(step.approvalRequired)
    }

    @Test
    fun rejectsCapabilitiesMissingFromRegistry() {
        assertThrows(IllegalArgumentException::class.java) {
            planner.createPlan(
                "task-7",
                ParsedIntent("unknown", "unknown", "unknown.capability", 0.1)
            )
        }
    }
}
