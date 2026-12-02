package ui.session;

import java.util.Set;
import java.util.function.Consumer;
import medsim.TelemetrySample;

abstract class SessionState {
    enum Action { PAUSE, SKIP, RESUME, END, NEW_SESSION, DONE }

    // Supplies the status text shown in the session summary.
    abstract String statusText();

    // Supplies the telemetry status label, which defaults to Not running.
    String telemetryStatusText() {
        return "Not running";
    }

    // Lists the actions shown in this state. The default list is empty.
    Set<Action> visibleActions() {
        return Set.of();
    }

    // Enables visible actions by default. States can override this to disable them.
    boolean isActionEnabled(Action action) {
        return visibleActions().contains(action);
    }

    // Indicates whether the monitor can change the session setup.
    boolean allowsSetup() {
        return false;
    }

    // Indicates whether to display the active exercise and keep its preview visible.
    boolean isActive() {
        return false;
    }

    // Returns the run retained by this state, or null if none is present.
    RunningState run() {
        return null;
    }

    // Gives a new state a hook to start, pause, or stop its timer.
    void enter(Consumer<SessionState> transition) {}

    // Rejects Start unless the state can create a run from the setup.
    RunningState start() {
        throw new IllegalStateException("Start a new session from the idle screen.");
    }

    // Returns false by default so states can opt in to handling individual actions.
    boolean perform(Action action, Consumer<SessionState> transition) {
        return false;
    }

    // Rejects elapsed-time updates in states that do not advance telemetry.
    TelemetrySample tickElapsed(int deltaSeconds, Consumer<SessionState> transition) {
        throw new IllegalStateException("Start the session before advancing telemetry");
    }
}
