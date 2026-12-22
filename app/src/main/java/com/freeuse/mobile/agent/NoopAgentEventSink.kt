package com.freeuse.mobile.agent
class NoopAgentEventSink : AgentEventSink {
    override suspend fun record(taskId: String, type: String, detail: String) = Unit
}
