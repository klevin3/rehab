package Funcions.commands;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import java.util.Objects;

public class editExerciseCommand implements commandInterface {
    private final ExerciseCatalog catalog;
    private final RehabilitationExercise exercise;
    private final ExerciseValues before;
    private final ExerciseValues after;

    public editExerciseCommand(ExerciseCatalog catalog, RehabilitationExercise exercise, String name, AnatomicalDistrict district, ExerciseGoal goal, int targetIntensity, int maxSafeHeartRateBpm) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.exercise = Objects.requireNonNull(exercise, "exercise");
        this.before = new ExerciseValues(exercise.name(), exercise.getAnatomicalDistrict(), exercise.getGoal(), exercise.getTargetIntensity(), exercise.getMaxSafeHeartRateBpm());
        this.after = new ExerciseValues(name, district, goal, targetIntensity, maxSafeHeartRateBpm);
    }

    public boolean checkInstance(RehabilitationExercise exercise) {
        return this.exercise == exercise;
    }

    @Override
    public void execute() {
        catalog.updateExercise(exercise, after.name(), after.district(), after.goal(), after.targetIntensity(), after.maxSafeHeartRateBpm());
    }

    @Override
    public void undo() {
        catalog.updateExercise(exercise, before.name(), before.district(), before.goal(), before.targetIntensity(), before.maxSafeHeartRateBpm());
    }

    @Override 
    public void redo() {
        catalog.updateExercise(exercise, after.name(), after.district(), after.goal(), after.targetIntensity(), after.maxSafeHeartRateBpm());
    }

    private record ExerciseValues(String name, AnatomicalDistrict district, ExerciseGoal goal, int targetIntensity, int maxSafeHeartRateBpm) {}
}
