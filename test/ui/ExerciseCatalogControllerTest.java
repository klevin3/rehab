package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.awt.Component;
import javax.swing.JPanel;
import javax.swing.JTextField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExerciseCatalogControllerTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    private ExerciseCatalog catalog;
    private SilentExerciseCatalogController catalogController;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        catalogController = new SilentExerciseCatalogController(catalog);
        getHeartRateTextField(catalogController).setText("130");
    }

    @Test
    void createsExerciseWithEnteredHeartRateAndDisplaysIt() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();
        getHeartRateTextField(controller).setText("130");

        RehabilitationExercise exercise = controller.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(130, exercise.getMaxSafeHeartRateBpm());
        assertEquals("Squat — maximum safe heart rate: 130 BPM", controller.getExerciseDisplayText(exercise));
    }

    @Test
    void updatesAndReloadsHeartRateLimit() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 120);

        controller.loadHeartRateLimitForEdit(exercise);
        assertEquals("120", getHeartRateTextField(controller).getText());

        getHeartRateTextField(controller).setText("140");
        controller.updateExerciseHeartRateLimit(exercise);
        assertEquals(140, exercise.getMaxSafeHeartRateBpm());

        SilentExerciseCatalogController reopenedForm = new SilentExerciseCatalogController();
        reopenedForm.loadHeartRateLimitForEdit(exercise);
        assertEquals("140", getHeartRateTextField(reopenedForm).getText());
    }

    @Test
    void invalidInputShowsMessageAndPreventsCreateOrUpdate() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();
        getHeartRateTextField(controller).setText("221");

        assertThrows(IllegalArgumentException.class,
                () -> controller.createExercise("Squat", AnatomicalDistrict.CORE, GOAL));
        assertEquals(1, controller.errorMessagesShown);

        RehabilitationExercise existing = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.CORE, GOAL, 100);
        assertThrows(IllegalArgumentException.class,
                () -> controller.updateExerciseHeartRateLimit(existing));
        assertEquals(100, existing.getMaxSafeHeartRateBpm());
        assertEquals(2, controller.errorMessagesShown);
    }

    @Test
    void missingInputShowsMessageAndPreventsCreate() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();

        assertThrows(IllegalArgumentException.class,
                () -> controller.createExercise("Squat", AnatomicalDistrict.CORE, GOAL));
        assertEquals(1, controller.errorMessagesShown);
    }

    @Test
    void createExerciseAddsToTheCatalog() {
        RehabilitationExercise exercise = catalogController.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(1, catalog.getExercises().size());
        assertEquals(exercise, catalog.getExercises().get(0));
    }

    @Test
    void createExerciseRejectsDuplicateNameAndKeepsCatalogUnchanged() {
        catalogController.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertThrows(IllegalArgumentException.class,
                () -> catalogController.createExercise("squat", AnatomicalDistrict.CORE, GOAL));
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void validFormCreatesExercise() {
        var result = catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS, "12");

        assertTrue(result.isSuccess());
        assertEquals("Squat", result.exercise().name());
        assertEquals(new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), result.exercise().getGoal());
        assertEquals(130, result.exercise().getMaxSafeHeartRateBpm());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void targetWithSurroundingSpacesIsAccepted() {
        var result = catalogController.tryCreateExercise(
                "Plank", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, " 45 ");

        assertTrue(result.isSuccess());
        assertEquals(45, result.exercise().getGoal().target());
    }

    @Test
    void missingDistrictReturnsMessage() {
        assertFailure(catalogController.tryCreateExercise("Squat", null, ExerciseGoal.Type.DURATION, "60"));
    }

    @Test
    void missingGoalTypeReturnsMessage() {
        assertFailure(catalogController.tryCreateExercise("Squat", AnatomicalDistrict.CORE, null, "60"));
    }

    @Test
    void nonNumericTargetReturnsMessage() {
        assertFailure(catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "abc"));
        assertFailure(catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, ""));
        assertFailure(catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, null));
    }

    @Test
    void nonPositiveTargetReturnsMessage() {
        assertFailure(catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "0"));
    }

    @Test
    void blankNameReturnsMessage() {
        assertFailure(catalogController.tryCreateExercise(
                "   ", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
    }

    @Test
    void duplicateNameReturnsMessage() {
        catalogController.tryCreateExercise("Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");

        assertFailure(catalogController.tryCreateExercise(
                "squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
    }

    @Test
    void missingOrInvalidHeartRateReturnsMessageWithoutDialog() {
        getHeartRateTextField(catalogController).setText("");
        assertFailure(catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        getHeartRateTextField(catalogController).setText("221");
        assertFailure(catalogController.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        assertEquals(0, catalogController.errorMessagesShown);
        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void rowShowsAllFieldsOfAnExercise() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 130);
        exercise.setTargetIntensity(7);

        assertArrayEquals(
                new String[] {"Squat", "Lower limb", "60 s", "7", "130 BPM"},
                catalogController.getExerciseRow(exercise));
    }

    @Test
    void rowShowsRepetitionsGoal() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Plank", AnatomicalDistrict.CORE, new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), 120);

        assertEquals("12 reps", catalogController.getExerciseRow(exercise)[2]);
    }

    @Test
    void rowShowsNotSetWhenHeartRateIsMissing() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.CORE, GOAL);

        assertEquals("not set", catalogController.getExerciseRow(exercise)[4]);
    }

    @Test
    void rowShowsIntensityAsNumberEvenWhenZero() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.CORE, GOAL, 120);

        assertEquals("0", catalogController.getExerciseRow(exercise)[3]);
    }

    @Test
    void rowFormatsEveryDistrict() {
        assertEquals("Upper limb", districtCell(AnatomicalDistrict.UPPER_LIMB));
        assertEquals("Lower limb", districtCell(AnatomicalDistrict.LOWER_LIMB));
        assertEquals("Core", districtCell(AnatomicalDistrict.CORE));
        assertEquals("Cardio", districtCell(AnatomicalDistrict.CARDIO));
    }

    private String districtCell(AnatomicalDistrict district) {
        return catalogController.getExerciseRow(
                new RehabilitationExercise("Exercise", district, GOAL, 120))[1];
    }

    private void assertFailure(ExerciseCatalogController.CreationResult result) {
        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertFalse(result.errorMessage().isBlank());
        assertTrue(catalog.getExercises().size() <= 1);
    }

    private static JTextField getHeartRateTextField(ExerciseCatalogController controller) {
        JPanel panel = controller.getMaxSafeHeartRateInput();
        for (Component component : panel.getComponents()) {
            if (component instanceof JTextField textField) {
                return textField;
            }
        }
        throw new AssertionError("Heart-rate text field is missing from the controller panel");
    }

    private static final class SilentExerciseCatalogController extends ExerciseCatalogController {
        private int errorMessagesShown;

        SilentExerciseCatalogController() {
            super();
        }

        SilentExerciseCatalogController(ExerciseCatalog catalog) {
            super(catalog);
        }

        @Override
        protected void displayHeartRateErrorMessage() {
            errorMessagesShown++;
        }
    }
}
