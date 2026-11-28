package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.ExerciseSafetyLimits;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.JComboBox;
import javax.swing.JLabel;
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

    private final ExerciseCatalog catalog;
    private final Protocols protocols;
    private final JTextField maxSafeHeartRateInput = new JTextField(6);
    private final JComboBox<ExerciseGoal.Type> goalTypeInput =
            new JComboBox<>(ExerciseGoal.Type.values());
    private final JTextField goalTargetInput = new JTextField(8);
    private final JTextField targetIntensityInput = new JTextField(4);

    public ExerciseCatalogController() {
        this(new ExerciseCatalog());
    }

    public ExerciseCatalogController(ExerciseCatalog catalog) {
        this(catalog, new Protocols());
    }

    // the protocols are needed to know whether a catalog exercise is in use
    public ExerciseCatalogController(ExerciseCatalog catalog, Protocols protocols) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.protocols = Objects.requireNonNull(protocols, "protocols");
        goalTypeInput.setSelectedItem(null);
    }

    /** Outcome of a form submission, with an error message when creation fails. */
    public record CreationResult(RehabilitationExercise exercise, String errorMessage) {
        public boolean isSuccess() {
            return exercise != null;
        }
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

    /** Creates a catalog exercise using the values entered in the controller form. */
    public RehabilitationExercise createExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal goal
    ) {
        int targetIntensity = getEnteredTargetIntensity();
        int maxSafeHeartRateBpm = getEnteredMaxSafeHeartRateBpm();
        return catalog.createExercise(name, district, goal, targetIntensity, maxSafeHeartRateBpm);
    }

    /** Creates an exercise using the goal type and target entered in the form. */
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

    /** Reads and validates the UI values without displaying dialogs. */
    public CreationResult tryCreateExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText
    ) {
        return tryCreateExercise(name, district, goalType, targetText,
                maxSafeHeartRateInput.getText(), targetIntensityInput.getText());
    }

    CreationResult tryCreateExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText
    ) {
        try {
            FormValues values = readFormValues(district, goalType, targetText, maxSafeHeartRateText, targetIntensityText);
            return new CreationResult(
                    catalog.createExercise(
                            name, district, values.goal(), values.targetIntensity(), values.maxSafeHeartRateBpm()),
                    null
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * Saves the form values to an existing catalog exercise, without displaying dialogs.
     * On any error the exercise is left unchanged and the result carries the message.
     */
    public CreationResult tryUpdateExercise(
            RehabilitationExercise exercise,
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText
    ) {
        return tryUpdateExercise(exercise, name, district, goalType, targetText,
                maxSafeHeartRateInput.getText(), targetIntensityInput.getText());
    }

    CreationResult tryUpdateExercise(
            RehabilitationExercise exercise,
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText
    ) {
        if (exercise == null) {
            return failure("Select an exercise to edit");
        }
        try {
            FormValues values = readFormValues(district, goalType, targetText, maxSafeHeartRateText, targetIntensityText);
            return new CreationResult(
                    catalog.updateExercise(
                            exercise, name, district, values.goal(),
                            values.targetIntensity(), values.maxSafeHeartRateBpm()),
                    null
            );
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    /**
     * Deletes the given exercise from the catalog, without displaying dialogs.
     * On success the result carries the deleted exercise; otherwise it carries the message.
     */
    public CreationResult tryDeleteExercise(RehabilitationExercise exercise) {
        if (exercise == null) {
            return failure("Select an exercise to delete");
        }
        String blockedReason = getDeleteBlockedReason(exercise);
        if (blockedReason != null) {
            return failure(blockedReason);
        }
        try {
            catalog.deleteExercise(exercise);
            return new CreationResult(exercise, null);
        } catch (IllegalArgumentException exception) {
            return failure(exception.getMessage());
        }
    }

    /** Why the exercise cannot be deleted (it is in a protocol), or null when deleting is allowed. */
    public String getDeleteBlockedReason(RehabilitationExercise exercise) {
        if (exercise == null) {
            return null;
        }
        List<TherapyProtocol> usedIn = protocols.findProtocolsUsing(exercise);
        if (usedIn.isEmpty()) {
            return null;
        }
        String names = usedIn.stream().map(TherapyProtocol::name).collect(Collectors.joining(", "));
        return "\"" + exercise.name() + "\" cannot be deleted: it is used in " + names;
    }

    private record FormValues(ExerciseGoal goal, int targetIntensity, int maxSafeHeartRateBpm) {
    }

    /** Reads the form values shared by create and edit; the exception message is meant for the user. */
    private FormValues readFormValues(
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText
    ) {
        if (district == null) {
            throw new IllegalArgumentException("Select an anatomical district");
        }
        if (goalType == null) {
            throw new IllegalArgumentException("Select a goal type (duration or repetitions)");
        }
        ExerciseGoal goal = ExerciseGoal.fromInput(goalType, targetText);
        int maxSafeHeartRateBpm = ExerciseSafetyLimits.parseMaxSafeHeartRateBpm(maxSafeHeartRateText);
        int targetIntensity = ExerciseIntensityLimits.parse(targetIntensityText);
        return new FormValues(goal, targetIntensity, maxSafeHeartRateBpm);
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

    public String getExerciseDisplayText(RehabilitationExercise exercise) {
        return exercise.getDisplayText();
    }

    // E1-08: cell values of one catalog row: name, district, goal, intensity, max heart rate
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

    public void clearHeartRateInput() {
        maxSafeHeartRateInput.setText("");
    }

    public void clearTargetIntensityInput() {
        targetIntensityInput.setText("");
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

    private CreationResult failure(String message) {
        return new CreationResult(null, message);
    }
}
