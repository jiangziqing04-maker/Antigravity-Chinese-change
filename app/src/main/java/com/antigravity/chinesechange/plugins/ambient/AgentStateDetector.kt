package com.antigravity.chinesechange.plugins.ambient

import com.antigravity.chinesechange.core.model.AgentState
import java.util.Locale

class AgentStateDetector(
    private val clockMs: () -> Long = { System.currentTimeMillis() },
    private val completedHoldMs: Long = COMPLETED_HOLD_MS
) {
    private var previousState: AgentState = AgentState.IDLE
    private var completedUntilMs: Long = 0L

    fun detect(visibleTexts: Collection<String>): AgentState {
        val now = clockMs()
        var hasApproval = false
        var hasRunning = false
        var hasCompleted = false

        for (raw in visibleTexts) {
            val text = raw.trim().lowercase(Locale.ROOT)
            if (text.isEmpty() || text.length > 120) continue

            if (!hasApproval && APPROVAL_CUES.any { text.contains(it) }) {
                hasApproval = true
            }
            if (!hasRunning && RUNNING_CUES.any { text.contains(it) }) {
                hasRunning = true
            }
            if (!hasCompleted && COMPLETED_CUES.any { text.contains(it) }) {
                hasCompleted = true
            }
        }

        // Priority order: WAITING_APPROVAL > RUNNING > COMPLETED > IDLE
        val next = when {
            hasApproval -> {
                completedUntilMs = 0L
                AgentState.WAITING_APPROVAL
            }
            hasRunning -> {
                completedUntilMs = 0L
                AgentState.RUNNING
            }
            hasCompleted || previousState == AgentState.RUNNING -> {
                completedUntilMs = now + completedHoldMs
                AgentState.COMPLETED
            }
            previousState == AgentState.COMPLETED && now < completedUntilMs -> {
                AgentState.COMPLETED
            }
            else -> {
                completedUntilMs = 0L
                AgentState.IDLE
            }
        }

        previousState = next
        return next
    }

    fun reset() {
        previousState = AgentState.IDLE
        completedUntilMs = 0L
    }

    companion object {
        const val COMPLETED_HOLD_MS = 3_000L

        private val APPROVAL_CUES = listOf(
            "waiting for approval",
            "waiting for your approval",
            "needs approval",
            "approval required",
            "confirm command",
            "allow once",
            "always allow",
            "waiting for confirmation",
            "approve this"
        )

        private val RUNNING_CUES = listOf(
            "running...",
            "running",
            "thinking...",
            "thinking",
            "generating...",
            "generating",
            "analyzing...",
            "analyzing",
            "executing...",
            "executing",
            "working...",
            "stop generating"
        )

        private val COMPLETED_CUES = listOf(
            "task complete",
            "completed",
            "finished",
            "all done"
        )
    }
}
