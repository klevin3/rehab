package medsim;

/** Supplies profile-specific response parameters to the shared telemetry calculation. */
public interface PatientProfileStrategy {
    ClinicalProfileType type();

    PatientProfileParameters parameters();

    /** Calculates only the profile-specific targets and rates; the simulator applies the common dynamics. */
    default TelemetryResponse responseFor(double baselineHr, double baselineSpo2,
                                          int effectiveIntensity, boolean isResting) {
        PatientProfileParameters values = parameters();
        return new TelemetryResponse(
                baselineHr + effectiveIntensity * values.heartRateRisePerIntensity(),
                isResting ? values.heartRateRecoveryAdaptationRate()
                        : values.heartRateExerciseAdaptationRate(),
                baselineSpo2 - effectiveIntensity * values.spo2DropPerIntensity(),
                isResting ? values.spo2RecoveryAdaptationRate() : values.spo2ExerciseAdaptationRate(),
                isResting ? values.fatigueRecoveryPerSecond()
                        : effectiveIntensity * values.fatigueIncreasePerIntensityPerSecond(),
                values.noiseAmplitude()
        );
    }

    record TelemetryResponse(
            double targetHeartRateBpm,
            double heartRateAdaptationRate,
            double targetSpo2Percentage,
            double spo2AdaptationRate,
            double fatigueRatePerSecond,
            double noiseAmplitude
    ) {}
}
