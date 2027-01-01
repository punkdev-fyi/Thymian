package fyi.punkdev.thymian.domain.background

import fyi.punkdev.thymian.domain.diagnostics.DiagnosticEvent

/**
 * Whether the settings screen should offer to allow background data. The block
 * can only be seen from the background, and the settings screen is on screen,
 * so the last scheduled run that could tell decides.
 */
object BackgroundDataNotice {
    fun shouldShow(events: List<DiagnosticEvent>): Boolean {
        val states = events.filter { event -> event.kind == "background_state" }.map { event -> event.detail }
        if (states.lastOrNull()?.contains(RESTRICTED) == true) return true
        val lastThatCouldTell = states.lastOrNull { detail -> BLOCKED in detail || ALLOWED in detail } ?: return false
        // A block the phone's setting explained ended with that setting; any other stands until a run finds it gone.
        return BLOCKED in lastThatCouldTell && RESTRICTED !in lastThatCouldTell
    }

    private const val BLOCKED = "network_blocked=true"
    private const val ALLOWED = "network_blocked=false"
    private const val RESTRICTED = "data_restricted=true"
}
