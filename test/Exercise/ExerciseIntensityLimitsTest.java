package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class ExerciseIntensityLimitsTest {

    @Test
    void acceptsBothIntensityLimits() {
        assertEquals(0, ExerciseIntensityLimits.parse("0"));
        assertEquals(10, ExerciseIntensityLimits.parse("10"));
    }

    @Test
    void rejectsIntensityOutsideRange() {
        assertThrows(IllegalArgumentException.class, () -> ExerciseIntensityLimits.parse("-1"));
        assertThrows(IllegalArgumentException.class, () -> ExerciseIntensityLimits.parse("11"));
    }

    @Test
    void rejectsMissingAndNonNumericIntensity() {
        assertThrows(IllegalArgumentException.class, () -> ExerciseIntensityLimits.parse(null));
        assertThrows(IllegalArgumentException.class, () -> ExerciseIntensityLimits.parse(""));
        assertThrows(IllegalArgumentException.class, () -> ExerciseIntensityLimits.parse("hard"));
    }
}
