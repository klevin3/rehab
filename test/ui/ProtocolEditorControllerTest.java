package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ClinicalTag;
import Exercise.RehabilitationExercise;
import Funcions.prCommands.prCommandExecutor;
import Funcions.prCommands.moEditCommand;
import Funcions.prCommands.prCommandExecutor;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;
import Organization.TherapyModule;
import Protocol.ProtocolComponent;
import java.util.List;
import java.util.Set;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;
import ui.session.SessionStateHarness;

class ProtocolEditorControllerTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    @Test
    void successfulCreationReturnsProtocolAndStoresIt() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result = controller.tryCreateProtocol("Warm-up");

        assertTrue(result.isSuccess());
        assertEquals("Warm-up", result.protocol().name());
        assertEquals(1, protocols.getProtocols().size());
        assertEquals(null, result.errorMessage());
    }

    @Test
    void invalidCreationReturnsAnErrorWithoutStoringProtocol() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result = controller.tryCreateProtocol("   ");

        assertFalse(result.isSuccess());
        assertTrue(result.errorMessage() != null && !result.errorMessage().isBlank());
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void selectedProfileIsPassedThroughAndStored() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result =
                controller.tryCreateProtocol("Pulmonary rehab", ClinicalProfileType.PULMONARY_COPD);

        assertTrue(result.isSuccess());
        assertEquals(ClinicalProfileType.PULMONARY_COPD, result.protocol().getTargetProfile());
        assertEquals(ClinicalProfileType.PULMONARY_COPD, protocols.getProtocols().get(0).getTargetProfile());
    }

    @Test
    void smartProtocolContainsOnlyExercisesFromTheSelectedDistrictInCatalogOrder() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        RehabilitationExercise firstLowerLimb = catalog.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        catalog.createExercise("Shoulder roll", AnatomicalDistrict.UPPER_LIMB, GOAL);
        RehabilitationExercise secondLowerLimb = catalog.createExercise(
                "Bridge", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var result = controller.tryGenerateSmartProtocol(
                "Lower limb plan", ClinicalProfileType.CARDIAC_REHAB, AnatomicalDistrict.LOWER_LIMB, null, Set.of(), Set.of(), 5);

        assertTrue(result.isSuccess());
        List<RehabilitationExercise> protocolExercises = List.copyOf(result.protocol().getExercises());
        List<RehabilitationExercise> matchingExercises = List.of(firstLowerLimb, secondLowerLimb);
        assertEquals(matchingExercises, protocolExercises);
        assertTrue(protocolExercises.stream()
                .allMatch(exercise -> exercise.getAnatomicalDistrict() == AnatomicalDistrict.LOWER_LIMB));
    }

    @Test
    void smartProtocolWithNoExercisesInSelectedDistrictReturnsErrorWithoutCreatingProtocol() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol(
                "Cardio plan", ClinicalProfileType.ATHLETIC, AnatomicalDistrict.CARDIO, null, Set.of(), Set.of(), 1);

        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void smartProtocolDoesNotIncludeExercisesAboveMaximumDifficulty() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise easy = catalog.createExercise("Easy", AnatomicalDistrict.CORE, GOAL, 2, 120);
        RehabilitationExercise atLimit = catalog.createExercise("At limit", AnatomicalDistrict.CORE, GOAL, 5, 120);
        catalog.createExercise("Too hard", AnatomicalDistrict.CORE, GOAL, 8, 120);
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol(
                "Capped plan", ClinicalProfileType.ATHLETIC, null, 5, Set.of(), Set.of(), 2);

        assertTrue(result.isSuccess());
        List<RehabilitationExercise> protocolExercises = List.copyOf(result.protocol().getExercises());
        List<RehabilitationExercise> eligible = List.of(easy, atLimit);
        assertEquals(eligible, protocolExercises);
        assertTrue(protocolExercises.stream().allMatch(exercise -> exercise.getTargetIntensity() <= 5));
    }

    @Test
    void maximumDifficultyWithNoEligibleExercisesDoesNotCreateProtocol() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        catalog.createExercise("Too hard", AnatomicalDistrict.CORE, GOAL, 8, 120);
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol(
                "No match", ClinicalProfileType.ATHLETIC, null, 5, Set.of(), Set.of(), 1);

        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void missingMaximumDifficultyDoesNotExcludeByIntensity() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise highIntensity = catalog.createExercise(
                "High intensity", AnatomicalDistrict.CORE, GOAL, 9, 120);
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol(
                "Uncapped plan", ClinicalProfileType.ATHLETIC, null, null, Set.of(), Set.of(), 1);

        assertTrue(result.isSuccess());
        assertSame(highIntensity, result.protocol().getExercises().get(0));
    }

    @Test
    void smartProtocolExcludesExercisesWithExcludedTagsAndKeepsUnmarkedExercises() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise incompatible = catalog.createExercise("Jump", AnatomicalDistrict.LOWER_LIMB, GOAL);
        incompatible.setClinicalTags(Set.of(ClinicalTag.HIGH_FALL_RISK));
        RehabilitationExercise unmarked = catalog.createExercise("Arm raise", AnatomicalDistrict.UPPER_LIMB, GOAL);
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol("Safe plan", ClinicalProfileType.ATHLETIC,
                null, null, Set.of(), Set.of(ClinicalTag.HIGH_FALL_RISK), 3);

        assertTrue(result.isSuccess());
        assertEquals(List.of(unmarked), result.protocol().getExercises());
        assertFalse(result.protocol().getExercises().contains(incompatible));
    }

    @Test
    void smartProtocolWithOnlyExcludedExercisesReturnsErrorWithoutCreatingProtocol() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise incompatible = catalog.createExercise("Jump", AnatomicalDistrict.LOWER_LIMB, GOAL);
        incompatible.setClinicalTags(Set.of(ClinicalTag.HIGH_FALL_RISK));
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        var result = controller.tryGenerateSmartProtocol("No safe exercises", ClinicalProfileType.ATHLETIC,
                null, null, Set.of(), Set.of(ClinicalTag.HIGH_FALL_RISK), 3);

        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void nonPositiveExerciseCountsDoNotCreateProtocols() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);

        for (int count : List.of(0, -1)) {
            var result = controller.tryGenerateSmartProtocol(
                    "Invalid count", ClinicalProfileType.ATHLETIC, null, null, Set.of(), Set.of(), count);
            assertFalse(result.isSuccess());
            assertTrue(protocols.getProtocols().isEmpty());
        }
    }

    @Test
    void canSaveAProfileChangeWithoutRenamingTheProtocol() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);

        assertNull(controller.tryUpdateProtocol(protocol, protocol.name(), ClinicalProfileType.CARDIAC_REHAB));
        assertEquals("Warm-up", protocol.name());
        assertSame(ClinicalProfileType.CARDIAC_REHAB, protocol.getTargetProfile());
    }

    @Test
    void duplicateNameLeavesTheTargetProfileUnchanged() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        protocols.createProtocol("Recovery");

        assertNotNull(controller.tryUpdateProtocol(protocol, "Recovery", ClinicalProfileType.CARDIAC_REHAB));
        assertEquals("Warm-up", protocol.name());
        assertSame(ClinicalProfileType.ATHLETIC, protocol.getTargetProfile());
    }

    @Test
    void catalogExerciseIsAddedToTheProtocol() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var result = controller.tryAddExerciseToProtocol(protocol, squat);

        assertTrue(result.isSuccess());
        assertSame(squat, result.exercise());
        assertEquals(1, protocol.getExercises().size());
        assertSame(squat, protocol.getExercises().get(0));
    }

    @Test
    void exercisesKeepInsertionOrderAndCanBeRepeated() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        RehabilitationExercise plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);

        controller.tryAddExerciseToProtocol(protocol, squat);
        controller.tryAddExerciseToProtocol(protocol, plank);
        controller.tryAddExerciseToProtocol(protocol, squat);

        assertEquals(3, protocol.getExercises().size());
        assertSame(squat, protocol.getExercises().get(0));
        assertSame(plank, protocol.getExercises().get(1));
        assertSame(squat, protocol.getExercises().get(2));
    }

    @Test
    void missingProtocolOrExerciseReturnsAnError() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var noProtocol = controller.tryAddExerciseToProtocol(null, squat);
        var noExercise = controller.tryAddExerciseToProtocol(protocol, null);

        assertFalse(noProtocol.isSuccess());
        assertEquals("Select a protocol", noProtocol.errorMessage());
        assertFalse(noExercise.isSuccess());
        assertEquals("Select an exercise", noExercise.errorMessage());
        assertFalse(protocol.hasExercises());
    }

    @Test
    void exerciseOutsideTheCatalogIsRejected() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, new ExerciseCatalog());
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        RehabilitationExercise outsider = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        var result = controller.tryAddExerciseToProtocol(protocol, outsider);

        assertFalse(result.isSuccess());
        assertEquals("The exercise is not in the catalog", result.errorMessage());
        assertFalse(protocol.hasExercises());
    }

    @Test
    void protocolOutsideTheListIsRejected() {
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(new Protocols(), catalog);
        TherapyProtocol outsider = new TherapyProtocol("Not created through the controller");
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var result = controller.tryAddExerciseToProtocol(outsider, squat);

        assertFalse(result.isSuccess());
        assertEquals("The protocol does not exist", result.errorMessage());
        assertFalse(outsider.hasExercises());
    }

    @Test
    void exerciseIsRemovedFromTheProtocolButStaysInTheCatalog() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        RehabilitationExercise plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        controller.tryAddExerciseToProtocol(protocol, squat);
        controller.tryAddExerciseToProtocol(protocol, plank);

        var result = controller.tryRemoveExerciseFromProtocol(protocol, 0);

        assertTrue(result.isSuccess());
        assertSame(squat, result.exercise());
        assertEquals(1, protocol.getExercises().size());
        assertSame(plank, protocol.getExercises().get(0));
        assertEquals(2, catalog.getExercises().size());
    }

    @Test
    void removingOneOccurrenceKeepsTheOtherOne() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        controller.tryAddExerciseToProtocol(protocol, squat);
        controller.tryAddExerciseToProtocol(protocol, squat);

        controller.tryRemoveExerciseFromProtocol(protocol, 1);

        assertEquals(1, protocol.getExercises().size());
        assertSame(squat, protocol.getExercises().get(0));
    }

    @Test
    void removeWithoutProtocolOrExerciseReturnsAnError() {
        Protocols protocols = new Protocols();
        ExerciseCatalog catalog = new ExerciseCatalog();
        ProtocolEditorController controller = new ProtocolEditorController(protocols, catalog);
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        controller.tryAddExerciseToProtocol(
                protocol, catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL));

        var noProtocol = controller.tryRemoveExerciseFromProtocol(null, 0);
        var noSelection = controller.tryRemoveExerciseFromProtocol(protocol, -1);
        var outOfRange = controller.tryRemoveExerciseFromProtocol(protocol, 5);

        assertFalse(noProtocol.isSuccess());
        assertEquals("Select a protocol", noProtocol.errorMessage());
        assertFalse(noSelection.isSuccess());
        assertEquals("Select an exercise to remove", noSelection.errorMessage());
        assertFalse(outOfRange.isSuccess());
        assertEquals("Select an exercise to remove", outOfRange.errorMessage());
        assertEquals(1, protocol.getExercises().size());
    }

    @Test
    void removeFromAProtocolOutsideTheListIsRejected() {
        ProtocolEditorController controller = new ProtocolEditorController(new Protocols(), new ExerciseCatalog());
        TherapyProtocol outsider = new TherapyProtocol("Not created through the controller");
        outsider.addExercise(new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL));

        var result = controller.tryRemoveExerciseFromProtocol(outsider, 0);

        assertFalse(result.isSuccess());
        assertEquals("The protocol does not exist", result.errorMessage());
        assertEquals(1, outsider.getExercises().size());
    }

    @Test
    void missingTargetProfileReturnsAnErrorWithoutStoringProtocol() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);

        ProtocolEditorController.CreationResult result = controller.tryCreateProtocol("No profile", null);

        assertFalse(result.isSuccess());
        assertEquals("Select a target patient profile", result.errorMessage());
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void confirmedDeletionRemovesOnlyTheSelectedProtocolAndClearsSelection() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);
        var first = controller.tryCreateProtocol("Warm-up").protocol();
        var second = controller.tryCreateProtocol("Strength").protocol();
        controller.selectProtocolForDeletion(first);

        assertTrue(controller.deleteSelectedProtocol());

        assertEquals(java.util.List.of(second), controller.getProtocols());
        assertEquals(null, controller.getSelectedProtocolForDeletion());
    }

    @Test
    void blocksDeletingTheCurrentProtocolUntilNewSessionClearsIt() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var current = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var other = protocols.createProtocol("Strength");
        current.addExercise(catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL));
        session.startProtocolSession(current);

        editor.selectProtocolForDeletion(other);
        assertTrue(editor.deleteSelectedProtocol());
        editor.selectProtocolForDeletion(current);
        assertFalse(editor.deleteSelectedProtocol());
        assertTrue(session.pause());
        assertFalse(editor.deleteSelectedProtocol());
        assertTrue(session.end());
        assertFalse(editor.deleteSelectedProtocol());
        assertTrue(session.newSession());

        session.startProtocolSession(current);
        assertTrue(session.skip());
        assertFalse(editor.deleteSelectedProtocol());
        assertTrue(session.newSession());
        assertTrue(editor.deleteSelectedProtocol());
    }

    @Test
    void reordersBeforeExecutionAndAfterStartingANewSession() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        protocol.addExercise(squat);
        protocol.addExercise(plank);
        var executor = new prCommandExecutor();

        assertNull(editor.tryMoveExerciseInProtocol(protocol, 1, 0, List.of(squat, plank), executor));
        assertEquals(List.of(plank, squat), protocol.getExercises());
        session.startProtocolSession(protocol);
        assertSame(plank, session.getCurrentExercise());
        assertNotNull(editor.tryMoveExerciseInProtocol(protocol, 1, 0, List.of(plank, squat), executor));
        assertTrue(session.skip());
        assertSame(squat, session.getCurrentExercise());
        assertTrue(session.skip());
        assertNull(session.getCurrentExercise());

        String blocked = editor.tryMoveExerciseInProtocol(protocol, 1, 0, List.of(plank, squat), executor);
        assertNotNull(blocked);
        assertTrue(blocked.contains("New Session"));
        assertEquals(List.of(plank, squat), protocol.getExercises());

        assertTrue(session.newSession());
        assertNull(editor.tryMoveExerciseInProtocol(protocol, 1, 0, List.of(plank, squat), executor));
        assertEquals(List.of(squat, plank), protocol.getExercises());
        session.startProtocolSession(protocol);
        assertSame(squat, session.getCurrentExercise());
    }

    @Test
    void blocksRemovingExercisesFromTheCurrentProtocolUntilNewSessionClearsIt() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var current = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var other = protocols.createProtocol("Strength");
        var squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        current.addExercise(squat);
        current.addExercise(plank);
        other.addExercise(squat);
        session.startProtocolSession(current);

        assertTrue(editor.tryRemoveExerciseFromProtocol(other, 0).isSuccess());
        var blocked = editor.tryRemoveExerciseFromProtocol(current, 0);
        assertFalse(blocked.isSuccess());
        assertTrue(blocked.errorMessage().contains("New Session"));
        assertTrue(session.pause());
        assertFalse(editor.tryRemoveExerciseFromProtocol(current, 1).isSuccess());
        assertTrue(session.end());
        assertFalse(editor.tryRemoveExerciseFromProtocol(current, 0).isSuccess());
        assertEquals(List.of(squat, plank), current.getExercises());

        assertTrue(session.newSession());
        assertTrue(editor.tryRemoveExerciseFromProtocol(current, 0).isSuccess());
        assertEquals(List.of(plank), current.getExercises());
    }

    @Test
    void blocksDeletingActiveOrCompletedModuleUntilNewSession() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var first = catalog.createExercise("First", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = catalog.createExercise("Second", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Warm-up module", List.of(first, second));
        int firstCount = first.getPrescriptionCount();
        session.startProtocolSession(protocol);

        var activeDeletion = editor.tryDeleteModule(protocol, module);
        assertFalse(activeDeletion.isSuccess());
        assertTrue(activeDeletion.errorMessage().contains("New Session"));
        assertEquals(List.of(first, second), module.getExercises());
        assertEquals(firstCount, first.getPrescriptionCount());

        assertTrue(session.skipModule());
        var completedDeletion = editor.tryDeleteModule(protocol, module);
        assertFalse(completedDeletion.isSuccess());
        assertTrue(protocol.getComponents().contains(module));
        assertEquals(firstCount, first.getPrescriptionCount());

        assertTrue(session.newSession());
        assertTrue(editor.tryDeleteModule(protocol, module).isSuccess());
    }

    @Test
    void blocksUngroupingModuleInCurrentSessionProtocolUntilNewSession() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var first = catalog.createExercise("First", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = catalog.createExercise("Second", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var after = catalog.createExercise("After", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Warm-up module", List.of(first, second));
        List<ProtocolComponent> originalComponents = List.copyOf(protocol.getComponents());
        session.startProtocolSession(protocol);

        var blocked = editor.tryUngroupModule(protocol, module);

        assertFalse(blocked.isSuccess());
        assertTrue(blocked.errorMessage().contains("New Session"));
        assertEquals(originalComponents, protocol.getComponents());
        assertEquals(List.of(first, second, after), protocol.getExercises());

        assertTrue(session.end());
        assertTrue(session.newSession());
        assertTrue(editor.tryUngroupModule(protocol, module).isSuccess());
        assertEquals(List.of(first, second, after), protocol.getComponents());
    }

    @Test
    void blocksMovingModuleInCurrentSessionProtocolUntilNewSession() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var first = catalog.createExercise("First", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = catalog.createExercise("Second", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var after = catalog.createExercise("After", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Warm-up module", List.of(first, second));
        List<ProtocolComponent> originalComponents = List.copyOf(protocol.getComponents());
        session.startProtocolSession(protocol);

        String blocked = editor.tryMoveModuleInProtocol(protocol, module, 1);

        assertNotNull(blocked);
        assertTrue(blocked.contains("New Session"));
        assertEquals(originalComponents, protocol.getComponents());
        assertTrue(session.end());
        assertTrue(session.newSession());
        assertNull(editor.tryMoveModuleInProtocol(protocol, module, 1));
        assertEquals(List.of(after, module), protocol.getComponents());
    }

    @Test
    void controllerUndoAndRedoRestoreModuleChangesAndReportEmptyHistory() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var editor = new ProtocolEditorController(protocols, catalog);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var first = catalog.createExercise("First", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = catalog.createExercise("Second", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var history = new prCommandExecutor();
        history.execute(new moEditCommand(protocol,
                () -> protocol.groupExercises("Warm-up module", List.of(first, second))));

        var undo = editor.tryUndoProtocolChange(protocol, history);
        assertTrue(undo.isSuccess());
        assertEquals(List.of(first, second), protocol.getComponents());

        var redo = editor.tryRedoProtocolChange(protocol, history);
        assertTrue(redo.isSuccess());
        assertTrue(protocol.getComponents().get(0) instanceof TherapyModule);
        assertFalse(editor.tryRedoProtocolChange(protocol, history).isSuccess());

        var noHistory = editor.tryUndoProtocolChange(protocol, new prCommandExecutor());
        assertFalse(noHistory.isSuccess());
        assertNotNull(noHistory.errorMessage());
    }

    @Test
    void controllerBlocksUndoAndRedoForProtocolUsedByCurrentSession() {
        var protocols = new Protocols();
        var catalog = new ExerciseCatalog();
        var session = new SessionStateHarness();
        var editor = new ProtocolEditorController(protocols, catalog, session::getCurrentProtocol);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var first = catalog.createExercise("First", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = catalog.createExercise("Second", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var history = new prCommandExecutor();
        history.execute(new moEditCommand(protocol,
                () -> protocol.groupExercises("Warm-up module", List.of(first, second))));
        session.startProtocolSession(protocol);

        var blockedUndo = editor.tryUndoProtocolChange(protocol, history);
        var blockedRedo = editor.tryRedoProtocolChange(protocol, history);
        assertFalse(blockedUndo.isSuccess());
        assertFalse(blockedRedo.isSuccess());
        assertTrue(blockedUndo.errorMessage().contains("New Session"));
        assertEquals(1, protocol.getComponents().size());
        assertTrue(history.isUndoStackNotEmptyProperty().get());
        assertFalse(history.isRedoStackNotEmptyProperty().get());

        assertTrue(session.end());
        assertTrue(session.newSession());
        assertTrue(editor.tryUndoProtocolChange(protocol, history).isSuccess());
        assertEquals(List.of(first, second), protocol.getComponents());
    }

    @Test
    void groupsTheSelectedOccurrenceOfARepeatedExerciseAndSupportsUndoAndRedo() {
        var catalog = new ExerciseCatalog();
        var protocols = new Protocols();
        var editor = new ProtocolEditorController(protocols, catalog);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var repeated = catalog.createExercise("Repeated", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var middle = catalog.createExercise("Middle", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var last = catalog.createExercise("Last", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocol.addExercise(repeated);
        protocol.addExercise(repeated);
        protocol.addExercise(middle);
        protocol.addExercise(last);
        List<ProtocolComponent> displayedOrder = List.copyOf(protocol.getComponents());
        var history = new prCommandExecutor();

        history.execute(new moEditCommand(protocol, () -> {
            var result = editor.tryGroupExercisesInModule(protocol, "Module", List.of(1, 3), displayedOrder);
            assertTrue(result.isSuccess(), result.errorMessage());
        }));

        var module = (TherapyModule) protocol.getComponents().get(1);
        assertEquals(List.of(repeated, module, middle), protocol.getComponents());
        assertEquals(List.of(repeated, last), module.getExercises());
        assertTrue(editor.tryUndoProtocolChange(protocol, history).isSuccess());
        assertEquals(displayedOrder, protocol.getComponents());
        assertTrue(editor.tryRedoProtocolChange(protocol, history).isSuccess());
        assertEquals(List.of(repeated, repeated, last, middle), protocol.getExercises());
        assertEquals(2, repeated.getPrescriptionCount());
    }

    @Test
    void movesOnlySelectedStandaloneRowsIntoModuleAndSupportsUndoAndRedo() {
        var catalog = new ExerciseCatalog();
        var protocols = new Protocols();
        var editor = new ProtocolEditorController(protocols, catalog);
        var protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);
        var repeated = catalog.createExercise("Repeated", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var first = catalog.createExercise("First", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = catalog.createExercise("Second", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var last = catalog.createExercise("Last", AnatomicalDistrict.LOWER_LIMB, GOAL);
        List.of(repeated, repeated, first, second, last).forEach(protocol::addExercise);
        var module = protocol.groupExercises("Module", List.of(first, second));
        List<ProtocolComponent> displayedOrder = List.copyOf(protocol.getComponents());
        var history = new prCommandExecutor();

        assertFalse(editor.tryMoveExercisesToModule(protocol, module, List.of(1, 2), displayedOrder).isSuccess());
        assertEquals(displayedOrder, protocol.getComponents());
        assertEquals(List.of(first, second), module.getExercises());

        history.execute(new moEditCommand(protocol, () -> {
            var result = editor.tryMoveExercisesToModule(protocol, module, List.of(3, 1), displayedOrder);
            assertTrue(result.isSuccess(), result.errorMessage());
        }));
        assertEquals(List.of(repeated, module), protocol.getComponents());
        assertEquals(List.of(first, second, repeated, last), module.getExercises());
        assertTrue(editor.tryUndoProtocolChange(protocol, history).isSuccess());
        assertEquals(List.of(repeated, repeated, first, second, last), protocol.getExercises());
        assertTrue(editor.tryRedoProtocolChange(protocol, history).isSuccess());
        assertEquals(List.of(repeated, first, second, repeated, last), protocol.getExercises());
        assertEquals(2, repeated.getPrescriptionCount());
        assertEquals(1, last.getPrescriptionCount());
    }

    @Test
    void deletionWithoutASelectionDoesNothing() {
        Protocols protocols = new Protocols();
        ProtocolEditorController controller = new ProtocolEditorController(protocols);
        var remaining = controller.tryCreateProtocol("Warm-up").protocol();

        assertFalse(controller.deleteSelectedProtocol());
        assertEquals(java.util.List.of(remaining), controller.getProtocols());
    }
}
