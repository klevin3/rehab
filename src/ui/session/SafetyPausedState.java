package ui.session;

import java.util.Set;
import java.util.function.Consumer;

/** Retains a run after a heart-rate safety check blocks further progress. */
final class SafetyPausedState extends SessionState {
    enum Reason {
        HEART_RATE_LIMIT_EXCEEDED("Safety paused: heart rate exceeded the active exercise limit"),
        INVALID_HEART_RATE_LIMIT("Safety paused: the active exercise has no valid heart-rate limit"),
        INVALID_TELEMETRY("Safety paused: the telemetry sample is invalid");

        private final String statusText;

        Reason(String statusText) {
            this.statusText = statusText;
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

    @Override
    String telemetryStatusText() {
        return "Paused for safety";
    }

    @Override
    Set<Action> visibleActions() {
        return Set.of(Action.END);
    }

    @Override
    boolean isActive() {
        return true;
    }

    @Override
    RunningState run() {
        return run;
    }

    @Override
    void enter(Consumer<SessionState> transition) {
        run.pauseTimer();
    }

    @Override
    SessionState handleAction(Action action) {
        if (action == Action.END) {
            return new FinishedState(run, FinishedState.Outcome.ENDED);
        }
        throw new IllegalStateException("Unexpected safety-paused action: " + action);
    }
}
