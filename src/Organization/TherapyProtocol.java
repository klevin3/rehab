package Organization;

import Exercise.RehabilitationExercise;
import Protocol.ProtocolComponent;
import medsim.ClinicalProfileType;

import java.util.Objects;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.Collections;
import java.util.IdentityHashMap;

/** A named therapy protocol. */
public class TherapyProtocol {
    private final ReadOnlyStringWrapper name = new ReadOnlyStringWrapper();
    private final ReadOnlyObjectWrapper<ClinicalProfileType> targetProfile = new ReadOnlyObjectWrapper<>();
    private final ObservableList<ProtocolComponent> components = FXCollections.observableArrayList();
    private final ObservableList<ProtocolComponent> componentView = FXCollections.unmodifiableObservableList(components);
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
        components.add(prescribedExercise);
        refreshExerciseView();
        prescribedExercise.recordPrescription();
    }

    /** Read-only observable view of top-level exercises and modules in protocol order. */
    public ObservableList<ProtocolComponent> getComponents() {
        return componentView;
    }

    /** Groups selected top-level exercise leaves into one module at the first selected position. */
    public TherapyModule groupExercises(String moduleName, Collection<RehabilitationExercise> selectedExercises) {
        Objects.requireNonNull(selectedExercises, "selectedExercises");
        Set<RehabilitationExercise> selected = Collections.newSetFromMap(new IdentityHashMap<>());
        for (RehabilitationExercise exercise : selectedExercises) {
            RehabilitationExercise validExercise = Objects.requireNonNull(exercise, "selected exercise");
            if (!selected.add(validExercise)) {
                throw new IllegalArgumentException("An exercise cannot be selected more than once");
            }
        }
        List<RehabilitationExercise> orderedSelection = new ArrayList<>();
        List<Integer> selectedPositions = new ArrayList<>();
        for (int position = 0; position < components.size(); position++) {
            ProtocolComponent component = components.get(position);
            if (component instanceof RehabilitationExercise exercise && selected.contains(exercise)) {
                orderedSelection.add(exercise);
                selectedPositions.add(position);
            }
        }
        if (orderedSelection.size() != selected.size()) {
            throw new IllegalArgumentException("Every selected exercise must be a top-level item in this protocol");
        }
        for (int index = 1; index < selectedPositions.size(); index++) {
            if (selectedPositions.get(index) != selectedPositions.get(index - 1) + 1) {
                throw new IllegalArgumentException(
                        "Select consecutive exercises to preserve the protocol order");
            }
        }
        TherapyModule module = TherapyModule.createFromSelection(moduleName, orderedSelection, exercises);

        List<ProtocolComponent> regrouped = new ArrayList<>();
        boolean moduleInserted = false;
        for (ProtocolComponent component : components) {
            if (component instanceof RehabilitationExercise exercise && selected.contains(exercise)) {
                if (!moduleInserted) {
                    regrouped.add(module);
                    moduleInserted = true;
                }
            } else {
                regrouped.add(component);
            }
        }
        components.setAll(regrouped);
        refreshExerciseView();
        return module;
    }

    // E1-12: remove the exercise at this position; the same exercise may appear several times,
    // so it is identified by position. The catalog is not touched.
    public RehabilitationExercise removeExerciseAt(int index) {
        if (index < 0 || index >= exercises.size()) {
            throw new IndexOutOfBoundsException("No exercise at position " + index);
        }
        int offset = 0;
        for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
            ProtocolComponent component = components.get(componentIndex);
            int componentExerciseCount = component.getExercises().size();
            if (index < offset + componentExerciseCount) {
                RehabilitationExercise removed;
                if (component instanceof RehabilitationExercise exercise) {
                    components.remove(componentIndex);
                    removed = exercise;
                    removed.removePrescriptionRecord();
                } else {
                    removed = ((TherapyModule) component).removeExerciseAt(index - offset);
                }
                refreshExerciseView();
                return removed;
            }
            offset += componentExerciseCount;
        }
        throw new IndexOutOfBoundsException("No exercise at position " + index);
    }

    public ObservableList<RehabilitationExercise> getExercises() {
        return exerciseView;
    }

    public boolean hasExercises() {
        return !exercises.isEmpty();
    }

    private void refreshExerciseView() {
        List<RehabilitationExercise> flattened = new ArrayList<>();
        for (ProtocolComponent component : components) {
            flattened.addAll(component.getExercises());
        }
        exercises.setAll(flattened);
    }

    @Override
    public String toString() {
        return name();
    }
}
