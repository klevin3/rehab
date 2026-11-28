package Exercise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class ExerciseSafetyLimitsTest {

    @Test
    void acceptsHeartRateAtBothLimits() {
        assertEquals(1, ExerciseSafetyLimits.parseMaxSafeHeartRateBpm("1"));
        assertEquals(220, ExerciseSafetyLimits.parseMaxSafeHeartRateBpm("220"));
    }

    @Test
    void rejectsValuesOutsideAllowedRange() {
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseSafetyLimits.validateMaxSafeHeartRateBpm(0));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseSafetyLimits.validateMaxSafeHeartRateBpm(-1));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseSafetyLimits.validateMaxSafeHeartRateBpm(221));
    }

    @Test
    void rejectsMissingAndNonNumericInput() {
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseSafetyLimits.parseMaxSafeHeartRateBpm(""));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseSafetyLimits.parseMaxSafeHeartRateBpm("   "));
        assertThrows(IllegalArgumentException.class,
                () -> ExerciseSafetyLimits.parseMaxSafeHeartRateBpm("fast"));
    }
}
