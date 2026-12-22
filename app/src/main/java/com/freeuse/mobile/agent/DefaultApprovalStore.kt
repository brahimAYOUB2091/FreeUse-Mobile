package com.freeuse.mobile.agent
class DefaultApprovalStore : ApprovalStore {
    override suspend fun isApproved(planId: String, stepId: String): Boolean = false
}
