package ui.session;

/** Derives the monitor alert from the current session state. */
public record SafetyAlertPresentation(boolean visible, String title, String message) {
    private static final String ALERT_PREFIX = "SAFETY ALERT — ";

    static SafetyAlertPresentation forState(SessionState state) {
        if (state instanceof SafetyPausedState safetyPaused) {
            String alert = safetyPaused.alertText();
            String message = alert.startsWith(ALERT_PREFIX)
                    ? alert.substring(ALERT_PREFIX.length()) : alert;
            return new SafetyAlertPresentation(true, "Safety pause", message);
        }
        return new SafetyAlertPresentation(false, "", "");
    }
}
