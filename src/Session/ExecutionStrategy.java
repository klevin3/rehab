package Session;

import medsim.TelemetrySample;

public interface ExecutionStrategy {
    default void checkTreshold(TelemetrySample sample, int maxSafeHeartRateBpm) {
    }

    default void resetExerciseThreshold() {
    }
}
