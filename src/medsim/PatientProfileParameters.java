package medsim;

/** Immutable physiological parameters for one patient profile. */
public record PatientProfileParameters(
        double baselineHeartRateBpm,
        double baselineSpo2Percentage,
        double heartRateRisePerIntensity,
        double heartRateExerciseAdaptationRate,
        double heartRateRecoveryAdaptationRate,
        double spo2DropPerIntensity,
        double spo2ExerciseAdaptationRate,
        double spo2RecoveryAdaptationRate,
        double fatigueIncreasePerIntensityPerSecond,
        double fatigueRecoveryPerSecond,
        double noiseAmplitude
) {
    private static final double MIN_HR_BPM = 40.0;
    private static final double MAX_HR_BPM = 220.0;
    private static final double MIN_SPO2 = 70.0;
    private static final double MAX_SPO2 = 100.0;

    public PatientProfileParameters {
        requireFinite("baselineHeartRateBpm", baselineHeartRateBpm);
        requireFinite("baselineSpo2Percentage", baselineSpo2Percentage);
        requireRange("baselineHeartRateBpm", baselineHeartRateBpm, MIN_HR_BPM, MAX_HR_BPM);
        requireRange("baselineSpo2Percentage", baselineSpo2Percentage, MIN_SPO2, MAX_SPO2);
        requireNonNegative("heartRateRisePerIntensity", heartRateRisePerIntensity);
        requirePositive("heartRateExerciseAdaptationRate", heartRateExerciseAdaptationRate);
        requirePositive("heartRateRecoveryAdaptationRate", heartRateRecoveryAdaptationRate);
        requireNonNegative("spo2DropPerIntensity", spo2DropPerIntensity);
        requirePositive("spo2ExerciseAdaptationRate", spo2ExerciseAdaptationRate);
        requirePositive("spo2RecoveryAdaptationRate", spo2RecoveryAdaptationRate);
        requireNonNegative("fatigueIncreasePerIntensityPerSecond", fatigueIncreasePerIntensityPerSecond);
        requireFinite("fatigueRecoveryPerSecond", fatigueRecoveryPerSecond);
        if (fatigueRecoveryPerSecond > 0) {
            throw new IllegalArgumentException("fatigueRecoveryPerSecond must not be positive");
        }
        requireNonNegative("noiseAmplitude", noiseAmplitude);
    }

    private static void requireFinite(String name, double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
    }

    private static void requireRange(String name, double value, double minimum, double maximum) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(name + " must be between " + minimum + " and " + maximum);
        }
    }

    private static void requirePositive(String name, double value) {
        requireFinite(name, value);
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be greater than zero");
        }
    }

    private static void requireNonNegative(String name, double value) {
        requireFinite(name, value);
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
    }
}
