package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Set;
import java.util.function.Consumer;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

abstract class SessionState {
    enum Action { PAUSE, SKIP, RESUME, END, NEW_SESSION, DONE }

    abstract String statusText();

    String telemetryStatusText() {
        return "Not running";
    }

    Set<Action> visibleActions() {
        return Set.of();
    }

    boolean isActionEnabled(Action action) {
        return visibleActions().contains(action);
    }

    boolean allowsSetup() {
        return false;
    }

    boolean isActive() {
        return false;
    }

    RunningState run() {
        return null;
    }

    void enter(Consumer<SessionState> transition) {}

    SessionState startExercise(RehabilitationExercise exercise, ClinicalProfileType profile) {
        throw new IllegalStateException("Start a new session from the idle screen.");
    }

    SessionState startProtocol(TherapyProtocol protocol) {
        throw new IllegalStateException("Start a new session from the idle screen.");
    }

    boolean perform(Action action, Consumer<SessionState> transition) {
        return false;
    }

    TelemetrySample tickElapsed(int deltaSeconds, Consumer<SessionState> transition) {
        throw new IllegalStateException("Start the session before advancing telemetry");
    }
}
