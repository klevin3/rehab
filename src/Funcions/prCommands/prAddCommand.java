package Funcions.prCommands;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Appends an exercise to an existing therapy protocol. */
public class prAddCommand implements prCommandInterface {
    private final TherapyProtocol protocol;
    private final RehabilitationExercise exercise;
    private int exerciseIndex = -1;

    public prAddCommand(TherapyProtocol protocol, RehabilitationExercise exercise) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.exercise = Objects.requireNonNull(exercise, "exercise");
    }

    @Override
    public int firstAffectedIndexOnUndo() {
        return exerciseIndex == protocol.getExercises().size() - 1 ? exerciseIndex : -1;
    }

    @Override
    public int firstAffectedIndexOnRedo() {
        return protocol.getExercises().size();
    }

    @Override
    public void execute() {
        exerciseIndex = protocol.getExercises().size();
        protocol.addExercise(exercise);
    }

    @Override
    public void undo() {
        protocol.removeExerciseAt(exerciseIndex);
    }

    @Override
    public void redo() {
        execute();
    }
}
