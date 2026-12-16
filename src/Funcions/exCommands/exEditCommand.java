package Funcions.exCommands;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import java.util.Collection;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Set;

public class exEditCommand implements exCommandInterface {
    private final ExerciseCatalog catalog;
    private final RehabilitationExercise exercise;
    private final ExerciseValues before;
    private final ExerciseValues after;

    public exEditCommand(ExerciseCatalog catalog, RehabilitationExercise exercise, String name,
                               AnatomicalDistrict district, ExerciseGoal goal, int targetIntensity,
                               int maxSafeHeartRateBpm, Collection<ClinicalTag> clinicalTags) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.exercise = Objects.requireNonNull(exercise, "exercise");
        this.before = new ExerciseValues(exercise.name(), exercise.getAnatomicalDistrict(), exercise.getGoal(),
                exercise.getTargetIntensity(), exercise.getMaxSafeHeartRateBpm(),
                Set.copyOf(exercise.getClinicalTags()));
        this.after = new ExerciseValues(name, district, goal, targetIntensity, maxSafeHeartRateBpm,
                new ArrayList<>(Objects.requireNonNull(clinicalTags, "Clinical tags are required")));
    }

    @Override
    public RehabilitationExercise exercise() {
        return exercise;
    }

    @Override
    public void execute() {
        apply(after);
    }

    @Override
    public void undo() {
        apply(before);
    }

    @Override
    public void redo() {
        apply(after);
    }

    private void apply(ExerciseValues values) {
        catalog.updateExercise(exercise, values.name(), values.district(), values.goal(), values.targetIntensity(),
                values.maxSafeHeartRateBpm(), values.clinicalTags());
    }

    private record ExerciseValues(String name, AnatomicalDistrict district, ExerciseGoal goal, int targetIntensity,
                                  int maxSafeHeartRateBpm, Collection<ClinicalTag> clinicalTags) {}
}
