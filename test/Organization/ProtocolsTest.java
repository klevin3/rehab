package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProtocolsTest {
    private Protocols protocols;

    @BeforeEach
    void setUp() {
        protocols = new Protocols();
    }

    @Test
    void newCollectionIsEmpty() {
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void createdProtocolIsStoredAndReturnedWithTrimmedName() {
        TherapyProtocol created = protocols.createProtocol("  Knee recovery  ");

        assertEquals("Knee recovery", created.name());
        assertEquals(1, protocols.getProtocols().size());
        assertSame(created, protocols.getProtocols().get(0));
    }

    @Test
    void createdProtocolStoresTheSelectedTargetProfile() {
        TherapyProtocol created = protocols.createProtocol("Cardiac rehab", ClinicalProfileType.CARDIAC_REHAB);

        assertSame(ClinicalProfileType.CARDIAC_REHAB, created.getTargetProfile());
        assertSame(created, protocols.getProtocols().get(0));
    }

    @Test
    void nullTargetProfileIsRejectedWithoutChangingCollection() {
        assertThrows(NullPointerException.class,
                () -> protocols.createProtocol("Unassigned", null));

        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void protocolsKeepCreationOrder() {
        protocols.createProtocol("Warm-up");
        protocols.createProtocol("Strength");

        assertEquals("Warm-up", protocols.getProtocols().get(0).name());
        assertEquals("Strength", protocols.getProtocols().get(1).name());
    }

    @Test
    void nullOrBlankNameIsRejectedWithoutChangingCollection() {
        assertThrows(NullPointerException.class, () -> protocols.createProtocol(null));
        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("   "));
        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("."));
        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("!?-"));

        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void duplicateNameIsRejectedIgnoringCaseAndSurroundingWhitespace() {
        protocols.createProtocol("Knee recovery");

        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("KNEE RECOVERY"));
        assertThrows(IllegalArgumentException.class, () -> protocols.createProtocol("  knee recovery  "));

        assertEquals(1, protocols.getProtocols().size());
    }

    @Test
    void renameKeepsTheSameProtocolAndAllowsCaseOnlyChanges() {
        TherapyProtocol protocol = protocols.createProtocol("Warm-up", ClinicalProfileType.ATHLETIC);

        protocols.renameProtocol(protocol, "  WARM-UP  ");

        assertSame(protocol, protocols.getProtocols().get(0));
        assertEquals("WARM-UP", protocol.nameProperty().get());
        assertSame(ClinicalProfileType.ATHLETIC, protocol.getTargetProfile());

        protocols.renameProtocol(protocol, "Mobility");
        assertEquals("Warm-up", protocols.createProtocol("Warm-up").name());
    }

    @Test
    void renameRejectsBlankAndDuplicateNamesWithoutChangingTheProtocol() {
        TherapyProtocol protocol = protocols.createProtocol("Warm-up");
        protocols.createProtocol("Strength");

        assertThrows(IllegalArgumentException.class, () -> protocols.renameProtocol(protocol, "   "));
        assertThrows(IllegalArgumentException.class, () -> protocols.renameProtocol(protocol, "."));
        assertThrows(IllegalArgumentException.class, () -> protocols.renameProtocol(protocol, "  STRENGTH  "));
        assertEquals("Warm-up", protocol.name());
    }

    @Test
    void returnedProtocolListCannotBeModified() {
        assertThrows(UnsupportedOperationException.class,
                () -> protocols.getProtocols().add(new TherapyProtocol("Warm-up")));

        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void removesOnlyTheRequestedProtocol() {
        TherapyProtocol first = protocols.createProtocol("Warm-up");
        TherapyProtocol second = protocols.createProtocol("Strength");

        assertTrue(protocols.removeProtocol(first));

        assertEquals(java.util.List.of(second), protocols.getProtocols());
        assertTrue(!protocols.removeProtocol(first));
    }

    @Test
    void findProtocolsUsingReturnsOnlyTheProtocolsThatContainThatExercise() {
        RehabilitationExercise squat = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, new ExerciseGoal(ExerciseGoal.Type.DURATION, 60));
        RehabilitationExercise plank = new RehabilitationExercise(
                "Plank", AnatomicalDistrict.CORE, new ExerciseGoal(ExerciseGoal.Type.DURATION, 60));
        TherapyProtocol warmUp = protocols.createProtocol("Warm-up");
        TherapyProtocol coolDown = protocols.createProtocol("Cool-down");
        protocols.createProtocol("Empty");
        warmUp.addExercise(squat);
        coolDown.addExercise(squat);
        coolDown.addExercise(plank);

        assertEquals(java.util.List.of(warmUp, coolDown), protocols.findProtocolsUsing(squat));
        assertEquals(java.util.List.of(coolDown), protocols.findProtocolsUsing(plank));
        assertTrue(protocols.findProtocolsUsing(new RehabilitationExercise(
                "Squat", AnatomicalDistrict.CORE, new ExerciseGoal(ExerciseGoal.Type.DURATION, 60))).isEmpty());
    }
}
