package ui.session;

import Exercise.RehabilitationExercise;
import Funcions.prCommands.prAddCommand;
import Funcions.prCommands.prCommandExecutor;
import Funcions.prCommands.protocolUndoManager;
import Funcions.prCommands.prRemoveCommand;
import Organization.TherapyProtocol;
import javafx.beans.property.ObjectProperty;

/** Coordinates upcoming-exercise changes between the monitor and the active session state. */
final class SessionMonitorController {
    record AdditionResult(boolean successful, String message) {}
    record RemovalResult(boolean successful, String message) {}

    private final ObjectProperty<SessionState> currentState;
    private final protocolUndoManager undoManager;

    SessionMonitorController(ObjectProperty<SessionState> currentState) {
        this(currentState, new protocolUndoManager());
    }

    SessionMonitorController(ObjectProperty<SessionState> currentState, protocolUndoManager undoManager) {
        this.currentState = currentState;
        this.undoManager = undoManager;
    }

    TherapyProtocol protocolForAddition() {
        SessionState state = currentState.get();
        if (state instanceof IdleState idle && idle.setup().modeProperty().get() == SessionSetup.Mode.PROTOCOL) {
            return idle.setup().protocolProperty().get();
        }
        RunningState run = state.run();
        return run == null ? null : run.protocol();
    }

    prCommandExecutor executorFor(TherapyProtocol protocol) {
        return undoManager.getExecutor(protocol);
    }

    boolean canUndo(TherapyProtocol protocol) {
        var command = executorFor(protocol).nextUndoCommandProperty().get();
        return command != null && command.firstAffectedIndexOnUndo() > activeExerciseIndex(protocol);
    }

    boolean canRedo(TherapyProtocol protocol) {
        var command = executorFor(protocol).nextRedoCommandProperty().get();
        return command != null && command.firstAffectedIndexOnRedo() > activeExerciseIndex(protocol);
    }

    boolean undo(TherapyProtocol protocol) {
        return canUndo(protocol) && executorFor(protocol).undo();
    }

    boolean redo(TherapyProtocol protocol) {
        return canRedo(protocol) && executorFor(protocol).redo();
    }

    private int activeExerciseIndex(TherapyProtocol protocol) {
        SessionState state = currentState.get();
        RunningState run = state.run();
        return state.isActive() && run != null && run.protocol() == protocol
                ? run.exerciseProgressProperty().get().index() : -1;
    }

    /** Adds a catalog exercise to the future run plan and its source protocol. */
    AdditionResult addUpcomingExercise(RehabilitationExercise exercise) {
        if (exercise == null) {
            return addFailure("Select an exercise from the catalog to add.");
        }

        TherapyProtocol protocol = protocolForAddition();
        if (protocol == null) {
            return addFailure("Select a therapy protocol before adding an exercise.");
        }
        executorFor(protocol).execute(new prAddCommand(protocol, exercise));
        return new AdditionResult(true, "Added " + exercise.name() + " to " + protocol.name() + ".");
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
        executorFor(run.protocol()).execute(new prRemoveCommand(run.protocol(), index));
        return new RemovalResult(true, "Removed " + exercise.name() + " from the upcoming session plan.");
    }

    private static RemovalResult failure(String message) {
        return new RemovalResult(false, message);
    }

    private static AdditionResult addFailure(String message) {
        return new AdditionResult(false, message);
    }
}
