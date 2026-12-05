package ui.session;

/** Derives the monitor alert from the current session state. */
record SafetyAlertPresentation(boolean visible, String message) {
    static SafetyAlertPresentation forState(SessionState state) {
        if (state instanceof SafetyPausedState safetyPaused) {
            return new SafetyAlertPresentation(true, safetyPaused.alertText());
        }
        return new SafetyAlertPresentation(false, "");
    }
}
