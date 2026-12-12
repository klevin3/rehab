package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class RehabilitationExerciseTest {
    private static final ExerciseGoal TIMED_GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    @Test
    void validNameIsRecorded() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);

        assertEquals("Squat", exercise.name());
    }

    @Test
    void nullNameIsRejected() {
        assertThrows(NullPointerException.class,
                () -> new RehabilitationExercise(null, AnatomicalDistrict.CORE, TIMED_GOAL));
    }

    @Test
    void emptyNameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new RehabilitationExercise("", AnatomicalDistrict.CORE, TIMED_GOAL));
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new RehabilitationExercise("   ", AnatomicalDistrict.CORE, TIMED_GOAL));
        assertThrows(IllegalArgumentException.class,
                () -> new RehabilitationExercise("\t\n", AnatomicalDistrict.CORE, TIMED_GOAL));
    }

    @Test
    void nameMadeOnlyOfPunctuationIsRejectedButSeparatorsAreAllowedWithWords() {
        assertThrows(IllegalArgumentException.class,
                () -> new RehabilitationExercise("!", AnatomicalDistrict.CORE, TIMED_GOAL));

        RehabilitationExercise exercise = new RehabilitationExercise(
                "squat/flessioni", AnatomicalDistrict.CORE, TIMED_GOAL);
        assertEquals("squat/flessioni", exercise.name());
    }

    @Test
    void surroundingWhitespaceIsStripped() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "  Leg Press  ", AnatomicalDistrict.LOWER_LIMB, TIMED_GOAL);

        assertEquals("Leg Press", exercise.name());
    }

    @Test
    void innerWhitespaceIsPreserved() {
        RehabilitationExercise exercise = new RehabilitationExercise(
                "Leg  Press", AnatomicalDistrict.LOWER_LIMB, TIMED_GOAL);

        assertEquals("Leg  Press", exercise.name());
    }

    @Test
    void toStringClearlyShowsWhenNoClinicalTagsAreAssigned() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);

        assertEquals("Squat · Clinical tags / contraindications: None", exercise.toString());
    }

    @Test
    void clinicalTagsAreReadableInExerciseDescriptionsAndLists() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);
        exercise.setClinicalTags(EnumSet.of(ClinicalTag.LOW_IMPACT, ClinicalTag.POST_OP));

        assertEquals("Clinical tags / contraindications: Post-Op, Low-Impact",
                exercise.getClinicalTagsDescription());
        assertEquals("Squat · Clinical tags / contraindications: Post-Op, Low-Impact",
                exercise.getNameWithClinicalTags());
        assertEquals(exercise.getNameWithClinicalTags(), exercise.toString());
        assertEquals("Squat — maximum safe heart rate not set · Clinical tags / contraindications: Post-Op, Low-Impact",
                exercise.getDisplayText());
    }

    @Test
    void recordsDurationInSeconds() {
        var exercise = new RehabilitationExercise("Timed squat", AnatomicalDistrict.LOWER_LIMB, TIMED_GOAL);

        assertEquals(ExerciseGoal.Type.DURATION, exercise.getGoal().type());
        assertEquals(60, exercise.getGoal().target());
    }

    @Test
    void recordsTargetRepetitions() {
        var goal = new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12);
        var exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.LOWER_LIMB, goal);

        assertEquals(ExerciseGoal.Type.REPETITIONS, exercise.getGoal().type());
        assertEquals(12, exercise.getGoal().target());
    }

    @Test
    void nameCanBeEditedAndIsStripped() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);

        exercise.setName("  Deep squat  ");

        assertEquals("Deep squat", exercise.name());
    }

    @Test
    void invalidNameEditIsRejectedAndKeepsTheOldName() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);

        assertThrows(NullPointerException.class, () -> exercise.setName(null));
        assertThrows(IllegalArgumentException.class, () -> exercise.setName(""));
        assertThrows(IllegalArgumentException.class, () -> exercise.setName("   "));
        assertThrows(IllegalArgumentException.class, () -> exercise.setName("!!!"));

        assertEquals("Squat", exercise.name());
    }

    @Test
    void goalCanBeEdited() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);
        ExerciseGoal repetitions = new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12);

        exercise.setGoal(repetitions);

        assertEquals(repetitions, exercise.getGoal());
    }

    @Test
    void nullGoalEditIsRejectedAndKeepsTheOldGoal() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);

        assertThrows(NullPointerException.class, () -> exercise.setGoal(null));

        assertEquals(TIMED_GOAL, exercise.getGoal());
    }

    @Test
    void storesAndReturnsTargetIntensity() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, TIMED_GOAL);

        exercise.setTargetIntensity(7);

        assertEquals(7, exercise.getTargetIntensity());
    }
}
