package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.awt.Component;
import javax.swing.JPanel;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;

class ExerciseCatalogControllerTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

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

        @Override
        protected void displayHeartRateErrorMessage() {
            errorMessagesShown++;
        }
    }
}
