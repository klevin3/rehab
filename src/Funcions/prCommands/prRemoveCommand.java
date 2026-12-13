
package Funcions.prCommands;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Removes one exercise occurrence from a protocol. */
public class prRemoveCommand implements prCommandInterface {
    private final TherapyProtocol protocol;
    private final int exerciseIndex;
    private TherapyProtocol.ExerciseRemoval removal;

    public prRemoveCommand(TherapyProtocol protocol, RehabilitationExercise exercise) {
        this(protocol, protocol.getExercises().lastIndexOf(Objects.requireNonNull(exercise, "exercise")));
    }

    public prRemoveCommand(TherapyProtocol protocol, int exerciseIndex) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.exerciseIndex = exerciseIndex;
    }

    public int exerciseIndex() {
        return exerciseIndex;
    }

    @Override
    public int firstAffectedIndexOnUndo() {
        return exerciseIndex <= protocol.getExercises().size() ? exerciseIndex : -1;
    }

    @Override
    public int firstAffectedIndexOnRedo() {
        return exerciseIndex < protocol.getExercises().size() ? exerciseIndex : -1;
    }

    @Override
    public void execute() {
        removal = protocol.removeExerciseForUndo(exerciseIndex);
    }

    @Override
    public void undo() {
        removal.restore().run();
    }

    @Override
    public void redo() {
        execute();
    }
}
