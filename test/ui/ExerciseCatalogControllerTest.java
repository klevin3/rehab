package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * E1-07 - Create a catalog exercise, from the form values to the catalog.
 */
class ExerciseCatalogControllerTest {

    private ExerciseCatalog catalog;
    private ExerciseCatalogController controller;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        controller = new ExerciseCatalogController(catalog);
    }

    @Test
    void validFormCreatesExercise() {
        var result = controller.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS, "12");

        assertTrue(result.isSuccess());
        assertEquals("Squat", result.exercise().name());
        assertEquals(new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), result.exercise().getGoal());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void targetWithSurroundingSpacesIsAccepted() {
        var result = controller.createExercise(
                "Plank", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, " 45 ");

        assertTrue(result.isSuccess());
        assertEquals(45, result.exercise().getGoal().target());
    }

    @Test
    void missingDistrictReturnsMessage() {
        assertFailure(controller.createExercise("Squat", null, ExerciseGoal.Type.DURATION, "60"));
    }

    @Test
    void missingGoalTypeReturnsMessage() {
        assertFailure(controller.createExercise("Squat", AnatomicalDistrict.CORE, null, "60"));
    }

    @Test
    void nonNumericTargetReturnsMessage() {
        assertFailure(controller.createExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "abc"));
        assertFailure(controller.createExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, ""));
        assertFailure(controller.createExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, null));
    }

    @Test
    void nonPositiveTargetReturnsMessage() {
        assertFailure(controller.createExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "0"));
    }

    @Test
    void blankNameReturnsMessage() {
        assertFailure(controller.createExercise(
                "   ", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
    }

    @Test
    void duplicateNameReturnsMessage() {
        controller.createExercise("Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");

        assertFailure(controller.createExercise(
                "squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
    }

    private void assertFailure(ExerciseCatalogController.CreationResult result) {
        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertFalse(result.errorMessage().isBlank());
        assertTrue(catalog.getExercises().size() <= 1);
    }
}
