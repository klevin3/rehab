package Funcions.prCommands;

import Exercise.RehabilitationExercise;
import Organization.TherapyModule;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Reorders one exercise occurrence within its module and supports undo and redo. */
public final class prMoveExerciseWithinModuleCommand implements prCommandInterface {
    private final TherapyProtocol protocol;
    private final TherapyModule module;
    private final int fromIndex;
    private final int direction;
    private final int toIndex;
    private final RehabilitationExercise exercise;

    public prMoveExerciseWithinModuleCommand(
            TherapyProtocol protocol, TherapyModule module, int fromIndex, int direction) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.module = Objects.requireNonNull(module, "module");
        if (protocol.indexOfModule(module) < 0) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        this.fromIndex = fromIndex;
        this.direction = direction;
        this.toIndex = module.exerciseMoveDestinationIndex(fromIndex, direction);
        this.exercise = module.getExercises().get(fromIndex);
    }

    @Override
    public void execute() {
        requireExerciseAt(fromIndex);
        int movedTo = protocol.moveExerciseWithinModule(module, fromIndex, direction)
                - protocol.indexOfModule(module);
        if (movedTo != toIndex) {
            throw new IllegalArgumentException("The module order changed. Select the exercise again.");
        }
    }

    @Override
    public void undo() {
        requireExerciseAt(toIndex);
        int restoredTo = protocol.moveExerciseWithinModule(module, toIndex, -direction)
                - protocol.indexOfModule(module);
        if (restoredTo != fromIndex) {
            throw new IllegalArgumentException("The module order changed. Select the exercise again.");
        }
    }

    @Override
    public void redo() {
        execute();
    }

    @Override
    public int firstAffectedIndexOnUndo() {
        return firstAffectedIndex();
    }

    @Override
    public int firstAffectedIndexOnRedo() {
        return firstAffectedIndex();
    }

    private int firstAffectedIndex() {
        int moduleStart = protocol.indexOfModule(module);
        return moduleStart < 0 ? -1 : moduleStart + Math.min(fromIndex, toIndex);
    }

    private void requireExerciseAt(int index) {
        if (protocol.indexOfModule(module) < 0 || index < 0 || index >= module.getExercises().size()
                || module.getExercises().get(index) != exercise) {
            throw new IllegalArgumentException("The module order changed. Select the exercise again.");
        }
    }
}
