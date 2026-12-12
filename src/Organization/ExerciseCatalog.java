package Organization;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.ExerciseContraindication;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class ExerciseCatalog {

    // internal collection of catalog exercises, kept in insertion order
    private final List<RehabilitationExercise> exercises = new ArrayList<>();

    // E1-13: who is told when the exercise list changes
    private final List<Runnable> changeListeners = new ArrayList<>();

    // E1-13: register a listener; it runs after every successful create, update and delete
    public void addChangeListener(Runnable listener) {
        changeListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    // E1-13: stop notifying a listener
    public void removeChangeListener(Runnable listener) {
        changeListeners.remove(listener);
    }

    // notifies a copy of the listeners, so a listener can unregister itself while being notified
    private void fireChanged() {
        for (Runnable listener : new ArrayList<>(changeListeners)) {
            listener.run();
        }
    }

    // create an exercise and add it to the catalog
    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal) {
        // The constructor validates the fields and throws if any is null or invalid
        return addToCatalog(new RehabilitationExercise(name, anatomicalDistrict, goal));
    }

    // same as above, also recording the maximum safe heart rate
    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict,
                                                 ExerciseGoal goal, int maxSafeHeartRateBpm) {
        return addToCatalog(new RehabilitationExercise(name, anatomicalDistrict, goal, maxSafeHeartRateBpm));
    }

    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict,
                                                 ExerciseGoal goal, int targetIntensity,
                                                 int maxSafeHeartRateBpm) {
        return createExercise(name, anatomicalDistrict, goal, targetIntensity, maxSafeHeartRateBpm, Set.of());
    }

    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict,
                                                 ExerciseGoal goal, int targetIntensity,
                                                 int maxSafeHeartRateBpm, Collection<ClinicalTag> clinicalTags) {
        return createExercise(name, anatomicalDistrict, goal, targetIntensity, maxSafeHeartRateBpm,
                clinicalTags, Set.of());
    }

    public RehabilitationExercise createExercise(String name, AnatomicalDistrict anatomicalDistrict,
                                                 ExerciseGoal goal, int targetIntensity,
                                                 int maxSafeHeartRateBpm, Collection<ClinicalTag> clinicalTags,
                                                 Collection<ExerciseContraindication> contraindications) {
        RehabilitationExercise exercise = new RehabilitationExercise(
                name, anatomicalDistrict, goal, targetIntensity, maxSafeHeartRateBpm);
        exercise.setClinicalTags(clinicalTags);
        exercise.setContraindications(contraindications);
        return addToCatalog(exercise);
    }

    // edit a catalog exercise; either every field changes or none does
    public RehabilitationExercise updateExercise(RehabilitationExercise exercise, String name,
                                                 AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal,
                                                 int targetIntensity, int maxSafeHeartRateBpm) {
        return updateExercise(exercise, name, anatomicalDistrict, goal, targetIntensity,
                maxSafeHeartRateBpm, exercise == null ? Set.of() : exercise.getClinicalTags(),
                exercise == null ? Set.of() : exercise.getContraindications());
    }

    public RehabilitationExercise updateExercise(RehabilitationExercise exercise, String name,
                                                 AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal,
                                                 int targetIntensity, int maxSafeHeartRateBpm,
                                                 Collection<ClinicalTag> clinicalTags) {
        return updateExercise(exercise, name, anatomicalDistrict, goal, targetIntensity,
                maxSafeHeartRateBpm, clinicalTags,
                exercise == null ? Set.of() : exercise.getContraindications());
    }

    public RehabilitationExercise updateExercise(RehabilitationExercise exercise, String name,
                                                 AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal,
                                                 int targetIntensity, int maxSafeHeartRateBpm,
                                                 Collection<ClinicalTag> clinicalTags,
                                                 Collection<ExerciseContraindication> contraindications) {
        Objects.requireNonNull(exercise, "exercise");
        if (!containsExercise(exercise)) {
            throw new IllegalArgumentException("The exercise is not in the catalog");
        }
        // Validate every new value first: building a temporary exercise throws if any is invalid
        RehabilitationExercise validated = new RehabilitationExercise(
                name, anatomicalDistrict, goal, targetIntensity, maxSafeHeartRateBpm);
        validated.setClinicalTags(clinicalTags);
        validated.setContraindications(contraindications);
        // The name may be reused only by the exercise being edited
        if (containsName(validated.name(), exercise)) {
            throw new IllegalArgumentException("An exercise named \"" + validated.name() + "\" already exists");
        }
        // Everything is valid, so these setters cannot fail halfway
        exercise.setName(validated.name());
        exercise.setAnatomicalDistrict(validated.getAnatomicalDistrict());
        exercise.setGoal(validated.getGoal());
        exercise.setTargetIntensity(validated.getTargetIntensity());
        exercise.setMaxSafeHeartRateBpm(validated.getMaxSafeHeartRateBpm());
        exercise.setClinicalTags(validated.getClinicalTags());
        exercise.setContraindications(validated.getContraindications());
        fireChanged();
        return exercise;
    }

    // E1-10: remove an exercise from the catalog; it is found by identity, not by name
    public void deleteExercise(RehabilitationExercise exercise) {
        Objects.requireNonNull(exercise, "exercise");
        boolean removed = exercises.removeIf(existing -> existing == exercise);
        if (!removed) {
            throw new IllegalArgumentException("The exercise is not in the catalog");
        }
        fireChanged();
    }

    private RehabilitationExercise addToCatalog(RehabilitationExercise exercise) {
        // Task 5: reject a name already in the catalog (case-insensitive)
        if (containsName(exercise.name(), null)) {
            throw new IllegalArgumentException("An exercise named \"" + exercise.name() + "\" already exists");
        }
        // Add only after successful creation, so a failure leaves the catalog unchanged
        exercises.add(exercise);
        fireChanged();
        return exercise;
    }

    // expose the exercises as a read-only view
    public List<RehabilitationExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }

    // True if another exercise already has this name; "ignored" is the exercise being edited, if any
    private boolean containsName(String name, RehabilitationExercise ignored) {
        return exercises.stream()
                .anyMatch(existing -> existing != ignored && existing.name().equalsIgnoreCase(name));
    }

    // Identity check, so two different exercises with equal fields are not confused
    private boolean containsExercise(RehabilitationExercise exercise) {
        return exercises.stream().anyMatch(existing -> existing == exercise);
    }
}
