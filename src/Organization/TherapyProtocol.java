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
import java.util.TreeSet;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/** A named therapy protocol. */
public class TherapyProtocol {
    /** Immutable deep snapshot of protocol module structure; exercise leaves retain catalog identity. */
    public static final class StructureSnapshot {
        private final TherapyProtocol owner;
        private final List<ProtocolComponent> components;

        private StructureSnapshot(TherapyProtocol owner, List<ProtocolComponent> components) {
            this.owner = owner;
            this.components = copyComponents(components);
        }
    }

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
        String normalizedName = name.strip();
        if (normalizedName.codePoints().noneMatch(Character::isLetterOrDigit)) {
            throw new IllegalArgumentException("Protocol name must contain at least one letter or number");
        }
        return normalizedName;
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

    /** Inserts a top-level exercise at a boundary in the flattened exercise list. */
    public void insertExerciseAt(int index, RehabilitationExercise exercise) {
        Objects.checkIndex(index, exercises.size() + 1);
        RehabilitationExercise prescribedExercise = Objects.requireNonNull(exercise, "exercise");
        int componentIndex = 0;
        int offset = 0;
        while (offset < index) {
            offset += components.get(componentIndex++).getExercises().size();
        }
        if (offset != index) {
            throw new IllegalArgumentException("Cannot insert a top-level exercise inside a module");
        }
        components.add(componentIndex, prescribedExercise);
        refreshExerciseView();
        prescribedExercise.recordPrescription();
    }

    /** Read-only observable view of top-level exercises and modules in protocol order. */
    public ObservableList<ProtocolComponent> getComponents() {
        return componentView;
    }

    /** Captures the current module tree for an atomic undoable module operation. */
    public StructureSnapshot captureStructure() {
        return new StructureSnapshot(this, components);
    }

    /** Reports whether the current protocol has the exact component tree stored in the snapshot. */
    public boolean hasStructure(StructureSnapshot snapshot) {
        return snapshot != null && snapshot.owner == this && sameComponents(components, snapshot.components);
    }

    /** Restores a prior module tree and reconciles prescription counts for its exercise occurrences. */
    public void restoreStructure(StructureSnapshot snapshot) {
        if (snapshot == null || snapshot.owner != this) {
            throw new IllegalArgumentException("The protocol snapshot is invalid");
        }
        Map<RehabilitationExercise, Integer> currentCounts = exerciseOccurrenceCounts(components);
        Map<RehabilitationExercise, Integer> targetCounts = exerciseOccurrenceCounts(snapshot.components);
        Set<RehabilitationExercise> exercisesToUpdate =
                Collections.newSetFromMap(new IdentityHashMap<>());
        exercisesToUpdate.addAll(currentCounts.keySet());
        exercisesToUpdate.addAll(targetCounts.keySet());
        for (RehabilitationExercise exercise : exercisesToUpdate) {
            int current = currentCounts.getOrDefault(exercise, 0);
            int target = targetCounts.getOrDefault(exercise, 0);
            if (current > target && exercise.getPrescriptionCount() < current - target) {
                throw new IllegalStateException("Exercise prescription counts are no longer valid");
            }
        }
        for (RehabilitationExercise exercise : exercisesToUpdate) {
            int difference = targetCounts.getOrDefault(exercise, 0) - currentCounts.getOrDefault(exercise, 0);
            for (int count = 0; count < difference; count++) {
                exercise.recordPrescription();
            }
            for (int count = difference; count < 0; count++) {
                exercise.removePrescriptionRecord();
            }
        }
        components.setAll(copyComponents(snapshot.components));
        refreshExerciseView();
    }

    private static List<ProtocolComponent> copyComponents(List<ProtocolComponent> source) {
        return source.stream()
                .map(component -> component instanceof TherapyModule module
                        ? module.copyStructure()
                        : component)
                .toList();
    }

