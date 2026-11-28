package Exercise;

import java.util.Objects;

/**
 * An exercise target measured in seconds for a duration or in repetitions.
 */
public record ExerciseGoal(Type type, int target) {
    public static final int MIN_TARGET = 1;
    public static final int MAX_TARGET = Integer.MAX_VALUE;

    public ExerciseGoal {
        Objects.requireNonNull(type, "type");
        if (target < MIN_TARGET || target > MAX_TARGET) {
            throw new IllegalArgumentException(
                    "Target must be between " + MIN_TARGET + " and " + MAX_TARGET
                            + " (seconds for duration or repetitions)"
            );
        }
    }

    public static ExerciseGoal fromInput(Type type, String targetInput) {
        if (type == null) {
            throw new IllegalArgumentException("Exercise goal type is required");
        }
        if (targetInput == null || targetInput.isBlank()) {
            throw new IllegalArgumentException("Exercise goal target is required");
        }

        final int parsedTarget;
        try {
            parsedTarget = Integer.parseInt(targetInput.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Exercise goal target must be a whole number", exception);
        }
        return new ExerciseGoal(type, parsedTarget);
    }

    public enum Type {
        DURATION,
        REPETITIONS
    }
}
