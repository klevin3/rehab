package Organization;

import Exercise.RehabilitationExercise;
import Protocol.ProtocolComponent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/** Composite protocol item containing exercises and, recursively, other modules. */
public final class TherapyModule implements ProtocolComponent {
    private final String name;
    private final ObservableList<ProtocolComponent> components = FXCollections.observableArrayList();
    private final ObservableList<ProtocolComponent> componentView =
            FXCollections.unmodifiableObservableList(components);

    public TherapyModule(String name) {
        Objects.requireNonNull(name, "name");
        String normalized = name.strip();
        if (normalized.isEmpty() || normalized.codePoints().noneMatch(Character::isLetterOrDigit)) {
            throw new IllegalArgumentException("Module name must contain at least one letter or number");
        }
        this.name = normalized;
    }

    /**
     * Creates a module from a valid selection in a protocol. The selection must contain at least
     * two distinct exercises, and every selected exercise must still occur in that protocol.
     * Selection order becomes module order.
     */
    public static TherapyModule createFromSelection(
            String name,
            Collection<RehabilitationExercise> selectedExercises,
            Collection<RehabilitationExercise> protocolExercises) {
        Objects.requireNonNull(selectedExercises, "selectedExercises");
        Objects.requireNonNull(protocolExercises, "protocolExercises");
        if (selectedExercises.size() < 2) {
            throw new IllegalArgumentException("Select at least two exercises to create a module");
        }

        Set<RehabilitationExercise> selectedIdentities =
                Collections.newSetFromMap(new IdentityHashMap<>());
        for (RehabilitationExercise exercise : selectedExercises) {
            RehabilitationExercise selected = Objects.requireNonNull(exercise, "selected exercise");
            if (!selectedIdentities.add(selected)) {
                throw new IllegalArgumentException("An exercise cannot be selected more than once");
            }
            if (protocolExercises.stream().noneMatch(existing -> existing == selected)) {
                throw new IllegalArgumentException("A selected exercise is no longer in the protocol");
            }
        }

        TherapyModule module = new TherapyModule(name);
        selectedExercises.forEach(module::addComponent);
        return module;
    }

    @Override
    public String getName() {
        return name;
    }

    /** Creates an independent copy of this module tree, reusing the same exercise leaves. */
    public TherapyModule duplicate(String duplicateName) {
        if (getExercises().size() < 2) {
            throw new IllegalStateException("Only modules with at least two exercises can be duplicated");
        }
        return duplicateTree(duplicateName);
    }

    private TherapyModule duplicateTree(String duplicateName) {
        TherapyModule duplicate = new TherapyModule(duplicateName);
        for (ProtocolComponent component : components) {
            if (component instanceof TherapyModule module) {
                duplicate.addComponent(module.duplicateTree(module.getName()));
            } else {
                duplicate.addComponent(component);
            }
        }
        return duplicate;
    }

    /** Copies this module tree while keeping the same exercise leaf objects. */
    public TherapyModule copyStructure() {
        TherapyModule copy = new TherapyModule(name);
        for (ProtocolComponent component : components) {
            copy.addComponent(component instanceof TherapyModule module
                    ? module.copyStructure()
                    : component);
        }
        return copy;
    }

    /** Adds a child component while preventing duplicate members and cyclic trees. */
    public void addComponent(ProtocolComponent component) {
        insertComponentAt(components.size(), component);
    }

    void insertComponentAt(int index, ProtocolComponent component) {
        ProtocolComponent child = Objects.requireNonNull(component, "component");
        if (components.stream().anyMatch(existing -> existing == child)) {
            throw new IllegalArgumentException("The component is already in this module");
        }
        if (containsIdentity(child, this, Collections.newSetFromMap(new IdentityHashMap<>()))) {
            throw new IllegalArgumentException("A module cannot contain itself or one of its ancestors");
        }
        components.add(index, child);
    }

    /** Removes and returns the child at the requested zero-based position. */
    public ProtocolComponent removeComponentAt(int index) {
        if (index < 0 || index >= components.size()) {
            throw new IndexOutOfBoundsException("No component at position " + index);
        }
        return components.remove(index);
    }

    /** Removes the given direct child by identity, leaving the module unchanged if absent. */
    public boolean removeComponent(ProtocolComponent component) {
        Objects.requireNonNull(component, "component");
        for (int index = 0; index < components.size(); index++) {
            if (components.get(index) == component) {
                components.remove(index);
                return true;
            }
        }
        return false;
    }

    /** Validates and appends catalog exercises without partially changing the module. */
    public void addExercises(Collection<RehabilitationExercise> exercises,
                              Collection<RehabilitationExercise> availableCatalogExercises) {
        Objects.requireNonNull(exercises, "exercises");
        Objects.requireNonNull(availableCatalogExercises, "availableCatalogExercises");
        if (exercises.isEmpty()) {
            throw new IllegalArgumentException("Select at least one exercise to add");
        }
        Set<RehabilitationExercise> available =
                Collections.newSetFromMap(new IdentityHashMap<>());
        available.addAll(availableCatalogExercises);
        List<RehabilitationExercise> validated = new ArrayList<>();
        Set<RehabilitationExercise> selected = Collections.newSetFromMap(new IdentityHashMap<>());
        for (RehabilitationExercise exercise : exercises) {
            RehabilitationExercise candidate = Objects.requireNonNull(exercise, "exercise");
            if (!available.contains(candidate)) {
                throw new IllegalArgumentException("A selected exercise is no longer available in the catalog");
            }
            if (!selected.add(candidate)) {
                throw new IllegalArgumentException("An exercise cannot be selected more than once");
            }
            validated.add(candidate);
        }
        validated.forEach(this::addComponent);
    }

    /** Removes one flattened leaf exercise and updates its prescription record. */
    public RehabilitationExercise removeExerciseAt(int index) {
        if (index < 0 || index >= getExercises().size()) {
            throw new IndexOutOfBoundsException("No exercise at position " + index);
        }
        int offset = 0;
        for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
            ProtocolComponent component = components.get(componentIndex);
            List<RehabilitationExercise> childExercises = component.getExercises();
            if (index < offset + childExercises.size()) {
                RehabilitationExercise removed;
                if (component instanceof RehabilitationExercise exercise) {
                    components.remove(componentIndex);
                    removed = exercise;
                } else {
                    removed = ((TherapyModule) component).removeExerciseAt(index - offset);
                }
                removed.removePrescriptionRecord();
                return removed;
            }
            offset += childExercises.size();
        }
        throw new IndexOutOfBoundsException("No exercise at position " + index);
    }

    /** Read-only observable view of direct child components. */
    public ObservableList<ProtocolComponent> getComponents() {
        return componentView;
    }

    /** Returns all leaf exercises recursively, preserving module and child order. */
    @Override
    public List<RehabilitationExercise> getExercises() {
        List<RehabilitationExercise> flattened = new ArrayList<>();
        for (ProtocolComponent component : components) {
            flattened.addAll(component.getExercises());
        }
        return List.copyOf(flattened);
    }

    private static boolean containsIdentity(
            ProtocolComponent root,
            ProtocolComponent target,
            Set<ProtocolComponent> visited) {
        if (root == target) {
            return true;
        }
        if (!(root instanceof TherapyModule module) || !visited.add(root)) {
            return false;
        }
        return module.components.stream().anyMatch(child -> containsIdentity(child, target, visited));
    }

    @Override
    public String toString() {
        return name;
    }
}
