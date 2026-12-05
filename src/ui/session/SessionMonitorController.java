package ui.session;

import Exercise.RehabilitationExercise;
import javafx.beans.property.ObjectProperty;

/** Coordinates upcoming-exercise removal between the monitor and the active session state. */
final class SessionMonitorController {
    record RemovalResult(boolean successful, String message) {}

    private final ObjectProperty<SessionState> currentState;

    SessionMonitorController(ObjectProperty<SessionState> currentState) {
        this.currentState = currentState;
    }

    boolean canRemoveUpcomingExercise(int index, RehabilitationExercise exercise) {
        return currentState.get().canRemoveUpcomingExercise(index, exercise);
    }

    /** Validates the selected occurrence again, removes it, and returns a user-facing result. */
    RemovalResult removeUpcomingExercise(int index, RehabilitationExercise exercise) {
        if (exercise == null) {
            return failure("Select an upcoming exercise to remove.");
        }

        SessionState state = currentState.get();
        RunningState run = state.run();
        if (run == null || run.protocol() == null || !state.isActive()) {
            return failure("Removal is available only during a running or normally paused protocol session.");
        }
        if (index < 0 || index >= run.exercises().size()) {
            return failure("The selected exercise is no longer in the session plan.");
        }
        if (index <= run.exerciseProgressProperty().get().index()) {
            return failure("Only exercises that have not started yet can be removed.");
        }
        if (run.exercises().get(index) != exercise) {
            return failure("The session plan changed. Select the exercise again before removing it.");
        }
        if (!state.canRemoveUpcomingExercise(index, exercise)) {
            return failure("The protocol changed. Refresh the session plan before removing this exercise.");
        }
        if (!state.removeUpcomingExercise(index, exercise)) {
            return failure("The session plan changed. Select the exercise again before removing it.");
        }
        return new RemovalResult(true, "Removed " + exercise.name() + " from the upcoming session plan.");
    }

    private static RemovalResult failure(String message) {
        return new RemovalResult(false, message);
    }
}
