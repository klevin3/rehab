package Organization;

import Exercise.RehabilitationExercise;
import medsim.ClinicalProfileType;

import java.util.Objects;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** A named therapy protocol. */
public class TherapyProtocol {
    private final ReadOnlyStringWrapper name = new ReadOnlyStringWrapper();
    private final ReadOnlyObjectWrapper<ClinicalProfileType> targetProfile = new ReadOnlyObjectWrapper<>();
    private final ObservableList<RehabilitationExercise> exercises = FXCollections.observableArrayList();
    private final ObservableList<RehabilitationExercise> exerciseView = FXCollections.unmodifiableObservableList(exercises);

    public TherapyProtocol(String name) {
        this.name.set(normalizeName(name));
    }

    static String normalizeName(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Protocol name must not be empty or blank");
        }
        return name.strip();
    }

    public TherapyProtocol(String name, ClinicalProfileType targetProfile) {
        this(name);
        setTargetProfile(targetProfile);
    }

    public String name() {
        return name.get();
    }

    public ReadOnlyStringProperty nameProperty() {
        return name.getReadOnlyProperty();
    }

    void setName(String name) {
        this.name.set(name);
    }

    public ClinicalProfileType getTargetProfile() {
        return targetProfile.get();
    }

    public ReadOnlyObjectProperty<ClinicalProfileType> targetProfileProperty() {
        return targetProfile.getReadOnlyProperty();
    }

    public void setTargetProfile(ClinicalProfileType targetProfile) {
        this.targetProfile.set(Objects.requireNonNull(targetProfile, "targetProfile"));
    }

    public void addExercise(RehabilitationExercise exercise) {
        RehabilitationExercise prescribedExercise = Objects.requireNonNull(exercise, "exercise");
        exercises.add(prescribedExercise);
        prescribedExercise.recordPrescription();
    }

    // E1-12: remove the exercise at this position; the same exercise may appear several times,
    // so it is identified by position. The catalog is not touched.
    public RehabilitationExercise removeExerciseAt(int index) {
        if (index < 0 || index >= exercises.size()) {
            throw new IndexOutOfBoundsException("No exercise at position " + index);
        }
        RehabilitationExercise removed = exercises.remove(index);
        removed.removePrescriptionRecord();
        return removed;
    }

    public ObservableList<RehabilitationExercise> getExercises() {
        return exerciseView;
    }

    public boolean hasExercises() {
        return !exercises.isEmpty();
    }

    @Override
    public String toString() {
        return name();
    }
}
