package Organization;

import Exercise.RehabilitationExercise;
import medsim.ClinicalProfileType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** A named therapy protocol. */
public class TherapyProtocol {
    private final String name;
    private ClinicalProfileType targetProfile;
    private final List<RehabilitationExercise> exercises = new ArrayList<>();

    public TherapyProtocol(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Protocol name must not be empty or blank");
        }
        this.name = name.strip();
    }

    public TherapyProtocol(String name, ClinicalProfileType targetProfile) {
        this(name);
        setTargetProfile(targetProfile);
    }

    public String name() {
        return name;
    }

    public ClinicalProfileType getTargetProfile() {
        return targetProfile;
    }

    public void setTargetProfile(ClinicalProfileType targetProfile) {
        this.targetProfile = Objects.requireNonNull(targetProfile, "targetProfile");
    }

    public void addExercise(RehabilitationExercise exercise) {
        exercises.add(Objects.requireNonNull(exercise, "exercise"));
    }

    // E1-12: remove the exercise at this position; the same exercise may appear several times,
    // so it is identified by position. The catalog is not touched.
    public RehabilitationExercise removeExerciseAt(int index) {
        if (index < 0 || index >= exercises.size()) {
            throw new IndexOutOfBoundsException("No exercise at position " + index);
        }
        return exercises.remove(index);
    }

    public List<RehabilitationExercise> getExercises() {
        return Collections.unmodifiableList(exercises);
    }

    public boolean hasExercises() {
        return !exercises.isEmpty();
    }

    @Override
    public String toString() {
        return name;
    }
}
