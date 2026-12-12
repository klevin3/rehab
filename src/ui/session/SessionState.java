package ui.session;

import Exercise.RehabilitationExercise;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import medsim.TelemetrySample;

abstract sealed class SessionState permits IdleState, RunningState, PausedState, SafetyPausedState, FinishedState {
    enum Action { START, PAUSE, SKIP, SKIP_MODULE, RESUME, CONFIRM_SAFETY_RESUME, END, NEW_SESSION, DONE }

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

    // Indicates whether this state allows extending the future part of a protocol run.
    boolean canAddUpcomingExercise() {
        return false;
    }

    // Adds to the run only when the current state permits it.
    boolean addUpcomingExercise(RehabilitationExercise exercise) {
        return false;
    }

    // Safety resume is denied by default; only a safety-paused state can accept confirmation.
    SessionState confirmSafetyResume(Boolean clinicianConfirmed) {
        return this;
    }

    // Checks whether the identified exercise is removable without changing the session.
    boolean canRemoveUpcomingExercise(int index, RehabilitationExercise exercise) {
        return false;
    }

    // Removes the identified future exercise when the current state permits it.
    boolean removeUpcomingExercise(int index, RehabilitationExercise exercise) {
        return false;
    }

    // Returns the run retained by this state, or null if none is present.
    RunningState run() {
        return null;
    }

    // Gives a new state a hook to start, pause, or stop its timer.
    void enter(Consumer<SessionState> transition) {}

    // Returns the resulting state for an enabled action, or empty when the action is ignored.
    final Optional<SessionState> perform(Action action) {
        if (!isActionEnabled(action)) {
            rejectUnavailableAction(action);
            return Optional.empty();
        }
        return Optional.of(handleAction(action));
    }

    // Allows a state to report a reason when an action is unavailable.
    void rejectUnavailableAction(Action action) {}

    // Handles an enabled action and returns this state if no transition is needed.
    abstract SessionState handleAction(Action action);

    // Rejects elapsed-time updates in states that do not advance telemetry.
    TelemetrySample tick(Consumer<SessionState> transition) {
        throw new IllegalStateException("Start the session before advancing telemetry");
    }
}
