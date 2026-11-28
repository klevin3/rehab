package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ExerciseSafetyLimits;
import Exercise.RehabilitationExercise;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ExerciseCatalogController {
    private static final String HEART_RATE_ERROR_MESSAGE =
            "Enter a maximum safe heart rate between 1 and 220 BPM.";

    private final JTextField maxSafeHeartRateInput = new JTextField(6);

    /** Input component to place in the create/edit exercise form. */
    public JPanel getMaxSafeHeartRateInput() {
        JPanel input = new JPanel();
        input.add(new JLabel("Maximum safe heart rate (BPM):"));
        input.add(maxSafeHeartRateInput);
        return input;
    }

    /** Creates an exercise with the heart-rate limit entered in the form. */
    public RehabilitationExercise createExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal goal
    ) {
        return new RehabilitationExercise(
                name,
                district,
                goal,
                getEnteredMaxSafeHeartRateBpm()
        );
    }

    /** Loads the selected exercise's heart-rate limit into the edit form. */
    public void loadHeartRateLimitForEdit(RehabilitationExercise exercise) {
        int currentLimit = exercise.getMaxSafeHeartRateBpm();
        if (currentLimit >= ExerciseSafetyLimits.MIN_HEART_RATE_BPM
                && currentLimit <= ExerciseSafetyLimits.MAX_HEART_RATE_BPM) {
            maxSafeHeartRateInput.setText(Integer.toString(currentLimit));
        } else {
            maxSafeHeartRateInput.setText("");
        }
    }

    /** Saves the heart-rate limit entered in the form to an existing exercise. */
    public void updateExerciseHeartRateLimit(RehabilitationExercise exercise) {
        exercise.setMaxSafeHeartRateBpm(getEnteredMaxSafeHeartRateBpm());
    }

    /** Text to show in the exercise catalog, including its heart-rate limit. */
    public String getExerciseDisplayText(RehabilitationExercise exercise) {
        return exercise.getDisplayText();
    }

    private int getEnteredMaxSafeHeartRateBpm() {
        try {
            return ExerciseSafetyLimits.parseMaxSafeHeartRateBpm(maxSafeHeartRateInput.getText());
        } catch (IllegalArgumentException exception) {
            displayHeartRateErrorMessage();
            throw exception;
        }
    }

    protected void displayHeartRateErrorMessage() {
        JOptionPane.showMessageDialog(
                maxSafeHeartRateInput,
                HEART_RATE_ERROR_MESSAGE,
                "Invalid heart rate",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
