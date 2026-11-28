package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class ExerciseGoalTest {

    @Test
    void acceptsMinimumAndMaximumDurationTargets() {
        assertEquals(1, ExerciseGoal.fromInput(ExerciseGoal.Type.DURATION, "1").target());
        assertEquals(Integer.MAX_VALUE,
                ExerciseGoal.fromInput(ExerciseGoal.Type.DURATION, Integer.toString(Integer.MAX_VALUE)).target());
    }

    @Test
    void acceptsRepetitionTarget() {
        ExerciseGoal goal = ExerciseGoal.fromInput(ExerciseGoal.Type.REPETITIONS, "12");

        assertEquals(ExerciseGoal.Type.REPETITIONS, goal.type());
        assertEquals(12, goal.target());
    }

    @Test
    void rejectsMissingGoalTypeOrTarget() {
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(null, "10"));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(ExerciseGoal.Type.DURATION, null));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(ExerciseGoal.Type.DURATION, "  "));
    }

    @Test
    void rejectsNonNumericOrNonPositiveTargets() {
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(ExerciseGoal.Type.DURATION, "one"));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(ExerciseGoal.Type.DURATION, "0"));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(ExerciseGoal.Type.REPETITIONS, "-2"));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseGoal.fromInput(ExerciseGoal.Type.REPETITIONS, "2147483648"));
    }
}
