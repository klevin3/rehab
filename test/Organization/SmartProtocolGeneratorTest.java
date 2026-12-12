package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import java.util.List;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;

class SmartProtocolGeneratorTest {

    @Test
    void generatedProtocolStoresTheFilteredExercisesInOrderAndIsRegistered() {
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        catalog.createExercise("Shoulder roll", AnatomicalDistrict.UPPER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        RehabilitationExercise bridge = catalog.createExercise("Bridge", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        SmartProtocolGenerator generator = new SmartProtocolGenerator();
        Protocols protocols = new Protocols();

        List<RehabilitationExercise> candidates = generator.getEligibleExercises(catalog);
        List<RehabilitationExercise> matchingDistrict = generator.filterByAnatomicalDistrict(
                candidates, AnatomicalDistrict.LOWER_LIMB);
        TherapyProtocol generated = generator.generateProtocol(protocols, "Lower limb plan",
                ClinicalProfileType.CARDIAC_REHAB, matchingDistrict);

        assertEquals("Lower limb plan", generated.name());
        assertSame(ClinicalProfileType.CARDIAC_REHAB, generated.getTargetProfile());
        assertEquals(List.of(squat, bridge), generated.getExercises());
        assertSame(generated, protocols.getProtocols().get(0));
    }

    @Test
    void generationWithNoMatchingExercisesFailsWithoutRegisteringAnEmptyProtocol() {
        Protocols protocols = new Protocols();
        SmartProtocolGenerator generator = new SmartProtocolGenerator();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> generator.generateProtocol(protocols, "Empty plan", ClinicalProfileType.ATHLETIC, List.of()));

        assertTrue(error.getMessage().contains("No exercises match"));
        assertTrue(protocols.getProtocols().isEmpty());
    }
}
