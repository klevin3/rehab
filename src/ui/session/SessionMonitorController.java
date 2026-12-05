package ui.session;

import Exercise.RehabilitationExercise;
import javafx.beans.property.ObjectProperty;

/** Coordinates upcoming-exercise changes between the monitor and the active session state. */
final class SessionMonitorController {
    record AdditionResult(boolean successful, String message) {}
    record RemovalResult(boolean successful, String message) {}

    private final ObjectProperty<SessionState> currentState;

    SessionMonitorController(ObjectProperty<SessionState> currentState) {
        this.currentState = currentState;
    }

    /** Adds a catalog exercise to the future run plan and its source protocol. */
    AdditionResult addUpcomingExercise(RehabilitationExercise exercise) {
        if (exercise == null) {
            return addFailure("Select an exercise from the catalog to add.");
        }

        SessionState state = currentState.get();
        RunningState run = state.run();
        if (run == null || run.protocol() == null || !state.canAddUpcomingExercise()) {
            return addFailure("Adding an exercise is available only in a running or normally paused protocol session.");
        }
        if (!state.addUpcomingExercise(exercise)) {
            return addFailure("The exercise could not be added. The session plan has not changed.");
        }
        return new AdditionResult(true,
                "Added " + exercise.name() + " to the session plan and therapy protocol.");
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

    private static AdditionResult addFailure(String message) {
        return new AdditionResult(false, message);
    }
}
