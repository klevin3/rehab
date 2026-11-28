package Exercise;

import java.util.Objects;

/**
 * An exercise target measured in seconds for a duration or in repetitions.
 */
public record ExerciseGoal(Type type, int target) {

    public ExerciseGoal {
        Objects.requireNonNull(type, "type");
        if (target <= 0) {
            throw new IllegalArgumentException("Target must be greater than zero");
        }
    }

    public enum Type {
        DURATION,
        REPETITIONS
    }
}
