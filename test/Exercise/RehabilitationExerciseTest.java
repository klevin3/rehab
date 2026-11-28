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
        RehabilitationExercise exercise = new RehabilitationExercise("Squat");

        assertEquals("Squat", exercise.name());
    }

    @Test
    void nullNameIsRejected() {
        assertThrows(NullPointerException.class, () -> new RehabilitationExercise(null));
    }

    @Test
    void emptyNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RehabilitationExercise(""));
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RehabilitationExercise("   "));
        assertThrows(IllegalArgumentException.class, () -> new RehabilitationExercise("\t\n"));
    }

    @Test
    void surroundingWhitespaceIsStripped() {
        RehabilitationExercise exercise = new RehabilitationExercise("  Leg Press  ");

        assertEquals("Leg Press", exercise.name());
    }

    @Test
    void innerWhitespaceIsPreserved() {
        RehabilitationExercise exercise = new RehabilitationExercise("Leg  Press");

        assertEquals("Leg  Press", exercise.name());
    }

    @Test
    void toStringReturnsName() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat");

        assertEquals("Squat", exercise.toString());
    }
}
