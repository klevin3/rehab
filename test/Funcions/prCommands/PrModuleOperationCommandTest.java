package Funcions.prCommands;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyModule;
import Organization.TherapyProtocol;
import Protocol.ProtocolComponent;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrModuleOperationCommandTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 5);

    @Test
    void groupingAndUngroupingCanBeUndoneAndRedoneWithNestedStructure() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise third = exercise("Third");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);
        prCommandExecutor history = new prCommandExecutor();

        history.execute(new prModuleOperationCommand(protocol,
                () -> protocol.groupExercises("Module", List.of(first, second))));
        assertEquals(2, protocol.getComponents().size());
        assertTrue(history.undo());
        assertEquals(List.of(first, second, third), protocol.getComponents());
        assertTrue(history.redo());
        TherapyModule module = (TherapyModule) protocol.getComponents().get(0);

        TherapyModule nested = new TherapyModule("Nested");
        nested.addComponent(exercise("Nested first"));
        nested.addComponent(exercise("Nested second"));
        module.addComponent(nested);
        // Make the manually attached leaves represent occurrences in this saved protocol.
        nested.getExercises().forEach(RehabilitationExercise::recordPrescription);
        List<RehabilitationExercise> flattened = List.of(first, second, nested.getExercises().get(0),
                nested.getExercises().get(1), third);
        int firstCount = first.getPrescriptionCount();
        int nestedCount = nested.getExercises().get(0).getPrescriptionCount();

        history.execute(new prModuleOperationCommand(protocol, () -> protocol.ungroupModule(module)));
        assertEquals(flattened, protocol.getExercises());
        assertTrue(history.undo());
        TherapyModule restored = (TherapyModule) protocol.getComponents().get(0);
        assertEquals(List.of("First", "Second"), restored.getComponents().stream()
                .filter(RehabilitationExercise.class::isInstance)
                .map(ProtocolComponent::getName)
                .toList());
        assertEquals(1, restored.getComponents().stream().filter(TherapyModule.class::isInstance).count());
        assertEquals(firstCount, first.getPrescriptionCount());
        assertEquals(nestedCount, nested.getExercises().get(0).getPrescriptionCount());
        assertTrue(history.redo());
        assertEquals(flattened, protocol.getExercises());
    }

    @Test
    void movingModuleCanBeUndoneAndRedoneWithoutChangingExerciseCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        int firstCount = first.getPrescriptionCount();
        prCommandExecutor history = new prCommandExecutor();

        history.execute(new prModuleOperationCommand(protocol, () -> protocol.moveModule(module, 1)));
        assertEquals(after, protocol.getComponents().get(0));
        assertEquals(List.of(first, second), protocol.getComponents().get(1).getExercises());
        assertTrue(history.undo());
        assertTrue(protocol.getComponents().get(0) instanceof TherapyModule);
        assertEquals(after, protocol.getComponents().get(1));
        assertTrue(history.redo());
        assertEquals(after, protocol.getComponents().get(0));
        assertEquals(List.of(first, second), protocol.getComponents().get(1).getExercises());
        assertEquals(firstCount, first.getPrescriptionCount());
    }

    @Test
    void duplicateDeleteAndModuleAppendRestorePrescriptionCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise added = exercise("Added");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        prCommandExecutor history = new prCommandExecutor();

        history.execute(new prModuleOperationCommand(protocol, () -> protocol.duplicateModule(module)));
        assertEquals(2, first.getPrescriptionCount());
        assertTrue(history.undo());
        assertEquals(1, first.getPrescriptionCount());
        assertTrue(history.redo());
        assertEquals(2, first.getPrescriptionCount());

        TherapyModule copy = (TherapyModule) protocol.getComponents().get(1);
        history.execute(new prModuleOperationCommand(protocol, () -> protocol.deleteModule(copy)));
        assertEquals(1, first.getPrescriptionCount());
        assertTrue(history.undo());
        assertEquals(2, first.getPrescriptionCount());
        assertTrue(history.redo());
        assertEquals(1, first.getPrescriptionCount());

        TherapyModule currentModule = (TherapyModule) protocol.getComponents().get(0);
        history.execute(new prModuleOperationCommand(protocol,
                () -> protocol.addExercisesToModule(currentModule, List.of(added), List.of(added))));
        assertEquals(1, added.getPrescriptionCount());
        assertTrue(history.undo());
        assertEquals(0, added.getPrescriptionCount());
        assertTrue(history.redo());
        assertEquals(1, added.getPrescriptionCount());
    }

    @Test
    void rejectedOrNoOpChangesDoNotEnterHistoryOrClearRedo() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        prCommandExecutor history = new prCommandExecutor();
        history.execute(new prModuleOperationCommand(protocol, () -> protocol.moveModule(module, 1)));
        assertTrue(history.undo());

        TherapyModule currentModule = (TherapyModule) protocol.getComponents().get(0);
        history.execute(new prModuleOperationCommand(protocol, () -> protocol.moveModule(currentModule, 0)));
        assertTrue(history.isRedoStackNotEmptyProperty().get());
        assertTrue(history.redo());
        assertEquals(List.of(after, first, second), protocol.getExercises());

        assertThrows(IllegalArgumentException.class, () -> history.execute(new prModuleOperationCommand(
                protocol, () -> protocol.moveModule(new TherapyModule("Missing"), 0))));
        assertTrue(history.isUndoStackNotEmptyProperty().get());
    }

    @Test
    void staleHistoryDoesNotModifyProtocolOrPrescriptionCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        protocol.addExercise(first);
        protocol.addExercise(second);
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        prCommandExecutor history = new prCommandExecutor();
        history.execute(new prModuleOperationCommand(protocol, () -> protocol.moveModule(module, 1)));
        RehabilitationExercise external = exercise("External");
        protocol.addExercise(external);
        List<ProtocolComponent> changedComponents = List.copyOf(protocol.getComponents());
        int count = first.getPrescriptionCount();

        assertThrows(IllegalArgumentException.class, history::undo);

        assertEquals(changedComponents, protocol.getComponents());
        assertEquals(count, first.getPrescriptionCount());
        assertTrue(history.isUndoStackNotEmptyProperty().get());
    }

    @Test
    void multipleModuleOperationsUndoAndRedoInTheCorrectOrder() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(after);
        prCommandExecutor history = new prCommandExecutor();
        TherapyModule[] created = new TherapyModule[1];

        history.execute(new prModuleOperationCommand(protocol,
                () -> created[0] = protocol.groupExercises("Module", List.of(first, second))));
        TherapyModule groupedModule = created[0];
        history.execute(new prModuleOperationCommand(protocol, () -> protocol.moveModule(groupedModule, 1)));
        history.execute(new prModuleOperationCommand(protocol, () -> protocol.duplicateModule(groupedModule)));
        assertEquals(2, first.getPrescriptionCount());
        assertEquals(List.of(after), protocol.getExercises().subList(0, 1));
        assertEquals(3, protocol.getComponents().size());

        assertTrue(history.undo());
        assertEquals(1, first.getPrescriptionCount());
        assertEquals(2, protocol.getComponents().size());
        assertTrue(history.undo());
        assertEquals(first, protocol.getComponents().get(0).getExercises().get(0));
        assertEquals(after, protocol.getComponents().get(1));
        assertTrue(history.undo());
        assertEquals(List.of(first, second, after), protocol.getComponents());
        assertEquals(1, first.getPrescriptionCount());

        assertTrue(history.redo());
        assertTrue(protocol.getComponents().get(0) instanceof TherapyModule);
        assertTrue(history.redo());
        assertEquals(after, protocol.getComponents().get(0));
        assertTrue(history.redo());
        assertEquals(3, protocol.getComponents().size());
        assertEquals(2, first.getPrescriptionCount());
        assertEquals(List.of(after, first, second, first, second), protocol.getExercises());
    }

    @Test
    void newModuleChangeAfterUndoClearsTheRedoStack() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise third = exercise("Third");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);
        prCommandExecutor history = new prCommandExecutor();
        history.execute(new prModuleOperationCommand(protocol,
                () -> protocol.groupExercises("First group", List.of(first, second))));
        assertTrue(history.undo());
        assertTrue(history.isRedoStackNotEmptyProperty().get());

        history.execute(new prModuleOperationCommand(protocol,
                () -> protocol.groupExercises("Second group", List.of(second, third))));

        assertFalse(history.isRedoStackNotEmptyProperty().get());
        assertEquals("Second group", protocol.getComponents().get(1).getName());
        assertFalse(history.redo());
    }

    private static RehabilitationExercise exercise(String name) {
        return new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB, GOAL);
    }
}
