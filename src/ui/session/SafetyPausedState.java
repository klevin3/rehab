package ui.session;

import Session.SafetyChecker;
import java.util.Set;
import java.util.function.Consumer;

/** Retains a run after a safety check blocks further progress. */
final class SafetyPausedState extends SessionState {
    enum Reason {
        HEART_RATE_LIMIT_EXCEEDED(
                "Safety paused: heart rate exceeded the active exercise limit",
                "SAFETY ALERT — Session paused because the heart rate exceeded the active exercise's safe limit. "
                        + "Clinician confirmation is required before resuming."),
        PAIN_SCORE_LIMIT_EXCEEDED(
                "Safety paused: pain score exceeded the critical limit",
                "SAFETY ALERT — Session paused because the pain score exceeded the critical limit ("
                        + SafetyChecker.CRITICAL_PAIN_SCORE_LIMIT + "/10). "
                        + "Clinician confirmation is required before resuming."),
        INVALID_HEART_RATE_LIMIT(
                "Safety paused: the active exercise has no valid heart-rate limit",
                "SAFETY ALERT — Session paused because the active exercise has no valid heart-rate limit."),
        INVALID_PAIN_SCORE_LIMIT(
                "Safety paused: the critical pain limit is invalid",
                "SAFETY ALERT — Session paused because the critical pain limit is invalid."),
        INVALID_TELEMETRY(
                "Safety paused: the telemetry sample is invalid",
                "SAFETY ALERT — Session paused because the telemetry sample is invalid.");

        private final String statusText;
        private final String alertText;

        Reason(String statusText, String alertText) {
            this.statusText = statusText;
            this.alertText = alertText;
        }
    }

    private final RunningState run;
    private final Reason reason;

    SafetyPausedState(RunningState run, Reason reason) {
        this.run = run;
        this.reason = reason;
    }

    @Override
    String statusText() {
        return reason.statusText;
    }

    String alertText() {
        return reason.alertText;
    }

    @Override
    String telemetryStatusText() {
        return "Paused for safety";
    }

    @Override
    Set<Action> visibleActions() {
        return Set.of(Action.RESUME, Action.CONFIRM_SAFETY_RESUME, Action.END);
    }

    @Override
    boolean isActionEnabled(Action action) {
        return action != Action.RESUME && super.isActionEnabled(action);
    }

    @Override
    boolean isActive() {
        return true;
    }

    @Override
    RunningState run() {
        return run;
    }

    // Keeps the session paused unless an explicit, valid clinician confirmation is supplied.
    @Override
    SessionState confirmSafetyResume(Boolean clinicianConfirmed) {
        if (!Boolean.TRUE.equals(clinicianConfirmed) || !run.hasActiveExercise()) {
            return this;
        }
        run.acknowledgeSafetyBreach(reason);
        return run;
    }

    @Override
    void enter(Consumer<SessionState> transition) {
        run.pauseTimer();
    }

    @Override
    SessionState handleAction(Action action) {
        return switch (action) {
            case CONFIRM_SAFETY_RESUME -> confirmSafetyResume(Boolean.TRUE);
            case END -> new FinishedState(run, FinishedState.Outcome.ENDED);
            default -> throw new IllegalStateException("Unexpected safety-paused action: " + action);
        };
    }
}
