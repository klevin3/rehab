package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class RehabilitationExerciseTest {

    @Test
    void storesAndReturnsTargetIntensity() {
        RehabilitationExercise exercise = new RehabilitationExercise();

        exercise.setTargetIntensity(7);

        assertEquals(7, exercise.getTargetIntensity());
    }
}
