package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.ExerciseContraindication;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import javafx.beans.property.SimpleObjectProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExerciseCatalogControllerTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    private ExerciseCatalog catalog;
    private ExerciseCatalogController controller;
    private String heartRateText;
    private String intensityText;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        controller = new ExerciseCatalogController(catalog);
        heartRateText = "130";
        intensityText = "5";
    }

    @Test
    void createsExerciseWithEnteredHeartRateIntensityAndDisplayText() {
        RehabilitationExercise exercise = createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(5, exercise.getTargetIntensity());
        assertEquals(130, exercise.getMaxSafeHeartRateBpm());
        assertEquals("Squat — maximum safe heart rate: 130 BPM · Clinical tags / contraindications: None",
                controller.getExerciseDisplayText(exercise));
        assertSame(exercise, catalog.getExercises().get(0));
    }

    @Test
    void createsExerciseWithSelectedClinicalTags() {
        var result = controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS,
                "12", heartRateText, intensityText,
                EnumSet.of(ClinicalTag.LOW_IMPACT, ClinicalTag.SEATED_ONLY));

        assertTrue(result.isSuccess(), result.errorMessage());
        assertEquals(Set.of(ClinicalTag.LOW_IMPACT, ClinicalTag.SEATED_ONLY), result.exercise().getClinicalTags());
        assertEquals(result.exercise().getClinicalTags(), catalog.getExercises().get(0).getClinicalTags());
    }

    @Test
    void updatesClinicalTagsAndRejectsDuplicateOrNullTagsWithoutChangingExistingTags() {
        var created = controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS,
                "12", heartRateText, intensityText, Set.of(ClinicalTag.CARDIO_SAFE));
        RehabilitationExercise exercise = created.exercise();

        var updated = controller.tryUpdateExercise(
                exercise, "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS,
                "12", heartRateText, intensityText,
                EnumSet.of(ClinicalTag.POST_OP, ClinicalTag.LOW_IMPACT));
        assertTrue(updated.isSuccess(), updated.errorMessage());
        assertEquals(Set.of(ClinicalTag.POST_OP, ClinicalTag.LOW_IMPACT), exercise.getClinicalTags());

        var duplicate = controller.tryUpdateExercise(
                exercise, "Renamed squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.REPETITIONS,
                "15", heartRateText, intensityText,
                Arrays.asList(ClinicalTag.CARDIO_SAFE, ClinicalTag.CARDIO_SAFE));
        assertFalse(duplicate.isSuccess());
        assertEquals("Squat", exercise.name());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, exercise.getAnatomicalDistrict());
        assertEquals(12, exercise.getGoal().target());
        assertEquals(Set.of(ClinicalTag.POST_OP, ClinicalTag.LOW_IMPACT), exercise.getClinicalTags());

        var nullTag = controller.tryUpdateExercise(
                exercise, "Renamed squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.REPETITIONS,
                "15", heartRateText, intensityText,
                Arrays.asList(ClinicalTag.CARDIO_SAFE, null));
        assertFalse(nullTag.isSuccess());
        assertEquals(Set.of(ClinicalTag.POST_OP, ClinicalTag.LOW_IMPACT), exercise.getClinicalTags());
    }

    @Test
    void undoAndRedoRestoreExerciseFieldsTagsAndContraindications() {
        var originalTags = Set.of(ClinicalTag.LOW_IMPACT);
        var originalContraindications = Set.of(ExerciseContraindication.FALL_RISK);
        var editedTags = Set.of(ClinicalTag.SEATED_ONLY);
        var editedContraindications = Set.of(ExerciseContraindication.CARDIAC_CONDITION);
        var editedGoal = new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12);

        var created = controller.tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL.type(), "60", "130", "5",
                originalTags, originalContraindications);
        assertTrue(created.isSuccess(), created.errorMessage());
        var exercise = created.exercise();

        var updated = controller.tryUpdateExercise(
                exercise, "Seated extension", AnatomicalDistrict.LOWER_LIMB, editedGoal.type(), "12", "140", "8",
                editedTags, editedContraindications);
        assertTrue(updated.isSuccess(), updated.errorMessage());
        assertEquals(editedTags, exercise.getClinicalTags());
        assertEquals(editedContraindications, exercise.getContraindications());

        assertTrue(controller.undoEdit());
        assertEquals("Squat", exercise.name());
        assertEquals(GOAL, exercise.getGoal());
        assertEquals(130, exercise.getMaxSafeHeartRateBpm());
        assertEquals(5, exercise.getTargetIntensity());
        assertEquals(originalTags, exercise.getClinicalTags());
        assertEquals(originalContraindications, exercise.getContraindications());

        assertTrue(controller.redoEdit());
        assertEquals("Seated extension", exercise.name());
        assertEquals(editedGoal, exercise.getGoal());
        assertEquals(140, exercise.getMaxSafeHeartRateBpm());
        assertEquals(8, exercise.getTargetIntensity());
        assertEquals(editedTags, exercise.getClinicalTags());
        assertEquals(editedContraindications, exercise.getContraindications());
    }

    @Test
    void blocksUndoAndRedoWhenTheNextEditTargetsTheCurrentExercise() {
        var currentExercise = new SimpleObjectProperty<RehabilitationExercise>();
        controller = new ExerciseCatalogController(catalog, new Protocols(), currentExercise);
        var first = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var second = createExercise("Stretch", AnatomicalDistrict.LOWER_LIMB, GOAL);
        var undoBlocked = controller.undoEditBlocked();
        var redoBlocked = controller.redoEditBlocked();

        assertTrue(tryUpdateExercise(first, "Slow squat", AnatomicalDistrict.LOWER_LIMB,
                GOAL.type(), "60").isSuccess());
        assertTrue(tryUpdateExercise(second, "Slow stretch", AnatomicalDistrict.LOWER_LIMB,
                GOAL.type(), "60").isSuccess());
        currentExercise.set(first);
        assertFalse(undoBlocked.get());
        assertTrue(controller.undoEdit());
        assertTrue(controller.isUndoStackNotEmptyProperty().get());
        assertTrue(undoBlocked.get());
        assertFalse(controller.undoEdit());
        assertEquals("Slow squat", first.name());

        currentExercise.set(second);
        assertTrue(redoBlocked.get());
        assertFalse(controller.redoEdit());
        assertEquals("Stretch", second.name());
        currentExercise.set(null);
        assertFalse(redoBlocked.get());
        assertTrue(controller.redoEdit());
    }

    @Test
    void createsTimedAndRepetitionGoalsFromFormInput() {
        RehabilitationExercise timed = tryCreateExercise(
                "Walk", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60").exercise();
        assertEquals(ExerciseGoal.Type.DURATION, timed.getGoal().type());
        assertEquals(60, timed.getGoal().target());

        RehabilitationExercise repetitions = tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.REPETITIONS, "12").exercise();
        assertEquals(ExerciseGoal.Type.REPETITIONS, repetitions.getGoal().type());
        assertEquals(12, repetitions.getGoal().target());
    }

    @Test
    void updatesHeartRateAndIntensityFromSubmittedFormValues() {
        RehabilitationExercise exercise = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        heartRateText = "140";
        intensityText = "8";

        var result = tryUpdateExercise(
                exercise, "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.DURATION, "60");

        assertTrue(result.isSuccess());
        assertEquals(140, exercise.getMaxSafeHeartRateBpm());
        assertEquals(8, exercise.getTargetIntensity());
        assertEquals("140 BPM", controller.getExerciseRow(exercise)[4]);
        assertEquals("8", controller.getExerciseRow(exercise)[3]);
    }

    @Test
    void createExerciseAddsToCatalog() {
        RehabilitationExercise exercise = createExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(1, catalog.getExercises().size());
        assertSame(exercise, catalog.getExercises().get(0));
    }

    @Test
    void createExerciseRejectsDuplicateNameAndKeepsCatalogUnchanged() {
        createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertFailure(tryCreateExercise("squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void validFormCreatesExerciseWithIntensity() {
        var result = tryCreateExercise(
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
        var result = tryCreateExercise(
                "Plank", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, " 45 ");

        assertTrue(result.isSuccess());
        assertEquals(45, result.exercise().getGoal().target());
    }

    @Test
    void missingDistrictOrGoalTypeReturnsMessage() {
        assertFailure(tryCreateExercise("Squat", null, ExerciseGoal.Type.DURATION, "60"));
        assertFailure(tryCreateExercise("Squat", AnatomicalDistrict.CORE, null, "60"));
    }

    @Test
    void missingOrInvalidGoalTargetReturnsMessage() {
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "abc"));
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, ""));
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, null));
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "0"));
        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void blankOrDuplicateNameReturnsMessage() {
        assertFailure(tryCreateExercise(
                "   ", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
        tryCreateExercise("Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");
        assertFailure(tryCreateExercise(
                "squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void invalidHeartRateOrIntensityReturnsMessageWithoutAddingExercise() {
        heartRateText = "";
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        heartRateText = "221";
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        heartRateText = "130";
        intensityText = "11";
        assertFailure(tryCreateExercise(
                "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60"));

        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void invalidGoalOrIntensityReturnsFieldMessageAndBlocksCreateOrUpdate() {
        var invalidGoal = tryCreateExercise("Walk", AnatomicalDistrict.CARDIO, null, "60");
        assertFalse(invalidGoal.isSuccess());
        assertTrue(invalidGoal.errorMessage().contains("goal type"));

        intensityText = "11";
        var invalidIntensity = tryCreateExercise("Walk", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");
        assertFalse(invalidIntensity.isSuccess());
        assertTrue(invalidIntensity.errorMessage().contains("intensity"));

        intensityText = "5";
        RehabilitationExercise existing = createExercise("Walk", AnatomicalDistrict.CARDIO, GOAL);
        intensityText = "";
        var invalidUpdate = tryUpdateExercise(existing, "Walk", AnatomicalDistrict.CARDIO,
                ExerciseGoal.Type.DURATION, "60");
        assertFalse(invalidUpdate.isSuccess());
        assertTrue(invalidUpdate.errorMessage().contains("intensity"));
        assertEquals(5, existing.getTargetIntensity());
    }

    @Test
    void updateSavesTheFormValuesToTheExercise() {
        RehabilitationExercise squat = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        heartRateText = "150";
        intensityText = "8";

        var result = tryUpdateExercise(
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
        var result = tryUpdateExercise(
                null, "Squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");

        assertFalse(result.isSuccess());
        assertEquals("Select an exercise to edit", result.errorMessage());
    }

    @Test
    void updateCanKeepTheExerciseOwnName() {
        RehabilitationExercise squat = createExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        var result = tryUpdateExercise(
                squat, "Squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "90");

        assertTrue(result.isSuccess());
        assertEquals(90, squat.getGoal().target());
    }

    @Test
    void updateWithInvalidValuesReturnsMessageAndChangesNothing() {
        createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        RehabilitationExercise squat = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertUpdateFails(squat, "plank", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");
        assertUpdateFails(squat, "   ", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");
        assertUpdateFails(squat, "Deep squat", null, ExerciseGoal.Type.DURATION, "60");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, null, "60");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "abc");
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "0");

        heartRateText = "221";
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");

        heartRateText = "130";
        intensityText = "11";
        assertUpdateFails(squat, "Deep squat", AnatomicalDistrict.CARDIO, ExerciseGoal.Type.DURATION, "60");

    }

    private void assertUpdateFails(RehabilitationExercise exercise, String name, AnatomicalDistrict district,
                                   ExerciseGoal.Type goalType, String targetText) {
        var result = tryUpdateExercise(exercise, name, district, goalType, targetText);

        assertFalse(result.isSuccess());
        assertNotNull(result.errorMessage());
        assertFalse(result.errorMessage().isBlank());
        assertEquals("Squat", exercise.name());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, exercise.getAnatomicalDistrict());
        assertEquals(GOAL, exercise.getGoal());
    }

    @Test
    void deleteRemovesTheExerciseFromTheCatalog() {
        createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        RehabilitationExercise squat = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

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

        var created = tryCreateExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, ExerciseGoal.Type.DURATION, "60");
        assertEquals(1, notifications[0]);

        tryUpdateExercise(
                created.exercise(), "Deep squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "90");
        assertEquals(2, notifications[0]);

        controller.tryDeleteExercise(created.exercise());
        assertEquals(3, notifications[0]);
    }

    @Test
    void failedOperationsDoneThroughTheControllerDoNotNotifyObservers() {
        RehabilitationExercise squat = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        int[] notifications = {0};
        catalog.addChangeListener(() -> notifications[0]++);

        tryCreateExercise("squat", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");
        tryUpdateExercise(squat, "   ", AnatomicalDistrict.CORE, ExerciseGoal.Type.DURATION, "60");
        controller.tryDeleteExercise(null);

        assertEquals(0, notifications[0]);
    }

    @Test
    void deleteWithoutASelectedExerciseReturnsMessage() {
        createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        var result = controller.tryDeleteExercise(null);

        assertFalse(result.isSuccess());
        assertEquals("Select an exercise to delete", result.errorMessage());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void deleteOfAnExerciseOutsideTheCatalogReturnsMessage() {
        createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        RehabilitationExercise outsider = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        var result = controller.tryDeleteExercise(outsider);

        assertFalse(result.isSuccess());
        assertFalse(result.errorMessage().isBlank());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void deletingTheSameExerciseTwiceReturnsMessage() {
        RehabilitationExercise squat = createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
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
                new String[] {"Squat", "Lower limb", "60 s", "7", "130 BPM", "None"},
                controller.getExerciseRow(exercise));
    }

    @Test
    void rowClearlyShowsAssignedClinicalTags() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 7, 130);
        exercise.setClinicalTags(EnumSet.of(ClinicalTag.POST_OP, ClinicalTag.LOW_IMPACT));

        assertEquals("Squat", controller.getExerciseRow(exercise)[0]);
        assertEquals("Post-Op, Low-Impact", controller.getExerciseRow(exercise)[5]);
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

    private RehabilitationExercise createExercise(String name, AnatomicalDistrict district, ExerciseGoal goal) {
        var result = tryCreateExercise(name, district, goal.type(), Integer.toString(goal.target()));
        assertTrue(result.isSuccess(), result.errorMessage());
        return result.exercise();
    }

    private ExerciseCatalogController.CreationResult tryCreateExercise(
            String name, AnatomicalDistrict district, ExerciseGoal.Type goalType, String target) {
        return controller.tryCreateExercise(name, district, goalType, target, heartRateText, intensityText);
    }

    private ExerciseCatalogController.CreationResult tryUpdateExercise(
            RehabilitationExercise exercise, String name, AnatomicalDistrict district, ExerciseGoal.Type goalType,
            String target) {
        return controller.tryUpdateExercise(exercise, name, district, goalType, target, heartRateText, intensityText);
    }
}
