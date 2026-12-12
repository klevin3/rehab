
package Funcions.commands;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Removes the last exercise from a protocol. */
public class removeCommand implements commandInterface {
    private final TherapyProtocol protocol;
    private final RehabilitationExercise exercise;
    private final int componentIndex;
    private int exerciseIndex;

    public removeCommand(TherapyProtocol protocol, RehabilitationExercise exercise) {
        this(protocol, exercise, protocol.getComponents().size() - 1);
    }

    public removeCommand(TherapyProtocol protocol, RehabilitationExercise exercise, int componentIndex) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.exercise = Objects.requireNonNull(exercise, "exercise");
        this.componentIndex = componentIndex;
    }

    @Override
    public void execute() {
        exerciseIndex = protocol.getExercises().size()-1;
        protocol.removeExerciseAt(exerciseIndex);
    }

    @Override
    public void undo() {
        protocol.insertExerciseAtComponent(componentIndex, exercise);
    }

    @Override
    public void redo() {
        execute();
    }
}
