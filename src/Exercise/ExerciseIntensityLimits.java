package Exercise;

public final class ExerciseIntensityLimits {
    public static final int MIN_INTENSITY = 0;
    public static final int MAX_INTENSITY = 10;

    private ExerciseIntensityLimits() {
    }

    public static void validate(int intensity) {
        if (intensity < MIN_INTENSITY || intensity > MAX_INTENSITY) {
            throw new IllegalArgumentException(
                    "Exercise intensity must be between "
                            + MIN_INTENSITY + " and " + MAX_INTENSITY
            );
        }
    }

    public static int parse(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Exercise intensity is required");
        }

        final int intensity;
        try {
            intensity = Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Exercise intensity must be a whole number", exception);
        }
        validate(intensity);
        return intensity;
    }
}
