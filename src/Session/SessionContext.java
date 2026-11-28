package Session;

import Exercise.RehabilitationExercise;
import java.util.Objects;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionContext {
    private final TelemetrySource telemetrySource;
    private TelemetrySample latestSample;

    public SessionContext(ClinicalProfileType profileType, long seed) {
        this.telemetrySource = new PatientTelemetryAdapter(profileType, seed);
        this.latestSample = telemetrySource.getCurrentSample();
    }

    public TelemetrySample getLatestSample() {
        return latestSample;
    }

    /** Advances telemetry for one tick of the active exercise. */
    public TelemetrySample tick(int deltaSeconds, RehabilitationExercise activeExercise) {
        Objects.requireNonNull(activeExercise, "activeExercise");
        latestSample = telemetrySource.step(deltaSeconds, activeExercise.getTargetIntensity(), false);
        return latestSample;
    }
}
