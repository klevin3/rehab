package Funcions.commands;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Appends an exercise to an existing therapy protocol. */
public class addCommand implements commandInterface {
    private final TherapyProtocol protocol;
    private final RehabilitationExercise exercise;
    private int exerciseIndex;

    public addCommand(TherapyProtocol protocol, RehabilitationExercise exercise) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.exercise = Objects.requireNonNull(exercise, "exercise");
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