    private static boolean sameComponents(List<ProtocolComponent> first, List<ProtocolComponent> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int index = 0; index < first.size(); index++) {
            ProtocolComponent left = first.get(index);
            ProtocolComponent right = second.get(index);
            if (left instanceof TherapyModule leftModule && right instanceof TherapyModule rightModule) {
                if (!leftModule.getName().equals(rightModule.getName())
                        || !sameComponents(leftModule.getComponents(), rightModule.getComponents())) {
                    return false;
                }
            } else if (left != right) {
                return false;
            }
        }
        return true;
    }

    private static Map<RehabilitationExercise, Integer> exerciseOccurrenceCounts(
            List<ProtocolComponent> source) {
        Map<RehabilitationExercise, Integer> counts = new IdentityHashMap<>();
        for (ProtocolComponent component : source) {
            for (RehabilitationExercise exercise : component.getExercises()) {
                counts.merge(exercise, 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Moves a standalone exercise to its final index among the top-level items. */
    public void moveStandaloneExercise(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= components.size() || toIndex < 0 || toIndex >= components.size()
                || !(components.get(fromIndex) instanceof RehabilitationExercise)) {
            throw new IllegalArgumentException("Select a standalone exercise and a valid destination.");
        }
        if (fromIndex == toIndex) {
            return;
        }
        var reordered = new ArrayList<>(components);
        reordered.add(toIndex, reordered.remove(fromIndex));
        components.setAll(reordered);
        refreshExerciseView();
    }

    /** Moves a top-level module as one item to its final index among protocol components. */
    public void moveModule(TherapyModule module, int toIndex) {
        if (module == null) {
            throw new IllegalArgumentException("Select a module to move");
        }
        int fromIndex = -1;
        for (int index = 0; index < components.size(); index++) {
            if (components.get(index) == module) {
                fromIndex = index;
                break;
            }
        }
        if (fromIndex < 0) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        if (toIndex < 0 || toIndex >= components.size()) {
            throw new IllegalArgumentException("Choose a valid destination for the module");
        }
        if (fromIndex == toIndex) {
            return;
        }

        List<ProtocolComponent> reordered = new ArrayList<>(components);
        reordered.add(toIndex, reordered.remove(fromIndex));
        components.setAll(reordered);
        refreshExerciseView();
    }

    /** Moves an exercise within a selected module and returns its new flattened protocol position. */
    public int moveExerciseWithinModule(TherapyModule module, int moduleExerciseIndex, int direction) {
        int moduleStart = indexOfModule(module);
        if (moduleStart < 0) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        int destination = module.exerciseMoveDestinationIndex(moduleExerciseIndex, direction);
        int movedTo = module.moveExerciseAt(moduleExerciseIndex, direction);
        refreshExerciseView();
        if (movedTo != destination) {
            throw new IllegalStateException("The exercise position changed while it was being moved.");
        }
        return moduleStart + movedTo;
    }

    /** Returns the flattened protocol index where this module starts, or -1 if it is absent. */
    public int indexOfModule(TherapyModule module) {
        if (module == null) {
            return -1;
        }
        int offset = 0;
        for (ProtocolComponent component : components) {
            if (component == module) {
                return offset;
            }
            if (component instanceof TherapyModule nested) {
                int nestedStart = findModuleStart(nested, module, offset);
                if (nestedStart >= 0) {
                    return nestedStart;
                }
            }
            offset += component.getExercises().size();
        }
        return -1;
    }

    private int findModuleStart(TherapyModule parent, TherapyModule target, int baseIndex) {
        int offset = baseIndex;
        for (ProtocolComponent component : parent.getComponents()) {
            if (component == target) {
                return offset;
            }
            if (component instanceof TherapyModule nested) {
                int nestedStart = findModuleStart(nested, target, offset);
                if (nestedStart >= 0) {
                    return nestedStart;
                }
            }
            offset += component.getExercises().size();
        }
        return -1;
    }

    /** Groups the earliest top-level occurrences matching the selected exercises. */
    public TherapyModule groupExercises(String moduleName, Collection<RehabilitationExercise> selectedExercises) {
        Objects.requireNonNull(selectedExercises, "selectedExercises");
        IdentityHashMap<RehabilitationExercise, Integer> remainingSelections = new IdentityHashMap<>();
        for (RehabilitationExercise exercise : selectedExercises) {
            RehabilitationExercise validExercise = Objects.requireNonNull(exercise, "selected exercise");
            remainingSelections.merge(validExercise, 1, Integer::sum);
        }
        List<Integer> selectedPositions = new ArrayList<>();
        for (int position = 0; position < components.size(); position++) {
            ProtocolComponent component = components.get(position);
            if (component instanceof RehabilitationExercise exercise
                    && remainingSelections.getOrDefault(exercise, 0) > 0) {
                selectedPositions.add(position);
                int remaining = remainingSelections.get(exercise) - 1;
                if (remaining == 0) {
                    remainingSelections.remove(exercise);
                } else {
                    remainingSelections.put(exercise, remaining);
                }
            }
        }
        if (!remainingSelections.isEmpty()) {
            throw new IllegalArgumentException("Every selected exercise must be a top-level item in this protocol");
        }
        return groupExercisesAtPositions(moduleName, selectedPositions);
    }

    /** Groups the selected top-level rows in protocol order at the first selected position. */
    public TherapyModule groupExercisesAtPositions(String moduleName, Collection<Integer> selectedPositions) {
        var positions = topLevelExercisePositions(selectedPositions);
        List<RehabilitationExercise> orderedSelection = positions.stream()
                .map(position -> (RehabilitationExercise) components.get(position))
                .toList();
        TherapyModule module = TherapyModule.createFromSelection(moduleName, orderedSelection, exercises);
        if (containsModuleName(module.getName(), null)) {
            throw new IllegalArgumentException(
                    "A module named \"" + module.getName() + "\" already exists in this protocol");
        }

        List<ProtocolComponent> regrouped = new ArrayList<>();
        int firstSelectedPosition = positions.first();
        for (int position = 0; position < components.size(); position++) {
            ProtocolComponent component = components.get(position);
            if (position == firstSelectedPosition) {
                regrouped.add(module);
            }
            if (!positions.contains(position)) {
                regrouped.add(component);
            }
        }
        components.setAll(regrouped);
        refreshExerciseView();
        return module;
    }

    private TreeSet<Integer> topLevelExercisePositions(Collection<Integer> selectedPositions) {
        var positions = new TreeSet<>(selectedPositions);
        if (positions.size() != selectedPositions.size()) {
            throw new IllegalArgumentException("Select each exercise row only once");
        }
        for (int position : positions) {
            if (position < 0 || position >= components.size()
                    || !(components.get(position) instanceof RehabilitationExercise)) {
                throw new IllegalArgumentException(
                        "Every selected exercise must be a top-level item in this protocol");
            }
        }
        return positions;
    }

    /** Duplicates a top-level module and inserts the independent copy immediately after it. */
    public TherapyModule duplicateModule(TherapyModule module) {
        Objects.requireNonNull(module, "module");
        int sourceIndex = -1;
        for (int index = 0; index < components.size(); index++) {
            if (components.get(index) == module) {
                sourceIndex = index;
                break;
            }
        }
        if (sourceIndex < 0) {
            throw new IllegalArgumentException("The module is no longer in this protocol");
        }
        List<RehabilitationExercise> sourceExercises = module.getExercises();
        if (sourceExercises.size() < 2) {
            throw new IllegalArgumentException("Only modules with at least two exercises can be duplicated");
        }
        String baseName = module.getName() + " (copy)";
        String duplicateName = baseName;
        int copyNumber = 2;
        while (containsModuleName(duplicateName, null)) {
            duplicateName = module.getName() + " (copy " + copyNumber++ + ")";
        }
        TherapyModule duplicate = module.duplicate(duplicateName);
        List<ProtocolComponent> updated = new ArrayList<>(components);
        int insertionIndex = sourceIndex + 1;
        while (insertionIndex < updated.size()
                && updated.get(insertionIndex) instanceof TherapyModule adjacent
                && isCopyOf(adjacent, module.getName())) {
            insertionIndex++;
        }
        updated.add(insertionIndex, duplicate);
        components.setAll(updated);
        duplicate.getExercises().forEach(RehabilitationExercise::recordPrescription);
        refreshExerciseView();
        return duplicate;
    }

    /** Replaces a top-level module with its recursively flattened exercises in the same position. */
    public void ungroupModule(TherapyModule module) {
        if (module == null) {
            throw new IllegalArgumentException("Select a module to ungroup");
        }
        int moduleIndex = -1;
        for (int index = 0; index < components.size(); index++) {
            if (components.get(index) == module) {
                moduleIndex = index;
                break;
            }
        }
        if (moduleIndex < 0) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }

        List<ProtocolComponent> ungrouped = new ArrayList<>(components.size() - 1 + module.getExercises().size());
        for (int index = 0; index < components.size(); index++) {
            if (index == moduleIndex) {
                ungrouped.addAll(module.getExercises());
            } else {
                ungrouped.add(components.get(index));
            }
        }
        components.setAll(ungrouped);
        refreshExerciseView();
    }

    /** Moves selected direct exercise children out of a module to the protocol level. */
    public void removeExercisesFromModule(TherapyModule module, List<Integer> selectedPositions) {
        if (module == null || components.stream().noneMatch(component -> component == module)) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        Objects.requireNonNull(selectedPositions, "Selected module exercises are required");
        if (selectedPositions.isEmpty()) {
            throw new IllegalArgumentException("Select at least one exercise to remove from the module");
        }

        List<Integer> positions = selectedPositions.stream()
                .map(position -> Objects.requireNonNull(position, "Exercise position is required"))
                .distinct()
                .sorted()
                .toList();
        if (positions.size() != selectedPositions.size()) {
            throw new IllegalArgumentException("An exercise was selected more than once");
        }
        List<ProtocolComponent> moduleChildren = module.getComponents();
        for (int position : positions) {
            if (position < 0 || position >= moduleChildren.size()
                    || !(moduleChildren.get(position) instanceof RehabilitationExercise)) {
                throw new IllegalArgumentException("A selected exercise is no longer in the module");
            }
        }

        List<RehabilitationExercise> extracted = positions.stream()
                .map(position -> (RehabilitationExercise) moduleChildren.get(position))
                .toList();
        for (int index = positions.size() - 1; index >= 0; index--) {
            module.removeComponentAt(positions.get(index));
        }

        int moduleIndex = 0;
        while (components.get(moduleIndex) != module) {
            moduleIndex++;
        }
        List<ProtocolComponent> updated = new ArrayList<>(components);
        int insertionIndex = moduleIndex + 1;
        if (module.getExercises().size() < 2) {
            // A protocol module is valid only while it contains at least two exercises.
            // If extraction would leave a singleton, eject that last exercise too.
            extracted = new ArrayList<>(extracted);
            extracted.addAll(module.getExercises());
            updated.remove(moduleIndex);
            insertionIndex = moduleIndex;
        }
        updated.addAll(insertionIndex, extracted);
        components.setAll(updated);
        refreshExerciseView();
    }

    private boolean containsModuleName(String candidate, TherapyModule ignored) {
        return components.stream().filter(TherapyModule.class::isInstance)
                .map(TherapyModule.class::cast)
                .anyMatch(existing -> existing != ignored && existing.getName().equals(candidate));
    }

    private boolean isCopyOf(TherapyModule candidate, String originalName) {
        String prefix = originalName + " (copy";
        String candidateName = candidate.getName();
        return candidateName.equalsIgnoreCase(originalName + " (copy)")
                || (candidateName.regionMatches(true, 0, prefix + " ", 0, prefix.length() + 1)
                && candidateName.endsWith(")"));
    }

    /** Adds exercises from the catalog to a top-level module and updates prescription counts. */
    public void addExercisesToModule(
            TherapyModule module,
            Collection<RehabilitationExercise> selectedExercises,
            Collection<RehabilitationExercise> availableCatalogExercises) {
        if (module == null || components.stream().noneMatch(component -> component == module)) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        module.addExercises(selectedExercises, availableCatalogExercises);
        selectedExercises.forEach(RehabilitationExercise::recordPrescription);
        refreshExerciseView();
    }

    /** Appends existing top-level exercise occurrences to the module in protocol order. */
    public void moveExercisesToModule(TherapyModule module, List<Integer> selectedPositions) {
        if (module == null || components.stream().noneMatch(component -> component == module)) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        var positions = topLevelExercisePositions(selectedPositions);
        if (positions.isEmpty()) {
            throw new IllegalArgumentException("Select at least one exercise to add");
        }

        var remaining = new ArrayList<>(components);
        for (int position : positions.descendingSet()) {
            remaining.remove(position);
        }
        for (int position : positions) {
            module.addComponent(components.get(position));
        }
        components.setAll(remaining);
        refreshExerciseView();
    }

    /** Deletes a top-level module and all nested exercise occurrences from this protocol. */
    public void deleteModule(TherapyModule module) {
        removeModuleForUndo(module);
    }

    public record ModuleRemoval(TherapyModule module, int exerciseIndex, Runnable restore) {}

    /** Removes a top-level module and captures its exact position and exercise counts for undo. */
    public ModuleRemoval removeModuleForUndo(TherapyModule module) {
        if (module == null) {
            throw new IllegalArgumentException("Select a module to delete");
        }
        int index = -1;
        for (int candidate = 0; candidate < components.size(); candidate++) {
            if (components.get(candidate) == module) {
                index = candidate;
                break;
            }
        }
        if (index < 0) {
            throw new IllegalArgumentException("The selected module is no longer in this protocol");
        }
        int exerciseIndex = 0;
        for (int position = 0; position < index; position++) {
            exerciseIndex += components.get(position).getExercises().size();
        }
        List<RehabilitationExercise> removedExercises = module.getExercises();
        int originalIndex = index;
        components.remove(index);
        removedExercises.forEach(RehabilitationExercise::removePrescriptionRecord);
        refreshExerciseView();
        return new ModuleRemoval(module, exerciseIndex, () -> {
            components.add(originalIndex, module);
            removedExercises.forEach(RehabilitationExercise::recordPrescription);
            refreshExerciseView();
        });
    }

    // E1-12: remove the exercise at this position; the same exercise may appear several times,
    // so it is identified by position. The catalog is not touched.
    public RehabilitationExercise removeExerciseAt(int index) {
        return removeExerciseForUndo(index).exercise();
    }

    public record ExerciseRemoval(RehabilitationExercise exercise, Runnable restore) {}

    /** Removes a flattened occurrence and captures the exact place to restore it. */
    public ExerciseRemoval removeExerciseForUndo(int index) {
        Objects.checkIndex(index, exercises.size());
        return removeExerciseForUndo(index, null);
    }

    private ExerciseRemoval removeExerciseForUndo(int index, TherapyModule parent) {
        var children = parent == null ? components : parent.getComponents();
        for (int position = 0; position < children.size(); position++) {
            ProtocolComponent component = children.get(position);
            int count = component.getExercises().size();
            if (index >= count) {
                index -= count;
                continue;
            }
            if (component instanceof TherapyModule module) {
                return removeExerciseForUndo(index, module);
            }
            var exercise = (RehabilitationExercise) component;
            int originalPosition = position;
            if (parent == null) {
                components.remove(position);
            } else {
                parent.removeComponentAt(position);
            }
            exercise.removePrescriptionRecord();
            refreshExerciseView();
            return new ExerciseRemoval(exercise, () -> {
                if (parent == null) {
                    components.add(originalPosition, exercise);
                } else {
                    parent.insertComponentAt(originalPosition, exercise);
                }
                exercise.recordPrescription();
                refreshExerciseView();
            });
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
