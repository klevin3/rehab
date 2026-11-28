package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.awt.Component;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;

class ExerciseCatalogControllerTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    @Test
    void createsExerciseWithEnteredHeartRateAndDisplaysIt() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();
        getIntensityTextField(controller).setText("5");
        getHeartRateTextField(controller).setText("130");

        RehabilitationExercise exercise = controller.createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(5, exercise.getTargetIntensity());
        assertEquals(130, exercise.getMaxSafeHeartRateBpm());
        assertEquals("Squat — maximum safe heart rate: 130 BPM", controller.getExerciseDisplayText(exercise));
    }

    @Test
    void createsTimedAndRepetitionGoalsFromFormInput() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();
        getHeartRateTextField(controller).setText("130");
        getIntensityTextField(controller).setText("0");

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
        getIntensityTextField(controller).setText("5");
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
        getIntensityTextField(controller).setText("5");

        assertThrows(IllegalArgumentException.class,
                () -> controller.createExercise("Squat", AnatomicalDistrict.CORE, GOAL));
        assertEquals(1, controller.errorMessagesShown);
    }

    @Test
    void invalidGoalOrIntensityShowsFieldMessageAndBlocksCreateOrUpdate() {
        SilentExerciseCatalogController controller = new SilentExerciseCatalogController();
        getIntensityTextField(controller).setText("5");
        getHeartRateTextField(controller).setText("120");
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

    private static JTextField getHeartRateTextField(ExerciseCatalogController controller) {
        JPanel panel = controller.getMaxSafeHeartRateInput();
        for (Component component : panel.getComponents()) {
            if (component instanceof JTextField textField) {
                return textField;
            }
        }
        throw new AssertionError("Heart-rate text field is missing from the controller panel");
    }

    private static JTextField getIntensityTextField(ExerciseCatalogController controller) {
        JPanel panel = controller.getTargetIntensityInput();
        for (Component component : panel.getComponents()) {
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
        JPanel panel = controller.getExerciseGoalInput();
        for (Component component : panel.getComponents()) {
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
