
package Funcions.commands;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Removes the last exercise from a protocol. */
public class removeCommand implements commandInterface {
    private final TherapyProtocol protocol;
    private final RehabilitationExercise exercise;
    private int exerciseIndex;

    public removeCommand(TherapyProtocol protocol, RehabilitationExercise exercise) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.exercise = Objects.requireNonNull(exercise, "exercise");
    }

    @Override
    public void execute() {
        exerciseIndex = protocol.getExercises().size()-1;
        protocol.removeExerciseAt(exerciseIndex);
    }

    @Override
    public void undo() {
        protocol.insertExerciseAt(exerciseIndex, exercise);
    }

    @Override
    public void redo() {
        execute();
    }
}
