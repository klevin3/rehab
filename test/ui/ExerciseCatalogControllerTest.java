package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void updateSavesTheFormValuesToTheExercise() {
        RehabilitationExercise squat = controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        getHeartRateTextField(controller).setText("150");
        getIntensityTextField(controller).setText("8");

        var result = controller.tryUpdateExercise(
                squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.REPETITIONS, "12");

        assertTrue(result.isSuccess());
        assertSame(squat, result.exercise());
        assertEquals("Deep squat", squat.name());
        assertEquals(AnatomicalDistrict.CARDIO, squat.getAnatomicalDistrict());
        assertEquals(new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), squat.getGoal());
        assertEquals(8, squat.getTargetIntensity());
        assertEquals(150, squat.getMaxSafeHeartRateBpm());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void updateWithoutASelectedExerciseReturnsMessage() {
        var result = controller.tryUpdateExercise(
                null, "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");

        assertFalse(result.isSuccess());
        assertEquals("Select an exercise to edit", result.errorMessage());
    }

    @Test
    void updateCanKeepTheExerciseOwnName() {
        RehabilitationExercise squat = controller.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        var result = controller.tryUpdateExercise(
                squat, "Squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "90");

        assertTrue(result.isSuccess());
        assertEquals(90, squat.getGoal().target());
    }

    @Test
    void updateWithInvalidValuesReturnsMessageAndChangesNothing() {
        controller.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        RehabilitationExercise squat = controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertUpdateFails(squat, "plank", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");
        assertUpdateFails(squat, "   ", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");
        assertUpdateFails(squat, "Deep squat", null, ExerciseGoal.Type.DURATION, "60");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, null, "60");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "abc");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "0");

        getHeartRateTextField(controller).setText("221");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");

        getHeartRateTextField(controller).setText("130");
        getIntensityTextField(controller).setText("11");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");

        assertEquals(0, controller.errorMessagesShown);
    }

    private void assertUpdateFails(RehabilitationExercise exercise, String name, AnatomicalDistrict district,
                                   ExerciseGoal.Type goalType, String targetText) {
        var result = controller.tryUpdateExercise(exercise, name, district, goalType, targetText);

        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertFalse(result.errorMessage().isBlank());
        assertEquals("Squat", exercise.name());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, exercise.getAnatomicalDistrict());
        assertEquals(GOAL, exercise.getGoal());
    }

    @Test
    void deleteRemovesTheExerciseFromTheCatalog() {
        controller.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        RehabilitationExercise squat = controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var result = controller.tryDeleteExercise(squat);

        assertTrue(result.isSuccess());
        assertSame(squat, result.exercise());
        assertEquals(1, catalog.getExercises().size());
        assertEquals("Plank", catalog.getExercises().get(0).name());
    }

    @Test
    void exerciseUsedInAProtocolCannotBeDeleted() {
        Protocols protocols = new Protocols();
        ExerciseCatalog sharedCatalog = new ExerciseCatalog();
        ExerciseCatalogController sharedController = new ExerciseCatalogController(sharedCatalog, protocols);
        RehabilitationExercise squat = sharedCatalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocols.createProtocol("Warm-up").addExercise(squat);
        protocols.createProtocol("Cool-down").addExercise(squat);

        var result = sharedController.tryDeleteExercise(squat);

        assertFalse(result.isSuccess());
        assertTrue(result.errorMessage().contains("Warm-up"));
        assertTrue(result.errorMessage().contains("Cool-down"));
        assertEquals(1, sharedCatalog.getExercises().size());
    }

    @Test
    void blockedReasonIsNullWhenTheExerciseIsNotInAnyProtocol() {
        Protocols protocols = new Protocols();
        ExerciseCatalog sharedCatalog = new ExerciseCatalog();
        ExerciseCatalogController sharedController = new ExerciseCatalogController(sharedCatalog, protocols);
        RehabilitationExercise squat = sharedCatalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        RehabilitationExercise plank = sharedCatalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        protocols.createProtocol("Warm-up").addExercise(squat);

        assertNull(sharedController.getDeleteBlockedReason(plank));
        assertNull(sharedController.getDeleteBlockedReason(null));
        assertTrue(sharedController.tryDeleteExercise(plank).isSuccess());
        assertEquals(1, sharedCatalog.getExercises().size());
    }

    @Test
    void exerciseBecomesDeletableAfterItIsRemovedFromEveryProtocol() {
        Protocols protocols = new Protocols();
        ExerciseCatalog sharedCatalog = new ExerciseCatalog();
        ExerciseCatalogController sharedController = new ExerciseCatalogController(sharedCatalog, protocols);
        RehabilitationExercise squat = sharedCatalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        TherapyProtocol warmUp = protocols.createProtocol("Warm-up");
        warmUp.addExercise(squat);
        warmUp.addExercise(squat);

        warmUp.removeExerciseAt(0);
        assertFalse(sharedController.tryDeleteExercise(squat).isSuccess());

        warmUp.removeExerciseAt(0);
        assertTrue(sharedController.tryDeleteExercise(squat).isSuccess());
        assertTrue(sharedCatalog.getExercises().isEmpty());
    }

    @Test
    void exerciseCanBeDeletedAgainWhenNoProtocolContainsIt() {
        Protocols protocols = new Protocols();
        ExerciseCatalog sharedCatalog = new ExerciseCatalog();
        ExerciseCatalogController sharedController = new ExerciseCatalogController(sharedCatalog, protocols);
        RehabilitationExercise squat = sharedCatalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        protocols.createProtocol("Warm-up");

        assertTrue(sharedController.tryDeleteExercise(squat).isSuccess());
        assertTrue(sharedCatalog.getExercises().isEmpty());
    }

    @Test
    void operationsDoneThroughTheControllerNotifyCatalogObservers() {
        int[] notifications = {0};
        catalog.addChangeListener(() -> notifications[0]++);

        var created = controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.DURATION, "60");
        assertEquals(1, notifications[0]);

        controller.tryUpdateExercise(
                created.exercise(), "Deep squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "90");
        assertEquals(2, notifications[0]);

        controller.tryDeleteExercise(created.exercise());
        assertEquals(3, notifications[0]);
    }

    @Test
    void failedOperationsDoneThroughTheControllerDoNotNotifyObservers() {
        RehabilitationExercise squat = controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        int[] notifications = {0};
        catalog.addChangeListener(() -> notifications[0]++);

        controller.tryCreateExercise("squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");
        controller.tryUpdateExercise(squat, "   ", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");
        controller.tryDeleteExercise(null);

        assertEquals(0, notifications[0]);
    }

    @Test
    void deleteWithoutASelectedExerciseReturnsMessage() {
        controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var result = controller.tryDeleteExercise(null);

        assertFalse(result.isSuccess());
        assertEquals("Select an exercise to delete", result.errorMessage());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void deleteOfAnExerciseOutsideTheCatalogReturnsMessage() {
        controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        RehabilitationExercise outsider = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        var result = controller.tryDeleteExercise(outsider);

        assertFalse(result.isSuccess());
        assertFalse(result.errorMessage().isBlank());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void deletingTheSameExerciseTwiceReturnsMessage() {
        RehabilitationExercise squat = controller.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        controller.tryDeleteExercise(squat);

        var result = controller.tryDeleteExercise(squat);

        assertFalse(result.isSuccess());
        assertFalse(result.errorMessage().isBlank());
        assertTrue(catalog.getExercises().isEmpty());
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
