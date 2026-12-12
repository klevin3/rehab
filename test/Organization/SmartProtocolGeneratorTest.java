package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.ExerciseContraindication;
import Exercise.RehabilitationExercise;
import java.util.List;
import java.util.Random;
import java.util.Set;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;

class SmartProtocolGeneratorTest {

    @Test
    void generatedProtocolContainsExpectedRandomCountForSelectedProfileAndIsRegistered() {
        ExerciseCatalog catalog = new ExerciseCatalog();
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        catalog.createExercise("Shoulder roll", AnatomicalDistrict.UPPER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        catalog.createExercise("Bridge", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        long seed = 41L;
        SmartProtocolGenerator generator = new SmartProtocolGenerator(new Random(seed));
        Protocols protocols = new Protocols();

        List<RehabilitationExercise> candidates = generator.getEligibleExercises(catalog);
        int expectedCount = new Random(seed).nextInt(1, candidates.size() + 1);
        TherapyProtocol generated = generator.generateProtocol(protocols, "Lower limb plan",
                ClinicalProfileType.CARDIAC_REHAB, candidates);

        assertEquals("Lower limb plan", generated.name());
        assertSame(ClinicalProfileType.CARDIAC_REHAB, generated.getTargetProfile());
        assertTrue(expectedCount >= 1 && expectedCount <= candidates.size());
        assertEquals(candidates.subList(0, expectedCount), generated.getExercises());
        assertSame(generated, protocols.getProtocols().get(0));
    }

    @Test
    void generationWithNoMatchingExercisesFailsWithoutRegisteringAnEmptyProtocol() {
        Protocols protocols = new Protocols();
        SmartProtocolGenerator generator = new SmartProtocolGenerator();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> generator.generateProtocol(protocols, "Empty plan", ClinicalProfileType.ATHLETIC, List.of()));

        assertTrue(error.getMessage().contains("No eligible exercises"));
        assertTrue(protocols.getProtocols().isEmpty());
    }

    @Test
    void maximumDifficultyKeepsExercisesAtOrBelowTheLimitAndRejectsInvalidLimits() {
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise easy = catalog.createExercise("Easy", AnatomicalDistrict.CORE,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8), 2, 120);
        RehabilitationExercise atLimit = catalog.createExercise("At limit", AnatomicalDistrict.CORE,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8), 5, 120);
        catalog.createExercise("Above limit", AnatomicalDistrict.CORE,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8), 6, 120);
        SmartProtocolGenerator generator = new SmartProtocolGenerator();

        assertEquals(List.of(easy, atLimit), generator.filterByMaximumDifficulty(
                generator.getEligibleExercises(catalog), 5));
        assertThrows(IllegalArgumentException.class,
                () -> generator.filterByMaximumDifficulty(generator.getEligibleExercises(catalog),
                        ExerciseIntensityLimits.MAX_INTENSITY + 1));
    }

    @Test
    void contraindicationFilterExcludesMatchesAndKeepsExercisesWithoutRecordedData() {
        ExerciseCatalog catalog = new ExerciseCatalog();
        RehabilitationExercise incompatible = catalog.createExercise(
                "Jump", AnatomicalDistrict.LOWER_LIMB, new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8));
        incompatible.setContraindications(Set.of(ExerciseContraindication.FALL_RISK));
        RehabilitationExercise compatible = catalog.createExercise(
                "Seated march", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8));
        RehabilitationExercise noContraindicationData = catalog.createExercise(
                "Arm raise", AnatomicalDistrict.UPPER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8));
        SmartProtocolGenerator generator = new SmartProtocolGenerator();

        assertEquals(List.of(compatible, noContraindicationData), generator.excludeContraindicatedExercises(
                generator.getEligibleExercises(catalog), Set.of(ExerciseContraindication.FALL_RISK)));
        assertEquals(generator.getEligibleExercises(catalog), generator.excludeContraindicatedExercises(
                generator.getEligibleExercises(catalog), Set.of()));
    }
}
