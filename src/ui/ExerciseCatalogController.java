package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ExerciseSafetyLimits;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;

import java.util.Objects;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class ExerciseCatalogController {
    private static final String HEART_RATE_ERROR_MESSAGE =
            "Enter a maximum safe heart rate between 1 and 220 BPM.";

    private final ExerciseCatalog catalog;
    private final JTextField maxSafeHeartRateInput = new JTextField(6);

    public ExerciseCatalogController() {
        this(new ExerciseCatalog());
    }

    public ExerciseCatalogController(ExerciseCatalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
    }

    // Task 7: outcome of a creation request, with a message for the user when it fails
    public record CreationResult(RehabilitationExercise exercise, String errorMessage) {
        public boolean isSuccess() {
            return exercise != null;
        }
    }

    /** Input component to place in the create/edit exercise form. */
    public JPanel getMaxSafeHeartRateInput() {
        JPanel input = new JPanel();
        input.add(new JLabel("Maximum safe heart rate (BPM):"));
        input.add(maxSafeHeartRateInput);
        return input;
    }

    /** Creates an exercise in the catalog with the heart-rate limit entered in the form. */
    public RehabilitationExercise createExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal goal
    ) {
        return catalog.createExercise(
                name,
                district,
                goal,
                getEnteredMaxSafeHeartRateBpm()
        );
    }

    // Task 7: read the form values, create the exercise and report errors instead of throwing
    public CreationResult tryCreateExercise(String name, AnatomicalDistrict district,
                                            ExerciseGoal.Type goalType, String targetText) {
        if (district == null) {
            return failure("Select an anatomical district");
        }
        if (goalType == null) {
            return failure("Select a goal type (duration or repetitions)");
        }

        int target;
        try {
            target = Integer.parseInt(targetText == null ? "" : targetText.strip());
        } catch (NumberFormatException e) {
            return failure("The goal target must be a whole number");
        }

        int maxSafeHeartRateBpm;
        try {
            maxSafeHeartRateBpm = ExerciseSafetyLimits.parseMaxSafeHeartRateBpm(maxSafeHeartRateInput.getText());
        } catch (IllegalArgumentException e) {
            return failure(e.getMessage());
        }

        try {
            ExerciseGoal goal = new ExerciseGoal(goalType, target);
            // Name, goal and duplicates are validated by the model and the catalog
            return new CreationResult(catalog.createExercise(name, district, goal, maxSafeHeartRateBpm), null);
        } catch (IllegalArgumentException | NullPointerException e) {
            return failure(e.getMessage());
        }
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

    // Task 3: cell values of one catalog row: name, district, goal, intensity, max heart rate
    public String[] getExerciseRow(RehabilitationExercise exercise) {
        return new String[] {
                exercise.name(),
                formatDistrict(exercise.getAnatomicalDistrict()),
                formatGoal(exercise.getGoal()),
                Integer.toString(exercise.getTargetIntensity()),
                formatHeartRate(exercise.getMaxSafeHeartRateBpm())
        };
    }

    // LOWER_LIMB -> "Lower limb"
    private static String formatDistrict(AnatomicalDistrict district) {
        String text = district.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    // 60 s for a duration, 12 reps for repetitions
    private static String formatGoal(ExerciseGoal goal) {
        return goal.type() == ExerciseGoal.Type.DURATION
                ? goal.target() + " s"
                : goal.target() + " reps";
    }

    // 0 means the limit has not been set
    private static String formatHeartRate(int heartRateBpm) {
        return heartRateBpm == 0 ? "not set" : heartRateBpm + " BPM";
    }

    /** Clears the heart-rate field after an exercise has been created. */
    public void clearHeartRateInput() {
        maxSafeHeartRateInput.setText("");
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

    private CreationResult failure(String message) {
        return new CreationResult(null, message);
    }
}
