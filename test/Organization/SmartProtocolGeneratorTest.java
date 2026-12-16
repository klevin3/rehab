package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.ClinicalTag;
import Exercise.RehabilitationExercise;
import java.util.List;
import java.util.Set;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;

class SmartProtocolGeneratorTest {

    @Test
    void generatedProtocolContainsRequestedCountForSelectedProfileAndIsRegistered() {
        ExerciseCatalog catalog = new ExerciseCatalog();
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        catalog.createExercise("Shoulder roll", AnatomicalDistrict.UPPER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        catalog.createExercise("Bridge", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10));
        SmartProtocolGenerator generator = new SmartProtocolGenerator();
        Protocols protocols = new Protocols();

        List<RehabilitationExercise> candidates = generator.getEligibleExercises(catalog);
        TherapyProtocol generated = generator.generateProtocol(protocols, "Lower limb plan",
                ClinicalProfileType.CARDIAC_REHAB, candidates, 2);

        assertEquals("Lower limb plan", generated.name());
        assertSame(ClinicalProfileType.CARDIAC_REHAB, generated.getTargetProfile());
        assertEquals(candidates.subList(0, 2), generated.getExercises());
        assertSame(generated, protocols.getProtocols().get(0));
    }

    @Test
    void generationWithNoMatchingExercisesFailsWithoutRegisteringAnEmptyProtocol() {
        Protocols protocols = new Protocols();
        SmartProtocolGenerator generator = new SmartProtocolGenerator();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> generator.generateProtocol(protocols, "Empty plan", ClinicalProfileType.ATHLETIC, List.of(), 3));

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
    void matchesAllRequiredTagsAndRejectsAnyExcludedTag() {
        var catalog = new ExerciseCatalog();
        var goal = new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8);
        var cycling = catalog.createExercise("Cycling", AnatomicalDistrict.CARDIO, goal);
        cycling.setClinicalTags(Set.of(ClinicalTag.SEATED_ONLY, ClinicalTag.LOW_IMPACT, ClinicalTag.CARDIO_SAFE));
        var march = catalog.createExercise("Seated march", AnatomicalDistrict.LOWER_LIMB, goal);
        march.setClinicalTags(Set.of(ClinicalTag.SEATED_ONLY, ClinicalTag.LOW_IMPACT));
        var rolls = catalog.createExercise("Shoulder rolls", AnatomicalDistrict.UPPER_LIMB, goal);
        rolls.setClinicalTags(Set.of(ClinicalTag.LOW_IMPACT));
        var untagged = catalog.createExercise("Arm raise", AnatomicalDistrict.UPPER_LIMB, goal);
        var generator = new SmartProtocolGenerator();
        var candidates = generator.getEligibleExercises(catalog);

        assertEquals(List.of(march), generator.filterByClinicalTags(candidates,
                Set.of(ClinicalTag.SEATED_ONLY, ClinicalTag.LOW_IMPACT),
                Set.of(ClinicalTag.CARDIO_SAFE, ClinicalTag.HIGH_FALL_RISK)));
        assertEquals(List.of(march, rolls, untagged), generator.filterByClinicalTags(
                candidates, Set.of(), Set.of(ClinicalTag.CARDIO_SAFE)));
        assertEquals(candidates, generator.filterByClinicalTags(candidates, Set.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> generator.filterByClinicalTags(
                candidates, Set.of(ClinicalTag.SEATED_ONLY), Set.of(ClinicalTag.SEATED_ONLY)));
    }
}
