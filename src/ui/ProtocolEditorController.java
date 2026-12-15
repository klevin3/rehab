package ui;

import Exercise.RehabilitationExercise;
import Exercise.AnatomicalDistrict;
import Exercise.ExerciseContraindication;
import Funcions.prCommands.prAddCommand;
import Funcions.prCommands.prCommandExecutor;
import Funcions.prCommands.prMoveCommand;
import Funcions.prCommands.prMoveExerciseWithinModuleCommand;
import Funcions.prCommands.prRemoveCommand;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.SmartProtocolGenerator;
import Organization.TherapyProtocol;
import Organization.TherapyModule;
import Protocol.ProtocolComponent;
import medsim.ClinicalProfileType;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public class ProtocolEditorController {
    private final Protocols protocols;
    private TherapyProtocol selectedProtocolForDeletion;
    private final ExerciseCatalog catalog;
    private final Supplier<TherapyProtocol> currentProtocol;
    private final SmartProtocolGenerator smartProtocolGenerator = new SmartProtocolGenerator();

    public ProtocolEditorController() {
        this(new Protocols());
    }

    public ProtocolEditorController(Protocols protocols) {
        this(protocols, new ExerciseCatalog());
    }

    // the catalog is the only source of exercises that can be added to a protocol
    public ProtocolEditorController(Protocols protocols, ExerciseCatalog catalog) {
        this(protocols, catalog, () -> null);
    }

    ProtocolEditorController(Protocols protocols, ExerciseCatalog catalog, Supplier<TherapyProtocol> currentProtocol) {
        this.protocols = Objects.requireNonNull(protocols, "protocols");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.currentProtocol = Objects.requireNonNull(currentProtocol, "currentProtocol");
    }

    public List<TherapyProtocol> getProtocols() {
        return protocols.getProtocols();
    }

    /** Generates and registers a protocol from catalog exercises for the selected profile. */
    public CreationResult tryGenerateSmartProtocol(
            String name,
            ClinicalProfileType targetProfile,
            AnatomicalDistrict district,
            Integer maximumDifficulty
    ) {
        return tryGenerateSmartProtocol(name, targetProfile, district, maximumDifficulty, java.util.Set.of());
    }

    public CreationResult tryGenerateSmartProtocol(
            String name,
            ClinicalProfileType targetProfile,
            AnatomicalDistrict district,
            Integer maximumDifficulty,
            java.util.Set<ExerciseContraindication> selectedContraindications
    ) {
        try {
            List<RehabilitationExercise> candidates = smartProtocolGenerator.getEligibleExercises(catalog);
            if (district != null) {
                candidates = smartProtocolGenerator.filterByAnatomicalDistrict(candidates, district);
            }
            candidates = smartProtocolGenerator.excludeContraindicatedExercises(
                    candidates, selectedContraindications);
            if (maximumDifficulty != null) {
                candidates = smartProtocolGenerator.filterByMaximumDifficulty(candidates, maximumDifficulty);
            }
            return new CreationResult(
                    smartProtocolGenerator.generateProtocol(protocols, name, targetProfile, candidates), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    public void selectProtocolForDeletion(TherapyProtocol protocol) {
        if (protocol != null && !protocols.getProtocols().contains(protocol)) {
            throw new IllegalArgumentException("The selected protocol is not available");
        }
        selectedProtocolForDeletion = protocol;
    }

    public TherapyProtocol getSelectedProtocolForDeletion() {
        return selectedProtocolForDeletion;
    }

    public boolean deleteSelectedProtocol() {
        if (selectedProtocolForDeletion == null || getDeleteBlockedReason(selectedProtocolForDeletion) != null) {
            return false;
        }
        boolean removed = protocols.removeProtocol(selectedProtocolForDeletion);
        if (removed) {
            selectedProtocolForDeletion = null;
        }
        return removed;
    }

    String getDeleteBlockedReason(TherapyProtocol protocol) {
        if (isCurrentSessionProtocol(protocol)) {
            return "Cannot delete the current session's protocol. Choose New Session to release it.";
        }
        return null;
    }

    boolean isCurrentSessionProtocol(TherapyProtocol protocol) {
        return protocol != null && protocol == currentProtocol.get();
    }

    public record CreationResult(TherapyProtocol protocol, String errorMessage) {
        public boolean isSuccess() {
            return protocol != null;
        }
    }

    public CreationResult tryCreateProtocol(String name) {
        try {
            return new CreationResult(protocols.createProtocol(name), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    public CreationResult tryCreateProtocol(String name, ClinicalProfileType targetProfile) {
        if (targetProfile == null) {
            return failure("Select a target patient profile");
        }

        try {
            return new CreationResult(protocols.createProtocol(name, targetProfile), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    /** Saves the name and any selected profile, or returns a validation error. */
    String tryUpdateProtocol(TherapyProtocol protocol, String name, ClinicalProfileType targetProfile) {
        try {
            protocols.renameProtocol(protocol, name);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return exception.getMessage();
        }
        if (targetProfile != null) {
            protocol.setTargetProfile(targetProfile);
        }
        return null;
    }

    /** Outcome of adding an exercise to a protocol, with an error message when it fails. */
    public record AddExerciseResult(RehabilitationExercise exercise, String errorMessage) {
        public boolean isSuccess() {
            return exercise != null;
        }
    }

    // E1-11: add a catalog exercise at the end of a protocol; the same exercise may be added more than once
    public AddExerciseResult tryAddExerciseToProtocol(TherapyProtocol protocol, RehabilitationExercise exercise) {
        return tryAddExerciseToProtocol(protocol, exercise, null);
    }

    AddExerciseResult tryAddExerciseToProtocol(TherapyProtocol protocol, RehabilitationExercise exercise,
                                              prCommandExecutor executor) {
        if (protocol == null) {
            return addFailure("Select a protocol");
        }
        if (exercise == null) {
            return addFailure("Select an exercise");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return addFailure("The protocol does not exist");
        }
        if (catalog.getExercises().stream().noneMatch(existing -> existing == exercise)) {
            return addFailure("The exercise is not in the catalog");
        }

        if (executor == null) {
            protocol.addExercise(exercise);
        } else {
            executor.execute(new prAddCommand(protocol, exercise));
        }
        return new AddExerciseResult(exercise, null);
    }

    private AddExerciseResult addFailure(String message) {
        return new AddExerciseResult(null, message);
    }

    /** Outcome of removing an exercise from a protocol, with an error message when it fails. */
    public record RemoveExerciseResult(RehabilitationExercise exercise, String errorMessage) {
        public boolean isSuccess() {
            return exercise != null;
        }
    }

    // E1-12: remove the exercise at the given position of a protocol; the catalog is not changed
    public RemoveExerciseResult tryRemoveExerciseFromProtocol(TherapyProtocol protocol, int exerciseIndex) {
        return tryRemoveExerciseFromProtocol(protocol, exerciseIndex, null);
    }

    RemoveExerciseResult tryRemoveExerciseFromProtocol(TherapyProtocol protocol, int exerciseIndex,
                                                       prCommandExecutor executor) {
        if (protocol == null) {
            return removeFailure("Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return removeFailure("The protocol does not exist");
        }
        if (exerciseIndex < 0 || exerciseIndex >= protocol.getExercises().size()) {
            return removeFailure("Select an exercise to remove");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return removeFailure("Cannot remove exercises from the current session's protocol. "
                    + "Choose New Session to release it.");
        }

        if (executor == null) {
            return new RemoveExerciseResult(protocol.removeExerciseAt(exerciseIndex), null);
        }
        var exercise = protocol.getExercises().get(exerciseIndex);
        executor.execute(new prRemoveCommand(protocol, exerciseIndex));
        return new RemoveExerciseResult(exercise, null);
    }

    private RemoveExerciseResult removeFailure(String message) {
        return new RemoveExerciseResult(null, message);
    }

    String tryMoveExerciseInProtocol(TherapyProtocol protocol, int fromIndex, int toIndex,
                                     List<ProtocolComponent> displayedOrder, prCommandExecutor executor) {
        if (!protocols.getProtocols().contains(protocol)) {
            return "The protocol does not exist.";
        }
        if (isCurrentSessionProtocol(protocol)) {
            return "Choose New Session before reordering this protocol in the editor.";
        }
        if (!protocol.getComponents().equals(displayedOrder)) {
            return "The protocol order changed. Reopen the editor and try again.";
        }
        try {
            executor.execute(new prMoveCommand(protocol, fromIndex, toIndex));
            return null;
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    String tryMoveExerciseWithinModule(
            TherapyProtocol protocol, TherapyModule module, int fromIndex, int direction,
            prCommandExecutor executor) {
        if (!protocols.getProtocols().contains(protocol)) {
            return "The protocol does not exist.";
        }
        if (isCurrentSessionProtocol(protocol)) {
            return "Choose New Session before reordering exercises in this module.";
        }
        if (protocol.indexOfModule(module) < 0) {
            return "The selected module is no longer in this protocol.";
        }
        try {
            executor.execute(new prMoveExerciseWithinModuleCommand(protocol, module, fromIndex, direction));
            return null;
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            return exception.getMessage();
        }
    }

    /** Outcome of an undo or redo attempt for one registered protocol. */
    public record HistoryResult(boolean changed, String errorMessage) {
        public boolean isSuccess() {
            return changed;
        }
    }

    /** Undoes the most recent protocol edit when the protocol is available and editable. */
    public HistoryResult tryUndoProtocolChange(TherapyProtocol protocol, prCommandExecutor executor) {
        return applyProtocolHistory(protocol, executor, true);
    }

    /** Redoes the next protocol edit when the protocol is available and editable. */
    public HistoryResult tryRedoProtocolChange(TherapyProtocol protocol, prCommandExecutor executor) {
        return applyProtocolHistory(protocol, executor, false);
    }

    private HistoryResult applyProtocolHistory(
            TherapyProtocol protocol,
            prCommandExecutor executor,
            boolean undo) {
        if (protocol == null) {
            return new HistoryResult(false, "Select a protocol.");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new HistoryResult(false, "The protocol does not exist.");
        }
        if (executor == null) {
            return new HistoryResult(false, "Protocol history is unavailable.");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new HistoryResult(false,
                    "Choose New Session before undoing or redoing edits to this protocol.");
        }
        try {
            boolean changed = undo ? executor.undo() : executor.redo();
            return changed
                    ? new HistoryResult(true, null)
                    : new HistoryResult(false, undo ? "There are no changes to undo." : "There are no changes to redo.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            return new HistoryResult(false, exception.getMessage());
        }
    }

    /** Moves an existing top-level module unless its protocol is retained by the current session. */
    public String tryMoveModuleInProtocol(TherapyProtocol protocol, TherapyModule module, int toIndex) {
        if (protocol == null) {
            return "Select a protocol.";
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return "The protocol does not exist.";
        }
        if (module == null) {
            return "Select a module to move.";
        }
        if (isCurrentSessionProtocol(protocol)) {
            return "Choose New Session before reordering this protocol in the editor.";
        }
        try {
            protocol.moveModule(module, toIndex);
            return null;
        } catch (IllegalArgumentException exception) {
            return exception.getMessage();
        }
    }

    /** Outcome of grouping protocol exercises into a named therapy module. */
    public record ModuleCreationResult(TherapyModule module, String errorMessage) {
        public boolean isSuccess() {
            return module != null;
        }
    }

    /** Groups selected top-level exercises in their protocol order without changing their counts. */
    public ModuleCreationResult tryGroupExercisesInModule(
            TherapyProtocol protocol,
            String moduleName,
            List<RehabilitationExercise> selectedExercises) {
        return tryGroupExercisesInModule(protocol, () -> protocol.groupExercises(moduleName, selectedExercises));
    }

    ModuleCreationResult tryGroupExercisesInModule(
            TherapyProtocol protocol,
            String moduleName,
            List<Integer> selectedPositions,
            List<ProtocolComponent> displayedOrder) {
        return tryGroupExercisesInModule(protocol, () -> {
            if (!protocol.getComponents().equals(displayedOrder)) {
                throw new IllegalArgumentException("The protocol order changed. Reopen the editor and try again.");
            }
            return protocol.groupExercisesAtPositions(moduleName, selectedPositions);
        });
    }

    private ModuleCreationResult tryGroupExercisesInModule(TherapyProtocol protocol, Supplier<TherapyModule> group) {
        if (protocol == null) {
            return new ModuleCreationResult(null, "Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new ModuleCreationResult(null, "The protocol does not exist");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new ModuleCreationResult(null,
                    "Cannot group exercises in the current session's protocol. Choose New Session to release it.");
        }
        try {
            return new ModuleCreationResult(group.get(), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return new ModuleCreationResult(null, exception.getMessage());
        }
    }

    /** Duplicates a module only when its protocol can still be edited. */
    public ModuleCreationResult tryDuplicateModule(TherapyProtocol protocol, TherapyModule module) {
        if (protocol == null) {
            return new ModuleCreationResult(null, "Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new ModuleCreationResult(null, "The protocol does not exist");
        }
        if (module == null) {
            return new ModuleCreationResult(null, "Select a module to duplicate");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new ModuleCreationResult(null,
                    "Cannot duplicate a module in the current session's protocol. Choose New Session to release it.");
        }
        try {
            return new ModuleCreationResult(protocol.duplicateModule(module), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return new ModuleCreationResult(null, exception.getMessage());
        }
    }

    /** Deletes a module from an existing, editable protocol. */
    public ModuleCreationResult tryDeleteModule(TherapyProtocol protocol, TherapyModule module) {
        if (protocol == null) {
            return new ModuleCreationResult(null, "Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new ModuleCreationResult(null, "The protocol does not exist");
        }
        if (module == null) {
            return new ModuleCreationResult(null, "Select a module to delete");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new ModuleCreationResult(null,
                    "Cannot delete a module in the current session's protocol. Choose New Session to release it.");
        }
        try {
            protocol.deleteModule(module);
            return new ModuleCreationResult(module, null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return new ModuleCreationResult(null, exception.getMessage());
        }
    }

    /** Ungroups a module only when its protocol is available and can still be edited. */
    public ModuleCreationResult tryUngroupModule(TherapyProtocol protocol, TherapyModule module) {
        if (protocol == null) {
            return new ModuleCreationResult(null, "Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new ModuleCreationResult(null, "The protocol does not exist");
        }
        if (module == null) {
            return new ModuleCreationResult(null, "Select a module to ungroup");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new ModuleCreationResult(null,
                    "Cannot ungroup a module in the current session's protocol. Choose New Session to release it.");
        }
        try {
            protocol.ungroupModule(module);
            return new ModuleCreationResult(module, null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return new ModuleCreationResult(null, exception.getMessage());
        }
    }

    /** Ejects selected direct exercise occurrences from a module without deleting them. */
    public ModuleCreationResult tryRemoveExercisesFromModule(
            TherapyProtocol protocol,
            TherapyModule module,
            List<Integer> selectedPositions) {
        if (protocol == null) {
            return new ModuleCreationResult(null, "Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new ModuleCreationResult(null, "The protocol does not exist");
        }
        if (module == null || protocol.getComponents().stream().noneMatch(component -> component == module)) {
            return new ModuleCreationResult(null, "Select a module that belongs to this protocol");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new ModuleCreationResult(null,
                    "Cannot remove exercises from a module in the current session's protocol. "
                            + "Choose New Session to release it.");
        }
        try {
            protocol.removeExercisesFromModule(module, selectedPositions);
            return new ModuleCreationResult(module, null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return new ModuleCreationResult(null, exception.getMessage());
        }
    }

    /** Adds selected current catalog exercises to a module, rejecting stale or invalid selections. */
    public ModuleCreationResult tryAddExercisesToModule(
            TherapyProtocol protocol,
            TherapyModule module,
            List<RehabilitationExercise> exercises) {
        return tryAddExercisesToModule(protocol, module,
                () -> protocol.addExercisesToModule(module, exercises, catalog.getExercises()));
    }

    ModuleCreationResult tryMoveExercisesToModule(
            TherapyProtocol protocol,
            TherapyModule module,
            List<Integer> selectedPositions,
            List<ProtocolComponent> displayedOrder) {
        return tryAddExercisesToModule(protocol, module, () -> {
            if (!protocol.getComponents().equals(displayedOrder)) {
                throw new IllegalArgumentException("The protocol order changed. Reopen the editor and try again.");
            }
            protocol.moveExercisesToModule(module, selectedPositions);
        });
    }

    private ModuleCreationResult tryAddExercisesToModule(TherapyProtocol protocol, TherapyModule module, Runnable add) {
        if (protocol == null) {
            return new ModuleCreationResult(null, "Select a protocol");
        }
        if (protocols.getProtocols().stream().noneMatch(existing -> existing == protocol)) {
            return new ModuleCreationResult(null, "The protocol does not exist");
        }
        if (module == null || protocol.getComponents().stream().noneMatch(component -> component == module)) {
            return new ModuleCreationResult(null, "Select a module that belongs to this protocol");
        }
        if (isCurrentSessionProtocol(protocol)) {
            return new ModuleCreationResult(null,
                    "Cannot edit a module in the current session's protocol. Choose New Session to release it.");
        }
        try {
            add.run();
            return new ModuleCreationResult(module, null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return new ModuleCreationResult(null, exception.getMessage());
        }
    }

    private CreationResult failure(String message) {
        return new CreationResult(null, message);
    }
}
