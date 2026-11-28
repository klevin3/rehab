package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.awt.Component;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExerciseCatalogControllerTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    private ExerciseCatalog catalog;
    private SilentExerciseCatalogController controller;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        controller = new SilentExerciseCatalogController(catalog);
        getHeartRateTextField(controller).setText("130");
        getIntensityTextField(controller).setText("5");
    }

    @Test
    void createsExerciseWithEnteredHeartRateIntensityAndDisplayText() {
        RehabilitationExercise exercise = controller.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(5, exercise.getTargetIntensity());
        assertEquals(130, exercise.getMaxSafeHeartRateBpm());
        assertEquals("Squat — maximum safe heart rate: 130 BPM", controller.getExerciseDisplayText(exercise));
        assertSame(exercise, catalog.getExercises().get(0));
    }

    @Test
    void createsTimedAndRepetitionGoalsFromFormInput() {
        setGoalFormValues(controller, ExerciseGoal.Type.DURATION, "60");
        RehabilitationExercise timed = controller.createExercise("Walk", AnatomicalDistrict.CARDIO);
        assertEquals(ExerciseGoal.Type.DURATION, timed.getGoal().type());
        assertEquals(60, timed.getGoal().target());

        setGoalFormValues(controller, ExerciseGoal.Type.REPETITIONS, "12");
        RehabilitationExercise repetitions = controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB);
        assertEquals(ExerciseGoal.Type.REPETITIONS, repetitions.getGoal().type());
        assertEquals(12, repetitions.getGoal().target());
    }

    @Test
    void updatesAndReloadsHeartRateAndIntensity() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 5, 120);

        controller.loadHeartRateLimitForEdit(exercise);
        controller.loadTargetIntensityForEdit(exercise);
        assertEquals("120", getHeartRateTextField(controller).getText());
        assertEquals("5", getIntensityTextField(controller).getText());

        getHeartRateTextField(controller).setText("140");
        getIntensityTextField(controller).setText("8");
        controller.updateExerciseHeartRateLimit(exercise);
        controller.updateExerciseIntensity(exercise);
        assertEquals(140, exercise.getMaxSafeHeartRateBpm());
        assertEquals(8, exercise.getTargetIntensity());

        SilentExerciseCatalogController reopenedForm = new SilentExerciseCatalogController();
        reopenedForm.loadHeartRateLimitForEdit(exercise);
        reopenedForm.loadTargetIntensityForEdit(exercise);
        assertEquals("140", getHeartRateTextField(reopenedForm).getText());
        assertEquals("8", getIntensityTextField(reopenedForm).getText());
    }

    @Test
    void createExerciseAddsToCatalog() {
        RehabilitationExercise exercise = controller.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(1, catalog.getExercises().size());
        assertSame(exercise, catalog.getExercises().get(0));
    }

    @Test
    void createExerciseRejectsDuplicateNameAndKeepsCatalogUnchanged() {
        controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertThrows(IllegalArgumentException.class,
                () -> controller.createExercise("squat", AnatomicalDistrict.CORE, GOAL));
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void validFormCreatesExerciseWithIntensity() {
        var result = controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS, "12");

        assertTrue(result.isSuccess());
        assertEquals("Squat", result.exercise().name());
        assertEquals(new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), result.exercise().getGoal());
        assertEquals(130, result.exercise().getMaxSafeHeartRateBpm());
        assertEquals(5, result.exercise().getTargetIntensity());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void targetWithSurroundingSpacesIsAccepted() {
        var result = controller.tryCreateExercise(
                "Plank", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, " 45 ");

        assertTrue(result.isSuccess());
        assertEquals(45, result.exercise().getGoal().target());
    }

    @Test
    void missingDistrictOrGoalTypeReturnsMessage() {
        assertFailure(controller.tryCreateExercise("Squat", null, ExerciseGoal.Type.DURATION, "60"));
        assertFailure(controller.tryCreateExercise("Squat", AnatomicalDistrict.CORE, null, "60"));
    }

    @Test
    void missingOrInvalidGoalTargetReturnsMessage() {
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "abc"));
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, ""));
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, null));
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "0"));
        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void blankOrDuplicateNameReturnsMessage() {
        assertFailure(controller.tryCreateExercise(
                "   ", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
        controller.tryCreateExercise("Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");
        assertFailure(controller.tryCreateExercise(
                "squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void invalidHeartRateOrIntensityReturnsMessageWithoutAddingExercise() {
        getHeartRateTextField(controller).setText("");
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        getHeartRateTextField(controller).setText("221");
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        getHeartRateTextField(controller).setText("130");
        getIntensityTextField(controller).setText("11");
        assertFailure(controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        assertEquals(0, controller.errorMessagesShown);
        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void invalidGoalOrIntensityShowsFieldMessageAndBlocksCreateOrUpdate() {
        setGoalFormValues(controller, null, "60");

        assertThrows(IllegalArgumentException.class,
                () -> controller.createExercise("Walk", AnatomicalDistrict.CARDIO));
        assertEquals(1, controller.goalErrorMessagesShown);

        setGoalFormValues(controller, ExerciseGoal.Type.DURATION, "60");
        getIntensityTextField(controller).setText("11");
        assertThrows(IllegalArgumentException.class,
                () -> controller.createExercise("Walk", AnatomicalDistrict.CARDIO));
        assertEquals(1, controller.intensityErrorMessagesShown);

        RehabilitationExercise existing = new RehabilitationExercise(
                "Walk", AnatomicalDistrict.CARDIO, GOAL, 5, 120);
        getIntensityTextField(controller).setText("");
        assertThrows(IllegalArgumentException.class,
                () -> controller.updateExerciseIntensity(existing));
        assertEquals(5, existing.getTargetIntensity());
        assertEquals(2, controller.intensityErrorMessagesShown);
    }

    @Test
    void rowShowsAllFieldsOfAnExercise() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 7, 130);

        assertArrayEquals(
                new String[] {"Squat", "Lower limb", "60 s", "7", "130 BPM"},
                controller.getExerciseRow(exercise));
    }

    @Test
    void rowShowsRepetitionsGoal() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Plank", AnatomicalDistrict.CORE, new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), 120);

        assertEquals("12 reps", controller.getExerciseRow(exercise)[2]);
    }

    @Test
    void rowShowsNotSetWhenHeartRateIsMissing() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.CORE, GOAL);

        assertEquals("not set", controller.getExerciseRow(exercise)[4]);
    }

    @Test
    void rowShowsIntensityAsNumberEvenWhenZero() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.CORE, GOAL, 120);

        assertEquals("0", controller.getExerciseRow(exercise)[3]);
    }

    @Test
    void rowFormatsEveryDistrict() {
        assertEquals("Upper limb", districtCell(AnatomicalDistrict.UPPER_LIMB));
        assertEquals("Lower limb", districtCell(AnatomicalDistrict.LOWER_LIMB));
        assertEquals("Core", districtCell(AnatomicalDistrict.CORE));
        assertEquals("Cardio", districtCell(AnatomicalDistrict.CARDIO));
    }

    private String districtCell(AnatomicalDistrict district) {
        return controller.getExerciseRow(
                new RehabilitationExercise("Exercise", district, GOAL, 120))[1];
    }

    private void assertFailure(ExerciseCatalogController.CreationResult result) {
        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertFalse(result.errorMessage().isBlank());
        assertTrue(catalog.getExercises().size() <= 1);
    }

    private static JTextField getHeartRateTextField(ExerciseCatalogController controller) {
        for (Component component : controller.getMaxSafeHeartRateInput().getComponents()) {
            if (component instanceof JTextField textField) {
                return textField;
            }
        }
        throw new AssertionError("Heart-rate text field is missing from the controller panel");
    }

    private static JTextField getIntensityTextField(ExerciseCatalogController controller) {
        for (Component component : controller.getTargetIntensityInput().getComponents()) {
            if (component instanceof JTextField textField) {
                return textField;
            }
        }
        throw new AssertionError("Intensity text field is missing from the controller panel");
    }

    @SuppressWarnings("unchecked")
    private static void setGoalFormValues(
            ExerciseCatalogController controller,
            ExerciseGoal.Type type,
            String target
    ) {
        for (Component component : controller.getExerciseGoalInput().getComponents()) {
            if (component instanceof JComboBox<?> comboBox) {
                ((JComboBox<ExerciseGoal.Type>) comboBox).setSelectedItem(type);
            } else if (component instanceof JTextField textField) {
                textField.setText(target);
            }
        }
    }

    private static final class SilentExerciseCatalogController extends ExerciseCatalogController {
        private int errorMessagesShown;
        private int goalErrorMessagesShown;
        private int intensityErrorMessagesShown;

        SilentExerciseCatalogController() {
            super();
        }

        SilentExerciseCatalogController(ExerciseCatalog catalog) {
            super(catalog);
        }

        @Override
        protected void displayGoalErrorMessage() {
            goalErrorMessagesShown++;
        }

        @Override
        protected void displayIntensityErrorMessage() {
            intensityErrorMessagesShown++;
        }

        @Override
        protected void displayHeartRateErrorMessage() {
            errorMessagesShown++;
        }
    }
}
