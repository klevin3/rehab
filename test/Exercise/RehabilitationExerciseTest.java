package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RehabilitationExerciseTest {

    @Test
    void recordsDurationInSeconds() {
        var exercise = new RehabilitationExercise(new ExerciseGoal(ExerciseGoal.Type.DURATION, 60));

        assertEquals(ExerciseGoal.Type.DURATION, exercise.getGoal().type());
        assertEquals(60, exercise.getGoal().target());
    }

    @Test
    void recordsTargetRepetitions() {
        var exercise = new RehabilitationExercise(new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12));

        assertEquals(ExerciseGoal.Type.REPETITIONS, exercise.getGoal().type());
        assertEquals(12, exercise.getGoal().target());
    }
}
