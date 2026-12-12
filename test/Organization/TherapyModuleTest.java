package Organization;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Protocol.ProtocolComponent;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TherapyModuleTest {

    @Test
    void createsNamedModuleWithSelectedExercisesInProtocolOrder() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("Warm up");
        RehabilitationExercise second = exercise("Mobility");
        RehabilitationExercise last = exercise("Cool down");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(last);
        int prescriptionsBeforeGrouping = first.getPrescriptionCount() + second.getPrescriptionCount();

        TherapyModule module = protocol.groupExercises("  Warm-up Routine  ", List.of(second, first));

        assertEquals("Warm-up Routine", module.getName());
        assertEquals(List.of(first, second), module.getExercises());
        assertEquals(List.of(module, last), protocol.getComponents());
        assertEquals(List.of(first, second, last), protocol.getExercises());
        assertEquals(prescriptionsBeforeGrouping, first.getPrescriptionCount() + second.getPrescriptionCount());
    }

    @Test
    void rejectsNonConsecutiveSelectionWithoutChangingProtocol() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise middle = exercise("Middle");
        RehabilitationExercise last = exercise("Last");
        protocol.addExercise(first);
        protocol.addExercise(middle);
        protocol.addExercise(last);

        assertThrows(IllegalArgumentException.class,
                () -> protocol.groupExercises("Module", List.of(first, last)));

        assertEquals(List.of(first, middle, last), protocol.getComponents());
        assertEquals(List.of(first, middle, last), protocol.getExercises());
    }

    @Test
    void rejectsInvalidModuleNameAndInsufficientSelection() {
        RehabilitationExercise exercise = exercise("Exercise");
        assertThrows(NullPointerException.class, () -> new TherapyModule(null));
        assertThrows(IllegalArgumentException.class, () -> new TherapyModule("  "));
        assertThrows(IllegalArgumentException.class, () -> new TherapyModule("!!!"));
        assertThrows(IllegalArgumentException.class,
                () -> TherapyModule.createFromSelection("Module", List.of(exercise), List.of(exercise)));
        assertThrows(NullPointerException.class,
                () -> TherapyModule.createFromSelection("Module", null, List.of(exercise)));
        assertThrows(NullPointerException.class,
                () -> TherapyModule.createFromSelection("Module", List.of(exercise, exercise), null));
    }

    @Test
    void rejectsNullDuplicateAndOutOfProtocolSelections() {
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise outsider = exercise("Outsider");
        List<RehabilitationExercise> protocolExercises = List.of(first, second);

        assertThrows(NullPointerException.class,
                () -> TherapyModule.createFromSelection("Module", Arrays.asList(first, null), protocolExercises));
        assertThrows(IllegalArgumentException.class,
                () -> TherapyModule.createFromSelection("Module", List.of(first, first), protocolExercises));
        assertThrows(IllegalArgumentException.class,
                () -> TherapyModule.createFromSelection("Module", List.of(first, outsider), protocolExercises));
    }

    @Test
    void compositeFlattensNestedComponentsAndProtectsItsMembershipView() {
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        TherapyModule inner = new TherapyModule("Inner");
        inner.addComponent(first);
        TherapyModule outer = new TherapyModule("Outer");
        outer.addComponent(inner);
        outer.addComponent(second);

        assertEquals(List.of(first, second), outer.getExercises());
        assertEquals(List.of(inner, second), outer.getComponents());
        assertThrows(UnsupportedOperationException.class, () -> outer.getComponents().clear());
        assertSame(first, inner.getComponents().get(0));
    }

    @Test
    void rejectsDuplicateChildrenAndCycles() {
        TherapyModule parent = new TherapyModule("Parent");
        TherapyModule child = new TherapyModule("Child");
        parent.addComponent(child);

        assertThrows(IllegalArgumentException.class, () -> parent.addComponent(child));
        assertThrows(IllegalArgumentException.class, () -> parent.addComponent(parent));
        assertThrows(IllegalArgumentException.class, () -> child.addComponent(parent));
        assertFalse(parent.getComponents().isEmpty());
        assertTrue(child.getComponents().isEmpty());
    }

    private static RehabilitationExercise exercise(String name) {
        return new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 5));
    }
}
