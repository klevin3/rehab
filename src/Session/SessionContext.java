package Session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.List;
import java.util.Objects;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionContext {
    private final ClinicalProfileType profileType;
    private final TherapyProtocol preparedProtocol;
    private final List<RehabilitationExercise> preparedExercises;
    private final RehabilitationExercise preparedExercise;
    private final TelemetrySource telemetrySource;
    private TelemetrySample latestSample;
    private RehabilitationExercise activeExercise;
    private SessionState state = new IdleState();

    public SessionContext(ClinicalProfileType profileType, long seed) {
        this(profileType, seed, null, List.of());
    }

    public SessionContext(
            ClinicalProfileType profileType,
            long seed,
            RehabilitationExercise activeExercise
    ) {
        this(profileType, seed, null,
                activeExercise == null ? List.of() : List.of(activeExercise));
    }

    public SessionContext(TherapyProtocol protocol, long seed) {
        this(requireProtocolProfile(protocol), seed, protocol, requireProtocolExercises(protocol));
    }

    private SessionContext(
            ClinicalProfileType profileType,
            long seed,
            TherapyProtocol preparedProtocol,
            List<RehabilitationExercise> preparedExercises
    ) {
        this.profileType = Objects.requireNonNull(profileType, "profileType");
        this.preparedProtocol = preparedProtocol;
        this.preparedExercises = List.copyOf(preparedExercises);
        this.preparedExercise = this.preparedExercises.isEmpty() ? null : this.preparedExercises.get(0);
        this.telemetrySource = new PatientTelemetryAdapter(this.profileType, seed);
        this.latestSample = telemetrySource.getCurrentSample();
    }

    private static ClinicalProfileType requireProtocolProfile(TherapyProtocol protocol) {
        Objects.requireNonNull(protocol, "protocol");
        return Objects.requireNonNull(protocol.getTargetProfile(), "Protocol target profile is required");
    }

    private static List<RehabilitationExercise> requireProtocolExercises(TherapyProtocol protocol) {
        Objects.requireNonNull(protocol, "protocol");
        if (!protocol.hasExercises()) {
            throw new IllegalArgumentException("A protocol must contain at least one exercise");
        }
        return protocol.getExercises();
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

    public TherapyProtocol getPreparedProtocol() {
        return preparedProtocol;
    }

    public List<RehabilitationExercise> getPreparedExercises() {
        return preparedExercises;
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

    /** Advances telemetry using the exercise currently active in this session. */
    public TelemetrySample tick(int deltaSeconds) {
        if (!isRunning() || activeExercise == null) {
            throw new IllegalStateException("Start the session before advancing telemetry");
        }
        return tick(deltaSeconds, activeExercise);
    }

    /** Advances telemetry for one tick of the active exercise. */
    public TelemetrySample tick(int deltaSeconds, RehabilitationExercise activeExercise) {
        Objects.requireNonNull(activeExercise, "activeExercise");
        latestSample = telemetrySource.step(deltaSeconds, activeExercise.getTargetIntensity(), false);
        return latestSample;
    }
}
