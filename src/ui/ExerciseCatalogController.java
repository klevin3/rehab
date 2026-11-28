package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.ExerciseSafetyLimits;
import Exercise.RehabilitationExercise;

import javax.swing.JLabel;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ExerciseCatalogController {
    private static final String HEART_RATE_ERROR_MESSAGE =
            "Enter a maximum safe heart rate between 1 and 220 BPM.";
    private static final String GOAL_ERROR_MESSAGE =
            "Choose duration or repetitions and enter a positive whole-number target.";
    private static final String INTENSITY_ERROR_MESSAGE =
            "Enter a whole-number target intensity between 0 and 10.";

    private final JTextField maxSafeHeartRateInput = new JTextField(6);
    private final JComboBox<ExerciseGoal.Type> goalTypeInput =
            new JComboBox<>(ExerciseGoal.Type.values());
    private final JTextField goalTargetInput = new JTextField(8);
    private final JTextField targetIntensityInput = new JTextField(4);

    public ExerciseCatalogController() {
        goalTypeInput.setSelectedItem(null);
    }

    /** Input component for choosing a timed or repetition-based exercise goal. */
    public JPanel getExerciseGoalInput() {
        JPanel input = new JPanel();
        input.add(new JLabel("Goal type:"));
        input.add(goalTypeInput);
        input.add(new JLabel("Seconds or repetitions:"));
        input.add(goalTargetInput);
        return input;
    }

    /** Input component for the exercise intensity, from 0 to 10. */
    public JPanel getTargetIntensityInput() {
        JPanel input = new JPanel();
        input.add(new JLabel("Target intensity (0-10):"));
        input.add(targetIntensityInput);
        return input;
    }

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
        int targetIntensity = getEnteredTargetIntensity();
        return new RehabilitationExercise(
                name,
                district,
                goal,
                targetIntensity,
                getEnteredMaxSafeHeartRateBpm()
        );
    }

    /** Creates an exercise from the goal type and target entered in the form. */
    public RehabilitationExercise createExercise(String name, AnatomicalDistrict district) {
        final ExerciseGoal goal;
        try {
            goal = ExerciseGoal.fromInput(
                    (ExerciseGoal.Type) goalTypeInput.getSelectedItem(),
                    goalTargetInput.getText()
            );
        } catch (IllegalArgumentException exception) {
            displayGoalErrorMessage();
            throw exception;
        }
        return createExercise(name, district, goal);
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

    /** Loads the existing intensity into the edit form. */
    public void loadTargetIntensityForEdit(RehabilitationExercise exercise) {
        targetIntensityInput.setText(Integer.toString(exercise.getTargetIntensity()));
    }

    /** Saves the heart-rate limit entered in the form to an existing exercise. */
    public void updateExerciseHeartRateLimit(RehabilitationExercise exercise) {
        exercise.setMaxSafeHeartRateBpm(getEnteredMaxSafeHeartRateBpm());
    }

    /** Saves the intensity entered in the form to an existing exercise. */
    public void updateExerciseIntensity(RehabilitationExercise exercise) {
        exercise.setTargetIntensity(getEnteredTargetIntensity());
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

    private int getEnteredTargetIntensity() {
        try {
            return ExerciseIntensityLimits.parse(targetIntensityInput.getText());
        } catch (IllegalArgumentException exception) {
            displayIntensityErrorMessage();
            throw exception;
        }
    }

    protected void displayGoalErrorMessage() {
        JOptionPane.showMessageDialog(
                goalTargetInput,
                GOAL_ERROR_MESSAGE,
                "Invalid exercise goal",
                JOptionPane.ERROR_MESSAGE
        );
    }

    protected void displayIntensityErrorMessage() {
        JOptionPane.showMessageDialog(
                targetIntensityInput,
                INTENSITY_ERROR_MESSAGE,
                "Invalid exercise intensity",
                JOptionPane.ERROR_MESSAGE
        );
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
