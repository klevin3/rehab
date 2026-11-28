package Exercise;

public final class ExerciseSafetyLimits {
    public static final int MIN_HEART_RATE_BPM = 1;
    public static final int MAX_HEART_RATE_BPM = 220;

    private ExerciseSafetyLimits() {
    }

    public static void validateMaxSafeHeartRateBpm(int heartRateBpm) {
        if (heartRateBpm < MIN_HEART_RATE_BPM || heartRateBpm > MAX_HEART_RATE_BPM) {
            throw new IllegalArgumentException(
                    "Maximum safe heart rate must be between "
                            + MIN_HEART_RATE_BPM + " and " + MAX_HEART_RATE_BPM + " BPM"
            );
        }
    }

    public static int parseMaxSafeHeartRateBpm(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Maximum safe heart rate is required");
        }

        final int heartRateBpm;
        try {
            heartRateBpm = Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Maximum safe heart rate must be a whole number", exception);
        }
        validateMaxSafeHeartRateBpm(heartRateBpm);
        return heartRateBpm;
    }
}
