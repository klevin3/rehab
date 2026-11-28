package Organization;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ExerciseCatalog {

    // Task 3: internal collection of catalog exercises, kept in insertion order
    private final List<RehabilitationExercise> exercises = new ArrayList<>();

    // Task 4: create an exercise and add it to the catalog
    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal) {
        // The constructor validates the fields and throws if any is null or invalid
        return addToCatalog(new RehabilitationExercise(name, anatomicalDistrict, goal));
    }

    // Task 4: same as above, also recording the maximum safe heart rate
    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict,
                                                 ExerciseGoal goal, int maxSafeHeartRateBpm) {
        return addToCatalog(new RehabilitationExercise(name, anatomicalDistrict, goal, maxSafeHeartRateBpm));
    }

    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict,
                                                 ExerciseGoal goal, int targetIntensity,
                                                 int maxSafeHeartRateBpm) {
        return addToCatalog(new RehabilitationExercise(
                name, anatomicalDistrict, goal, targetIntensity, maxSafeHeartRateBpm));
    }

    private RehabilitationExercise addToCatalog(RehabilitationExercise exercise) {
        // Task 5: reject a name already in the catalog (case-insensitive)
        if (containsName(exercise.name())) {
            throw new IllegalArgumentException("An exercise named \"" + exercise.name() + "\" already exists");
        }
        // Add only after successful creation, so a failure leaves the catalog unchanged
        exercises.add(exercise);
        return exercise;
    }

    // Task 6: expose the exercises as a read-only view
    public List<RehabilitationExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }

    private boolean containsName(String name) {
        return exercises.stream().anyMatch(existing -> existing.name().equalsIgnoreCase(name));
    }
}
