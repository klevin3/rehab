package ui.session;

import Exercise.RehabilitationExercise;
import Funcions.prCommands.prAddCommand;
import Funcions.prCommands.prCommandExecutor;
import Funcions.prCommands.prMoveCommand;
import Funcions.prCommands.prMoveExerciseWithinModuleCommand;
import Funcions.prCommands.protocolUndoManager;
import Funcions.prCommands.prRemoveCommand;
import Funcions.prCommands.prRemoveModuleCommand;
import Organization.TherapyProtocol;
import Organization.TherapyModule;
import java.util.List;
import java.util.OptionalInt;
import javafx.beans.property.ObjectProperty;

/** Coordinates upcoming-exercise changes between the monitor and the active session state. */
final class SessionMonitorController {
    record AdditionResult(boolean successful, String message) {}
    record RemovalResult(boolean successful, String message) {}
    private record ExerciseMove(TherapyProtocol protocol, int fromComponent, int toComponent,
                               int destinationIndex) {}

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
        return command != null && affectsOnlyUpcomingExercises(protocol, command.firstAffectedIndexOnUndo());
    }

    boolean canRedo(TherapyProtocol protocol) {
        var command = executorFor(protocol).nextRedoCommandProperty().get();
        return command != null && affectsOnlyUpcomingExercises(protocol, command.firstAffectedIndexOnRedo());
    }

    boolean undo(TherapyProtocol protocol) {
        return canUndo(protocol) && executorFor(protocol).undo();
    }

    boolean redo(TherapyProtocol protocol) {
        return canRedo(protocol) && executorFor(protocol).redo();
    }

    private boolean affectsOnlyUpcomingExercises(TherapyProtocol protocol, int firstAffectedIndex) {
        return firstAffectedIndex > activeExerciseIndex(protocol);
    }

    private int activeExerciseIndex(TherapyProtocol protocol) {
        SessionState state = currentState.get();
        RunningState run = state.run();
        return state.isActive() && run != null && run.protocol() == protocol
                ? run.exerciseProgressProperty().get().index() : -1;
    }

    private TherapyProtocol protocolForExerciseEdits() {
        SessionState state = currentState.get();
        return state instanceof IdleState || state.isActive() ? protocolForAddition() : null;
    }

    boolean canReorderUpcomingExercises() {
        return protocolForExerciseEdits() != null;
    }

    boolean canMoveUpcomingExercise(int index, int direction, RehabilitationExercise exercise) {
        return findUpcomingMove(index, direction, exercise) != null;
    }

    OptionalInt moveUpcomingExercise(int index, int direction, RehabilitationExercise exercise) {
        ExerciseMove move = findUpcomingMove(index, direction, exercise);
        if (move == null) {
            return OptionalInt.empty();
        }
        executorFor(move.protocol()).execute(new prMoveCommand(move.protocol(), move.fromComponent(), move.toComponent()));
        return OptionalInt.of(move.destinationIndex());
    }

    boolean canMoveUpcomingExerciseWithinModule(
            int index, int direction, TherapyModule module, RehabilitationExercise exercise) {
        TherapyProtocol protocol = protocolForExerciseEdits();
        if (protocol == null || module == null || exercise == null) {
            return false;
        }
        int moduleStart = protocol.indexOfModule(module);
        int localIndex = index - moduleStart;
        if (moduleStart < 0 || localIndex < 0 || localIndex >= module.getExercises().size()
                || protocol.getExercises().get(index) != exercise
                || module.getExercises().get(localIndex) != exercise) {
            return false;
        }
        try {
            int destination = moduleStart + module.exerciseMoveDestinationIndex(localIndex, direction);
            return affectsOnlyUpcomingExercises(protocol, Math.min(index, destination));
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            return false;
        }
    }

    OptionalInt moveUpcomingExerciseWithinModule(
            int index, int direction, TherapyModule module, RehabilitationExercise exercise) {
        if (!canMoveUpcomingExerciseWithinModule(index, direction, module, exercise)) {
            return OptionalInt.empty();
        }
        TherapyProtocol protocol = protocolForExerciseEdits();
        int moduleStart = protocol.indexOfModule(module);
        int localIndex = index - moduleStart;
        int destination = moduleStart + module.exerciseMoveDestinationIndex(localIndex, direction);
        var command = new prMoveExerciseWithinModuleCommand(protocol, module, localIndex, direction);
        executorFor(protocol).execute(command);
        return OptionalInt.of(destination);
    }

    private ExerciseMove findUpcomingMove(int index, int direction, RehabilitationExercise exercise) {
        TherapyProtocol protocol = protocolForExerciseEdits();
        if (protocol == null || exercise == null || (direction != -1 && direction != 1)
                || index < 0 || index >= protocol.getExercises().size()
                || protocol.getExercises().get(index) != exercise
                || !affectsOnlyUpcomingExercises(protocol, index)) {
            return null;
        }

        var components = protocol.getComponents();
        int exerciseIndex = 0;
        for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
            var component = components.get(componentIndex);
            int exerciseCount = component.getExercises().size();
            if (index >= exerciseIndex && index < exerciseIndex + exerciseCount) {
                int componentExerciseOffset = index - exerciseIndex;
                int target = componentIndex + direction;
                if (component instanceof TherapyModule module) {
                    if (target < 0 || target >= components.size()) {
                        return null;
                    }
                    int targetExerciseCount = components.get(target).getExercises().size();
                    int destinationStart = direction < 0
                            ? exerciseIndex - targetExerciseCount
                            : exerciseIndex + targetExerciseCount;
                    if (!affectsOnlyUpcomingExercises(protocol, Math.min(exerciseIndex, destinationStart))) {
                        return null;
                    }
                    return new ExerciseMove(protocol, componentIndex, target,
                            destinationStart + componentExerciseOffset);
                }
                for (int currentTarget = componentIndex + direction;
                     currentTarget >= 0 && currentTarget < components.size();
                     currentTarget += direction) {
                    int targetCount = components.get(currentTarget).getExercises().size();
                    if (targetCount > 0) {
                        int destination = direction < 0
                                ? exerciseIndex - targetCount
                                : exerciseIndex + targetCount;
                        return affectsOnlyUpcomingExercises(protocol, Math.min(exerciseIndex, destination))
                                ? new ExerciseMove(protocol, componentIndex, currentTarget,
                                        destination + componentExerciseOffset) : null;
                    }
                }
                return null;
            }
            exerciseIndex += exerciseCount;
        }
        return null;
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
        TherapyProtocol protocol = protocolForExerciseEdits();
        SessionState state = currentState.get();
        return exercise != null && protocol != null && affectsOnlyUpcomingExercises(protocol, index)
                && index < protocol.getExercises().size() && protocol.getExercises().get(index) == exercise
                && (state instanceof IdleState || state.canRemoveUpcomingExercise(index, exercise));
    }

    boolean canRemoveUpcomingModule(int selectedExerciseIndex, TherapyModule module) {
        TherapyProtocol protocol = protocolForExerciseEdits();
        if (protocol == null || module == null) {
            return false;
        }
        int moduleStart = moduleExerciseStart(protocol, module);
        List<RehabilitationExercise> moduleExercises = module.getExercises();
        if (moduleStart < 0 || moduleExercises.isEmpty()
                || selectedExerciseIndex < moduleStart
                || selectedExerciseIndex >= moduleStart + moduleExercises.size()
                || !affectsOnlyUpcomingExercises(protocol, moduleStart)) {
            return false;
        }
        SessionState state = currentState.get();
        return state instanceof IdleState
                || state.canRemoveUpcomingExercise(moduleStart, moduleExercises.get(0));
    }

    RemovalResult removeUpcomingModule(int selectedExerciseIndex, TherapyModule module) {
        if (module == null) {
            return failure("Select an exercise that belongs to a module.");
        }
        TherapyProtocol protocol = protocolForExerciseEdits();
        if (protocol == null) {
            return failure("Module removal is available in the protocol preview or during an active protocol session.");
        }
        if (!canRemoveUpcomingModule(selectedExerciseIndex, module)) {
            return failure("The whole module must be upcoming before it can be removed.");
        }
        executorFor(protocol).execute(new prRemoveModuleCommand(protocol, module));
        return new RemovalResult(true, "Removed module " + module.getName() + " from the session plan.");
    }

    private int moduleExerciseStart(TherapyProtocol protocol, TherapyModule module) {
        int exerciseIndex = 0;
        for (var component : protocol.getComponents()) {
            if (component == module) {
                return exerciseIndex;
            }
            exerciseIndex += component.getExercises().size();
        }
        return -1;
    }

    /** Validates the selected occurrence again, removes it, and returns a user-facing result. */
    RemovalResult removeUpcomingExercise(int index, RehabilitationExercise exercise) {
        if (exercise == null) {
            return failure("Select an upcoming exercise to remove.");
        }

        TherapyProtocol protocol = protocolForExerciseEdits();
        if (protocol == null) {
            return failure("Removal is available in the protocol preview or during an active protocol session.");
        }
        if (index < 0 || index >= protocol.getExercises().size()) {
            return failure("The selected exercise is no longer in the session plan.");
        }
        if (!affectsOnlyUpcomingExercises(protocol, index)) {
            return failure("Only exercises that have not started yet can be removed.");
        }
        if (protocol.getExercises().get(index) != exercise) {
            return failure("The session plan changed. Select the exercise again before removing it.");
        }
        if (!canRemoveUpcomingExercise(index, exercise)) {
            return failure("Removal is unavailable in the current session state.");
        }
        executorFor(protocol).execute(new prRemoveCommand(protocol, index));
        return new RemovalResult(true, "Removed " + exercise.name() + " from the upcoming session plan.");
    }

    private static RemovalResult failure(String message) {
        return new RemovalResult(false, message);
    }

    private static AdditionResult addFailure(String message) {
        return new AdditionResult(false, message);
    }
}
