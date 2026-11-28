package Session;

import Exercise.RehabilitationExercise;
import java.util.Objects;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionContext {
    private final ClinicalProfileType profileType;
    private final RehabilitationExercise preparedExercise;
    private final TelemetrySource telemetrySource;
    private TelemetrySample latestSample;
    private RehabilitationExercise activeExercise;
    private SessionState state = new IdleState();

    public SessionContext(ClinicalProfileType profileType, long seed) {
        this(profileType, seed, null);
    }

    public SessionContext(
            ClinicalProfileType profileType,
            long seed,
            RehabilitationExercise activeExercise
    ) {
        this.profileType = Objects.requireNonNull(profileType, "profileType");
        this.preparedExercise = activeExercise;
        this.telemetrySource = new PatientTelemetryAdapter(this.profileType, seed);
        this.latestSample = telemetrySource.getCurrentSample();
    }

    public ClinicalProfileType getProfileType() {
        return profileType;
    }

    public RehabilitationExercise getActiveExercise() {
        return activeExercise;
    }

    public RehabilitationExercise getPreparedExercise() {
        return preparedExercise;
    }

    public SessionState getState() {
        return state;
    }

    public boolean isRunning() {
        return state instanceof RunningState;
    }

    /** Transitions the prepared session from idle to running. */
    public void start() {
        if (!(state instanceof IdleState)) {
            throw new IllegalStateException("Only an idle session can be started");
        }
        if (preparedExercise == null) {
            throw new IllegalStateException("A session must have an exercise before it can be started");
        }
        activeExercise = preparedExercise;
        state = new RunningState(activeExercise);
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
