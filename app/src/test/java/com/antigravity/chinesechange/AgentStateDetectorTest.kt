package com.antigravity.chinesechange

import com.antigravity.chinesechange.core.model.AgentState
import com.antigravity.chinesechange.plugins.ambient.AgentStateDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class AgentStateDetectorTest {

    @Test
    fun waitingApprovalTakesPriorityOverRunningAndCompleted() {
        var now = 1_000L
        val detector = AgentStateDetector(clockMs = { now })
        val state = detector.detect(
            listOf("Running...", "Completed", "Waiting for approval", "Allow once")
        )
        assertEquals(AgentState.WAITING_APPROVAL, state)
    }

    @Test
    fun detectsRunningStateWhenExecutionCuesAreVisible() {
        var now = 1_000L
        val detector = AgentStateDetector(clockMs = { now })
        assertEquals(AgentState.IDLE, detector.detect(listOf("Workspaces", "New conversation")))
        assertEquals(AgentState.RUNNING, detector.detect(listOf("Thinking...", "Analyzing...")))
    }

    @Test
    fun completedStateHoldsForThreeSecondsThenReturnsToIdle() {
        var now = 10_000L
        val detector = AgentStateDetector(clockMs = { now })

        // Transition into RUNNING first
        assertEquals(AgentState.RUNNING, detector.detect(listOf("Running...")))

        // Execution stops -> transitions to COMPLETED and holds for 3,000 ms
        now = 12_000L
        assertEquals(AgentState.COMPLETED, detector.detect(listOf("Ready")))

        now = 14_999L
        assertEquals(AgentState.COMPLETED, detector.detect(listOf("Ready")))

        // At +3,000 ms -> settles back to IDLE
        now = 15_000L
        assertEquals(AgentState.IDLE, detector.detect(listOf("Ready")))
    }
}
