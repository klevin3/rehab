package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.ExerciseContraindication;
import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.ExerciseSafetyLimits;
import Exercise.RehabilitationExercise;
import Funcions.exCommands.exCommandExecutor;
import Funcions.exCommands.exCommandInterface;
import Funcions.exCommands.exEditCommand;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;

public class ExerciseCatalogController {
    private final ExerciseCatalog catalog;
    private final Protocols protocols;
    private final ObservableValue<RehabilitationExercise> currentExercise;
    private final exCommandExecutor editExecutor = new exCommandExecutor();

    public ExerciseCatalogController() {
        this(new ExerciseCatalog());
    }

    public ExerciseCatalogController(ExerciseCatalog catalog) {
        this(catalog, new Protocols());
    }

    // the protocols are needed to know whether a catalog exercise is in use
    public ExerciseCatalogController(ExerciseCatalog catalog, Protocols protocols) {
        this(catalog, protocols, new ReadOnlyObjectWrapper<>());
    }

    ExerciseCatalogController(ExerciseCatalog catalog, Protocols protocols,
                              ObservableValue<RehabilitationExercise> currentExercise) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.protocols = Objects.requireNonNull(protocols, "protocols");
        this.currentExercise = Objects.requireNonNull(currentExercise, "currentExercise");
    }

    /** Outcome of a form submission, with an error message when creation fails. */
    public record CreationResult(RehabilitationExercise exercise, String errorMessage) {
        public boolean isSuccess() {
            return exercise != null;
        }
    }

    /** Validates and saves the values submitted by the catalog form. */
    public CreationResult tryCreateExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText
    ) {
        return tryCreateExercise(name, district, goalType, targetText,
                maxSafeHeartRateText, targetIntensityText, Set.of());
    }

    /** Validates and saves the values submitted by the form, including clinical tags. */
    public CreationResult tryCreateExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText,
            Collection<ClinicalTag> clinicalTags
    ) {
        return tryCreateExercise(name, district, goalType, targetText, maxSafeHeartRateText,
                targetIntensityText, clinicalTags, Set.of());
    }

    /** Validates and saves the values submitted by the form, including clinical tags and contraindications. */
    public CreationResult tryCreateExercise(
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText,
            Collection<ClinicalTag> clinicalTags,
            Collection<ExerciseContraindication> contraindications
    ) {
        try {
            FormValues values = readFormValues(district, goalType, targetText, maxSafeHeartRateText, targetIntensityText);
            return new CreationResult(
                    catalog.createExercise(
                            name, district, values.goal(), values.targetIntensity(),
                            values.maxSafeHeartRateBpm(), clinicalTags, contraindications),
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
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText
    ) {
        return tryUpdateExercise(exercise, name, district, goalType, targetText,
                maxSafeHeartRateText, targetIntensityText,
                exercise == null ? Set.of() : exercise.getClinicalTags(),
                exercise == null ? Set.of() : exercise.getContraindications());
    }

    /** Saves the submitted fields and replaces the exercise's clinical tags. */
    public CreationResult tryUpdateExercise(
            RehabilitationExercise exercise,
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText,
            Collection<ClinicalTag> clinicalTags
    ) {
        return tryUpdateExercise(exercise, name, district, goalType, targetText, maxSafeHeartRateText,
                targetIntensityText, clinicalTags,
                exercise == null ? Set.of() : exercise.getContraindications());
    }

    /** Saves the submitted fields, clinical tags, and exercise contraindications. */
    public CreationResult tryUpdateExercise(
            RehabilitationExercise exercise,
            String name,
            AnatomicalDistrict district,
            ExerciseGoal.Type goalType,
            String targetText,
            String maxSafeHeartRateText,
            String targetIntensityText,
            Collection<ClinicalTag> clinicalTags,
            Collection<ExerciseContraindication> contraindications
    ) {
        if (exercise == null) {
            return failure("Select an exercise to edit");
        }
        try {
            FormValues values = readFormValues(district, goalType, targetText, maxSafeHeartRateText, targetIntensityText);
            editExecutor.execute(new exEditCommand(catalog, exercise, name, district, values.goal(),
                    values.targetIntensity(), values.maxSafeHeartRateBpm(), clinicalTags, contraindications));
            return new CreationResult(exercise, null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    ReadOnlyBooleanProperty isUndoStackNotEmptyProperty() {
        return editExecutor.isUndoStackNotEmptyProperty();
    }

    ReadOnlyBooleanProperty isRedoStackNotEmptyProperty() {
        return editExecutor.isRedoStackNotEmptyProperty();
    }

    boolean undoEdit() {
        return !targetsCurrentExercise(editExecutor.nextUndoCommandProperty().get()) && editExecutor.undo();
    }

    boolean redoEdit() {
        return !targetsCurrentExercise(editExecutor.nextRedoCommandProperty().get()) && editExecutor.redo();
    }

    BooleanBinding undoEditBlocked() {
        return editBlocked(editExecutor.nextUndoCommandProperty());
    }

    BooleanBinding redoEditBlocked() {
        return editBlocked(editExecutor.nextRedoCommandProperty());
    }

    private BooleanBinding editBlocked(ObservableValue<exCommandInterface> nextCommand) {
        return Bindings.createBooleanBinding(
                () -> targetsCurrentExercise(nextCommand.getValue()), nextCommand, currentExercise);
    }

    private boolean targetsCurrentExercise(exCommandInterface command) {
        return command != null && command.exercise() == currentExercise.getValue();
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
            editExecutor.removeDeletedInstances(command -> command.exercise() == exercise);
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

    public String getExerciseDisplayText(RehabilitationExercise exercise) {
        return exercise.getDisplayText();
    }

    // Cell values of a catalog row: exercise details followed by its clinical tags.
    public String[] getExerciseRow(RehabilitationExercise exercise) {
        return new String[] {
                exercise.name(),
                formatDistrict(exercise.getAnatomicalDistrict()),
                formatGoal(exercise.getGoal()),
                Integer.toString(exercise.getTargetIntensity()),
                formatHeartRate(exercise.getMaxSafeHeartRateBpm()),
                exercise.getClinicalTags().isEmpty() ? "None" : exercise.getClinicalTagsDisplayText()
        };
    }

    // LOWER_LIMB -> "Lower limb"
    public static String formatDistrict(AnatomicalDistrict district) {
        String text = district.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    // 60 s for a duration, 12 reps for repetitions
    public static String formatGoal(ExerciseGoal goal) {
        return goal.type() == ExerciseGoal.Type.DURATION
                ? goal.target() + " s"
                : goal.target() + " reps";
    }

    // 0 means the limit has not been set
    public static String formatHeartRate(int heartRateBpm) {
        return heartRateBpm == 0 ? "not set" : heartRateBpm + " BPM";
    }

    private CreationResult failure(String message) {
        return new CreationResult(null, message);
    }
}
