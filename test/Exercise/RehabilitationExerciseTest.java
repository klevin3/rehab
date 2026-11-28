package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * E1-01 - Record the exercise name.
 */
class RehabilitationExerciseTest {

    @Test
    void validNameIsRecorded() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE);

        assertEquals("Squat", exercise.name());
    }

    @Test
    void nullNameIsRejected() {
        assertThrows(NullPointerException.class, () -> new RehabilitationExercise(null, AnatomicalDistrict.CORE));
    }

    @Test
    void emptyNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RehabilitationExercise("", AnatomicalDistrict.CORE));
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RehabilitationExercise("   ", AnatomicalDistrict.CORE));
        assertThrows(IllegalArgumentException.class, () -> new RehabilitationExercise("\t\n", AnatomicalDistrict.CORE));
    }

    @Test
    void surroundingWhitespaceIsStripped() {
        RehabilitationExercise exercise = new RehabilitationExercise("  Leg Press  ", AnatomicalDistrict.LOWER_LIMB);

        assertEquals("Leg Press", exercise.name());
    }

    @Test
    void innerWhitespaceIsPreserved() {
        RehabilitationExercise exercise = new RehabilitationExercise("Leg  Press", AnatomicalDistrict.LOWER_LIMB);

        assertEquals("Leg  Press", exercise.name());
    }

    @Test
    void toStringReturnsName() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE);

        assertEquals("Squat", exercise.toString());
    }
}
