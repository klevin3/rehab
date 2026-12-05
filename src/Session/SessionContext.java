package Session;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionContext {
    private final ClinicalProfileType profileType;
    private final TherapyProtocol preparedProtocol;
    private final List<RehabilitationExercise> preparedExercises;
    private final List<RehabilitationExercise> preparedExercisesView;
    private final RehabilitationExercise preparedExercise;
    private final TelemetrySource telemetrySource;
    private TelemetrySample latestSample;
    private RehabilitationExercise activeExercise;
    private int activeExerciseIndex = -1;
    private ExerciseGoal activeExerciseGoal;
    private long activeExerciseElapsedSeconds;
    private int activeExerciseRepetitions;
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
        this.preparedExercises = new ArrayList<>(preparedExercises);
        this.preparedExercisesView = Collections.unmodifiableList(this.preparedExercises);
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

    /** Returns the active exercise's position in the session, or -1 when there is none. */
    public int getActiveExerciseIndex() {
        return activeExerciseIndex;
    }

    public long getActiveExerciseElapsedSeconds() {
        return activeExerciseElapsedSeconds;
    }

    public OptionalInt getActiveExerciseRemainingSeconds() {
        if (activeExerciseGoal == null || activeExerciseGoal.type() != ExerciseGoal.Type.DURATION) {
            return OptionalInt.empty();
        }
        return OptionalInt.of((int) (activeExerciseGoal.target() - activeExerciseElapsedSeconds));
    }

    public OptionalInt getActiveExerciseRemainingRepetitions() {
        if (activeExerciseGoal == null || activeExerciseGoal.type() != ExerciseGoal.Type.REPETITIONS) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(activeExerciseGoal.target() - activeExerciseRepetitions);
    }

    public RehabilitationExercise getPreparedExercise() {
        return preparedExercise;
    }

    public TherapyProtocol getPreparedProtocol() {
        return preparedProtocol;
    }

    public List<RehabilitationExercise> getPreparedExercises() {
        return preparedExercisesView;
    }

    public SessionState getState() {
        return state;
    }

    public boolean isRunning() {
        return state instanceof RunningState;
    }

    public boolean isPaused() {
        return state instanceof PausedState;
    }

    public boolean isEnded() {
        return state instanceof EndedState;
    }

    /**
     * Whether an exercise may be appended to the future part of this protocol session.
     * The active exercise and exercises preceding it are never candidates for modification.
     */
    public boolean canAddUpcomingExercise() {
        return preparedProtocol != null
                && activeExercise != null
                && (isRunning() || isPaused());
    }

    /** Appends an exercise after all exercises already planned for this protocol session. */
    public boolean addUpcomingExercise(RehabilitationExercise exercise) {
        Objects.requireNonNull(exercise, "exercise");
        if (!canAddUpcomingExercise()) {
            return false;
        }

        preparedExercises.add(exercise);
        return true;
    }

    /** Pauses the active exercise without changing its current progress. */
    public boolean pause() {
        if (!isRunning()) {
            return false;
        }

        state = new PausedState();
        return true;
    }

    /** Resumes a paused exercise without changing its current progress. */
    public boolean resume() {
        if (!isPaused() || activeExercise == null) {
            return false;
        }

        state = new RunningState(activeExercise);
        return true;
    }

    /** Ends an active session and discards the active exercise's progress. */
    public boolean end() {
        if (!isRunning() && !isPaused()) {
            return false;
        }

        activeExercise = null;
        activeExerciseIndex = -1;
        activeExerciseGoal = null;
        activeExerciseElapsedSeconds = 0;
        activeExerciseRepetitions = 0;
        state = new EndedState();
        return true;
    }

    /** Resets a terminal session to idle and clears its active exercise progress. */
    public boolean reset() {
        if (!(state instanceof CompletedState) && !(state instanceof EndedState)) {
            return false;
        }

        activeExercise = null;
        activeExerciseIndex = -1;
        activeExerciseGoal = null;
        activeExerciseElapsedSeconds = 0;
        activeExerciseRepetitions = 0;
        state = new IdleState();
        return true;
    }

    /** Skips the active exercise and starts the next one, if available. */
    public boolean skipActiveExercise() {
        if (!isRunning() || activeExercise == null || activeExerciseIndex < 0) {
            return false;
        }

        int nextIndex = activeExerciseIndex + 1;
        if (nextIndex >= preparedExercises.size()) {
            finishActiveExercise();
            return true;
        }

        activateExercise(nextIndex);
        return true;
    }

    /** Transitions the prepared session from idle to running. */
    public void start() {
        if (!(state instanceof IdleState)) {
            throw new IllegalStateException("Only an idle session can be started");
        }
        if (preparedExercise == null) {
            throw new IllegalStateException("A session must have an exercise before it can be started");
        }
        activateExercise(0);
    }

    private void activateExercise(int index) {
        activeExerciseIndex = index;
        activeExercise = preparedExercises.get(index);
        activeExerciseGoal = activeExercise.getGoal();
        activeExerciseElapsedSeconds = 0;
        activeExerciseRepetitions = 0;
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
        boolean timed = activeExerciseGoal.type() == ExerciseGoal.Type.DURATION;
        int exerciseSeconds = timed
                ? (int) Math.min(deltaSeconds, activeExerciseGoal.target() - activeExerciseElapsedSeconds)
                : deltaSeconds;
        TelemetrySample sample = tick(exerciseSeconds, activeExercise);
        activeExerciseElapsedSeconds += exerciseSeconds;
        if (timed && activeExerciseElapsedSeconds == activeExerciseGoal.target()) {
            finishActiveExercise();
        }
        return sample;
    }

    public void recordRepetition() {
        if (!isRunning() || activeExerciseGoal.type() != ExerciseGoal.Type.REPETITIONS) {
            throw new IllegalStateException("Start a repetition exercise before recording a repetition");
        }
        activeExerciseRepetitions++;
        if (activeExerciseRepetitions == activeExerciseGoal.target()) {
            finishActiveExercise();
        }
    }

    private void finishActiveExercise() {
        int nextIndex = activeExerciseIndex + 1;
        if (nextIndex < preparedExercises.size()) {
            activateExercise(nextIndex);
            return;
        }
        activeExercise = null;
        activeExerciseIndex = -1;
        activeExerciseGoal = null;
        state = new CompletedState();
    }

    /** Advances telemetry for the supplied exercise. */
    public TelemetrySample tick(int deltaSeconds, RehabilitationExercise activeExercise) {
        Objects.requireNonNull(activeExercise, "activeExercise");
        latestSample = telemetrySource.step(deltaSeconds, activeExercise.getTargetIntensity(), false);
        return latestSample;
    }
}
