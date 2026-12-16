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
    void groupsNonConsecutiveExercisesAtTheFirstSelectedPosition() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise before = exercise("Before");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise middle = exercise("Middle");
        RehabilitationExercise last = exercise("Last");
        protocol.addExercise(before);
        protocol.addExercise(first);
        protocol.addExercise(middle);
        protocol.addExercise(last);

        TherapyModule module = protocol.groupExercises("Module", List.of(last, first));

        assertEquals(List.of(first, last), module.getExercises());
        assertEquals(List.of(before, module, middle), protocol.getComponents());
        assertEquals(List.of(before, first, last, middle), protocol.getExercises());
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
    void allowsRepeatedOccurrencesAndRejectsNullOrOutOfProtocolSelections() {
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise outsider = exercise("Outsider");
        List<RehabilitationExercise> protocolExercises = List.of(first, second);

        assertThrows(NullPointerException.class,
                () -> TherapyModule.createFromSelection("Module", Arrays.asList(first, null), protocolExercises));
        TherapyModule repeated = TherapyModule.createFromSelection(
                "Repeated", List.of(first, first), protocolExercises);
        assertEquals(List.of(first, first), repeated.getExercises());
        assertThrows(IllegalArgumentException.class,
                () -> TherapyModule.createFromSelection("Module", List.of(first, outsider), protocolExercises));
    }

    @Test
    void groupsRepeatedOccurrencesOfTheSameExercise() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise repeated = exercise("Repeated");
        protocol.addExercise(repeated);
        protocol.addExercise(repeated);

        TherapyModule module = protocol.groupExercises("Module", List.of(repeated, repeated));

        assertEquals(List.of(repeated, repeated), module.getExercises());
        assertEquals(List.of(module), protocol.getComponents());
        assertEquals(List.of(repeated, repeated), protocol.getExercises());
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

    @Test
    void duplicatePreservesNestedOrderAndExerciseSettings() {
        RehabilitationExercise warmup = new RehabilitationExercise("Warm-up", AnatomicalDistrict.CARDIO,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 30), 4, 145);
        RehabilitationExercise mobility = new RehabilitationExercise("Knee mobility", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), 6, 135);
        TherapyModule nested = new TherapyModule("Mobility block");
        nested.addComponent(mobility);
        TherapyModule original = new TherapyModule("Warm-up routine");
        original.addComponent(warmup);
        original.addComponent(nested);

        TherapyModule duplicate = original.duplicate("Warm-up routine (copy)");

        assertEquals(List.of(warmup, mobility), duplicate.getExercises());
        assertSame(warmup, duplicate.getExercises().get(0));
        assertSame(mobility, duplicate.getExercises().get(1));
        assertEquals(List.of(warmup, nested), original.getComponents());
        assertEquals(List.of("Warm-up", "Mobility block"), duplicate.getComponents().stream()
                .map(ProtocolComponent::getName).toList());
        TherapyModule copiedNested = (TherapyModule) duplicate.getComponents().get(1);
        assertEquals(List.of(mobility), copiedNested.getExercises());
        assertFalse(copiedNested == nested);
        assertEquals(warmup.getGoal(), duplicate.getExercises().get(0).getGoal());
        assertEquals(warmup.getTargetIntensity(), duplicate.getExercises().get(0).getTargetIntensity());
        assertEquals(warmup.getMaxSafeHeartRateBpm(), duplicate.getExercises().get(0).getMaxSafeHeartRateBpm());
        assertEquals(mobility.getGoal(), duplicate.getExercises().get(1).getGoal());
        assertEquals(mobility.getTargetIntensity(), duplicate.getExercises().get(1).getTargetIntensity());
        assertEquals(mobility.getMaxSafeHeartRateBpm(), duplicate.getExercises().get(1).getMaxSafeHeartRateBpm());
    }

    @Test
    void changingDuplicateMembershipDoesNotChangeOriginalModule() {
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise third = exercise("Third");
        TherapyModule original = new TherapyModule("Original");
        original.addComponent(first);
        original.addComponent(second);
        TherapyModule duplicate = original.duplicate("Original (copy)");

        assertTrue(duplicate.removeComponent(first));
        duplicate.addComponent(third);

        assertEquals(List.of(first, second), original.getExercises());
        assertEquals(List.of(second, third), duplicate.getExercises());
        assertEquals(List.of(first, second), original.getComponents());
    }

    @Test
    void protocolDuplicatesModuleAfterSourceWithUniqueNameAndUpdatedPrescriptionCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise last = exercise("Last");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(last);
        TherapyModule original = protocol.groupExercises("Warm-up", List.of(first, second));
        int firstCountBeforeDuplicate = first.getPrescriptionCount();
        int secondCountBeforeDuplicate = second.getPrescriptionCount();

        TherapyModule copy = protocol.duplicateModule(original);
        TherapyModule secondCopy = protocol.duplicateModule(original);

        assertEquals("Warm-up (copy)", copy.getName());
        assertEquals("Warm-up (copy 2)", secondCopy.getName());
        assertEquals(List.of(original, copy, secondCopy, last), protocol.getComponents());
        assertEquals(firstCountBeforeDuplicate + 2, first.getPrescriptionCount());
        assertEquals(secondCountBeforeDuplicate + 2, second.getPrescriptionCount());
        assertEquals(List.of(first, second, first, second, first, second, last), protocol.getExercises());
    }

    @Test
    void protocolRejectsMissingAndTooSmallModulesWithoutChangingSequenceOrCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule valid = protocol.groupExercises("Valid", List.of(first, second));
        TherapyModule outsider = new TherapyModule("Outsider");
        TherapyModule tooSmall = new TherapyModule("Too small");
        tooSmall.addComponent(first);
        List<ProtocolComponent> before = List.copyOf(protocol.getComponents());
        int firstCount = first.getPrescriptionCount();
        int secondCount = second.getPrescriptionCount();

        assertThrows(IllegalArgumentException.class, () -> protocol.duplicateModule(outsider));
        assertThrows(IllegalArgumentException.class, () -> protocol.duplicateModule(tooSmall));

        assertEquals(before, protocol.getComponents());
        assertEquals(firstCount, first.getPrescriptionCount());
        assertEquals(secondCount, second.getPrescriptionCount());
        assertSame(valid, protocol.getComponents().get(0));
    }

    @Test
    void addsCatalogExercisesToModuleAtEndAndUpdatesPrescriptionCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise added = exercise("Added");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        int countBefore = added.getPrescriptionCount();

        protocol.addExercisesToModule(module, List.of(added), List.of(first, second, added));

        assertEquals(List.of(first, second, added), module.getExercises());
        assertEquals(List.of(first, second, added), protocol.getExercises());
        assertEquals(countBefore + 1, added.getPrescriptionCount());
    }

    @Test
    void addsSameCatalogExerciseMoreThanOnceAsSeparateOccurrences() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise repeated = exercise("Repeated");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        int countBefore = repeated.getPrescriptionCount();

        protocol.addExercisesToModule(module, List.of(repeated, repeated), List.of(repeated));

        assertEquals(List.of(first, second, repeated, repeated), module.getExercises());
        assertEquals(countBefore + 2, repeated.getPrescriptionCount());
    }

    @Test
    void rejectsInvalidModuleExerciseRequestsWithoutPartialChanges() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise available = exercise("Available");
        RehabilitationExercise stale = exercise("Stale");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        List<RehabilitationExercise> before = List.copyOf(module.getExercises());
        int availableCount = available.getPrescriptionCount();

        assertThrows(IllegalArgumentException.class,
                () -> protocol.addExercisesToModule(module, List.of(), List.of(available)));
        assertThrows(IllegalArgumentException.class,
                () -> protocol.addExercisesToModule(module, List.of(available, stale), List.of(available)));
        assertThrows(IllegalArgumentException.class,
                () -> protocol.addExercisesToModule(new TherapyModule("Missing"), List.of(available), List.of(available)));

        assertEquals(before, module.getExercises());
        assertEquals(availableCount, available.getPrescriptionCount());
    }

    @Test
    void deletingModuleRemovesNestedExercisesAndUpdatesPrescriptionCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise before = exercise("Before");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise nestedExercise = exercise("Nested");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(before);
        protocol.addExercise(first);
        protocol.addExercise(nestedExercise);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, nestedExercise));
        TherapyModule nested = new TherapyModule("Nested module");
        nested.addComponent(exercise("Nested extra"));
        module.addComponent(nested);
        RehabilitationExercise nestedExtra = nested.getExercises().get(0);
        nestedExtra.recordPrescription();
        int firstCount = first.getPrescriptionCount();
        int nestedCount = nestedExercise.getPrescriptionCount();
        int nestedExtraCount = nestedExtra.getPrescriptionCount();

        protocol.deleteModule(module);

        assertEquals(List.of(before, after), protocol.getComponents());
        assertEquals(List.of(before, after), protocol.getExercises());
        assertEquals(firstCount - 1, first.getPrescriptionCount());
        assertEquals(nestedCount - 1, nestedExercise.getPrescriptionCount());
        assertEquals(nestedExtraCount - 1, nestedExtra.getPrescriptionCount());
    }

    @Test
    void deletingModulePreservesRelativeOrderOfAllOtherProtocolItems() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise before = exercise("Before");
        RehabilitationExercise moduleFirst = exercise("Module first");
        RehabilitationExercise moduleSecond = exercise("Module second");
        RehabilitationExercise middle = exercise("Middle");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(before);
        protocol.addExercise(moduleFirst);
        protocol.addExercise(moduleSecond);
        protocol.addExercise(middle);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Temporary module", List.of(moduleFirst, moduleSecond));

        protocol.deleteModule(module);

        assertEquals(List.of(before, middle, after), protocol.getComponents());
        assertEquals(List.of(before, middle, after), protocol.getExercises());
    }

    @Test
    void deletingNullOrStaleModuleLeavesProtocolAndPrescriptionCountsUnchanged() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        TherapyModule outsider = new TherapyModule("Outsider");
        outsider.addComponent(first);
        outsider.addComponent(second);
        List<ProtocolComponent> originalComponents = List.copyOf(protocol.getComponents());
        List<RehabilitationExercise> originalExercises = List.copyOf(protocol.getExercises());
        int firstCount = first.getPrescriptionCount();
        int secondCount = second.getPrescriptionCount();

        assertThrows(IllegalArgumentException.class, () -> protocol.deleteModule(null));
        assertThrows(IllegalArgumentException.class, () -> protocol.deleteModule(outsider));
        assertEquals(originalComponents, protocol.getComponents());
        assertEquals(originalExercises, protocol.getExercises());
        assertEquals(firstCount, first.getPrescriptionCount());
        assertEquals(secondCount, second.getPrescriptionCount());

        protocol.deleteModule(module);
        assertThrows(IllegalArgumentException.class, () -> protocol.deleteModule(module));
        assertEquals(List.of(), protocol.getComponents());
        assertEquals(firstCount - 1, first.getPrescriptionCount());
        assertEquals(secondCount - 1, second.getPrescriptionCount());
    }

    @Test
    void ungroupingModuleFlattensNestedExercisesInPlaceWithoutChangingCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise before = exercise("Before");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise nestedFirst = exercise("Nested first");
        RehabilitationExercise nestedSecond = exercise("Nested second");
        RehabilitationExercise last = exercise("Last");
        protocol.addExercise(before);
        protocol.addExercise(first);
        protocol.addExercise(nestedFirst);
        protocol.addExercise(last);

        TherapyModule module = protocol.groupExercises("Module", List.of(first, nestedFirst));
        TherapyModule nested = new TherapyModule("Nested module");
        nested.addComponent(nestedSecond);
        module.addComponent(nested);
        nestedSecond.recordPrescription();
        List<Integer> prescriptionCounts = List.of(before, first, nestedFirst, nestedSecond, last).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList();

        protocol.ungroupModule(module);

        assertEquals(List.of(before, first, nestedFirst, nestedSecond, last), protocol.getComponents());
        assertEquals(List.of(before, first, nestedFirst, nestedSecond, last), protocol.getExercises());
        assertEquals(prescriptionCounts, List.of(before, first, nestedFirst, nestedSecond, last).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList());
    }

    @Test
    void ungroupingNullStaleOrNestedModuleLeavesProtocolUnchanged() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        protocol.addExercise(first);
        protocol.addExercise(second);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        TherapyModule nested = new TherapyModule("Nested module");
        nested.addComponent(exercise("Nested first"));
        nested.addComponent(exercise("Nested second"));
        module.addComponent(nested);
        TherapyModule outsider = new TherapyModule("Outsider");
        outsider.addComponent(exercise("Outsider first"));
        outsider.addComponent(exercise("Outsider second"));
        List<ProtocolComponent> originalComponents = List.copyOf(protocol.getComponents());
        List<RehabilitationExercise> originalExercises = List.copyOf(protocol.getExercises());
        List<Integer> prescriptionCounts = List.of(first, second).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList();

        assertThrows(IllegalArgumentException.class, () -> protocol.ungroupModule(null));
        assertThrows(IllegalArgumentException.class, () -> protocol.ungroupModule(outsider));
        assertThrows(IllegalArgumentException.class, () -> protocol.ungroupModule(nested));

        assertEquals(originalComponents, protocol.getComponents());
        assertEquals(originalExercises, protocol.getExercises());
        assertEquals(prescriptionCounts, List.of(first, second).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList());
    }

    @Test
    void movingModuleKeepsItsContentsOrderAndPrescriptionCounts() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise before = exercise("Before");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise between = exercise("Between");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(before);
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(between);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        List<Integer> counts = List.of(before, first, second, between, after).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList();

        protocol.moveModule(module, 3);

        assertEquals(List.of(before, between, after, module), protocol.getComponents());
        assertEquals(List.of(before, between, after, first, second), protocol.getExercises());
        assertEquals(List.of(first, second), module.getExercises());
        assertEquals(counts, List.of(before, first, second, between, after).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList());
    }

    @Test
    void rejectsInvalidModuleMovesWithoutChangingProtocolAndAllowsCurrentPositionAsNoOp() {
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        RehabilitationExercise first = exercise("First");
        RehabilitationExercise second = exercise("Second");
        RehabilitationExercise after = exercise("After");
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(after);
        TherapyModule module = protocol.groupExercises("Module", List.of(first, second));
        TherapyModule outsider = new TherapyModule("Outsider");
        outsider.addComponent(exercise("Outside first"));
        outsider.addComponent(exercise("Outside second"));
        List<ProtocolComponent> originalComponents = List.copyOf(protocol.getComponents());
        List<RehabilitationExercise> originalExercises = List.copyOf(protocol.getExercises());
        List<Integer> counts = List.of(first, second, after).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList();

        assertThrows(IllegalArgumentException.class, () -> protocol.moveModule(null, 0));
        assertThrows(IllegalArgumentException.class, () -> protocol.moveModule(outsider, 0));
        assertThrows(IllegalArgumentException.class, () -> protocol.moveModule(module, -1));
        assertThrows(IllegalArgumentException.class, () -> protocol.moveModule(module, protocol.getComponents().size()));
        protocol.moveModule(module, 0);

        assertEquals(originalComponents, protocol.getComponents());
        assertEquals(originalExercises, protocol.getExercises());
        assertEquals(counts, List.of(first, second, after).stream()
                .map(RehabilitationExercise::getPrescriptionCount)
                .toList());
    }

    private static RehabilitationExercise exercise(String name) {
        return new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 5));
    }
}
