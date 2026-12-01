package Session;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionContext {
    private final ClinicalProfileType profileType;
    private final TherapyProtocol preparedProtocol;
    private final List<RehabilitationExercise> preparedExercises;
    private final TelemetrySource telemetrySource;
    private final ReadOnlyObjectWrapper<TelemetrySample> latestSample;
    private RehabilitationExercise activeExercise;
    private final ReadOnlyIntegerWrapper activeExerciseIndex = new ReadOnlyIntegerWrapper(-1);
    private ExerciseGoal activeExerciseGoal;
    private long activeExerciseElapsedSeconds;
    private final ReadOnlyObjectWrapper<SessionStatus> state = new ReadOnlyObjectWrapper<>(SessionStatus.IDLE);

    /** Creates an exercise-free context with a fixed seed for telemetry tests. */
    public SessionContext(ClinicalProfileType profileType, long seed) {
        this(profileType, seed, null, List.of());
    }

    /** Creates a single-exercise session with the selected profile and a generated seed. */
    public SessionContext(ClinicalProfileType profileType, RehabilitationExercise exercise) {
        this(profileType, generateSeed(), exercise);
    }

    /** Creates a single-exercise session with a fixed seed for repeatable telemetry. */
    public SessionContext(
            ClinicalProfileType profileType,
            long seed,
            RehabilitationExercise activeExercise
    ) {
        this(profileType, seed, null,
                activeExercise == null ? List.of() : List.of(activeExercise));
    }

    /** Creates a session with the protocol's profile and exercises and a generated seed. */
    public SessionContext(TherapyProtocol protocol) {
        this(protocol, generateSeed());
    }

    /** Creates a protocol session with a fixed seed for repeatable telemetry. */
    public SessionContext(TherapyProtocol protocol, long seed) {
        this(protocol.getTargetProfile(), seed, protocol, protocol.getExercises());
    }

    /** Initializes the fields and first telemetry sample for every constructor. */
    private SessionContext(
            ClinicalProfileType profileType,
            long seed,
            TherapyProtocol preparedProtocol,
            List<RehabilitationExercise> preparedExercises
    ) {
        this.profileType = Objects.requireNonNull(profileType, "profileType");
        this.preparedProtocol = preparedProtocol;
        this.preparedExercises = preparedExercises;
        this.telemetrySource = new PatientTelemetryAdapter(this.profileType, seed);
        this.latestSample = new ReadOnlyObjectWrapper<>(telemetrySource.getCurrentSample());
    }

    private static long generateSeed() {//seed funcion for telemetryAdapter
        return System.nanoTime();
    }

    public ClinicalProfileType getProfileType() {
        return profileType;
    }

    public RehabilitationExercise getActiveExercise() {
        return activeExercise;
    }

    public int getActiveExerciseIndex() {//return active excercise's position in the session
        return activeExerciseIndex.get();
    }

    public ReadOnlyIntegerProperty activeExerciseIndexProperty() {
        return activeExerciseIndex.getReadOnlyProperty();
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

    public boolean hasActiveRepetitionGoal() {
        return activeExerciseGoal != null && activeExerciseGoal.type() == ExerciseGoal.Type.REPETITIONS;
    }

    public RehabilitationExercise getPreparedExercise() {
        return preparedExercises.isEmpty() ? null : preparedExercises.get(0);
    }

    public TherapyProtocol getPreparedProtocol() {
        return preparedProtocol;
    }

    public List<RehabilitationExercise> getPreparedExercises() {
        return preparedExercises;
    }

    public SessionStatus getState() {
        return state.get();
    }

    public ReadOnlyObjectProperty<SessionStatus> stateProperty() {
        return state.getReadOnlyProperty();
    }

    public boolean isRunning() {
        return getState() == SessionStatus.RUNNING;
    }

    public boolean isPaused() {
        return getState() == SessionStatus.PAUSED;
    }

    public boolean isEnded() {
        return getState() == SessionStatus.ENDED;
    }

    public boolean pause() {//Pause setting
        if (!isRunning()) {
            return false;
        }

        state.set(SessionStatus.PAUSED);
        return true;
    }

    public boolean resume() {//Resume setting
        if (!isPaused() || activeExercise == null) {
            return false;
        }

        state.set(SessionStatus.RUNNING);
        return true;
    }

    public boolean end() {//End setting
        if (!isRunning() && !isPaused()) {
            return false;
        }

        state.set(SessionStatus.ENDED);
        return true;
    }

    public boolean reset() {//reset setting
        if (getState() != SessionStatus.COMPLETED && !isEnded()) {
            return false;
        }

        activeExercise = null;
        activeExerciseGoal = null;
        activeExerciseElapsedSeconds = 0;
        activeExerciseIndex.set(-1);
        state.set(SessionStatus.IDLE);
        return true;
    }

    public boolean skipActiveExercise() {//skipping excercise
        if (!isRunning() || activeExercise == null || getActiveExerciseIndex() < 0) {
            return false;
        }

        int nextIndex = getActiveExerciseIndex() + 1;
        if (nextIndex >= preparedExercises.size()) {
            finishActiveExercise();
            return true;
        }

        activateExercise(nextIndex);
        return true;
    }

    public void start() {//start setting
        if (getState() != SessionStatus.IDLE) {
            throw new IllegalStateException("Only an idle session can be started");
        }
        if (preparedExercises.isEmpty()) {
            throw new IllegalStateException("A session must have an exercise before it can be started");
        }

        state.set(SessionStatus.RUNNING);
        activateExercise(0);
    }

    private void activateExercise(int index) {//sets activeExercise by index
        activeExercise = preparedExercises.get(index);
        activeExerciseGoal = activeExercise.getGoal();
        activeExerciseElapsedSeconds = 0;
        activeExerciseIndex.set(index);
    }

    public TelemetrySample getLatestSample() {
        return latestSample.get();
    }

    public ReadOnlyObjectProperty<TelemetrySample> latestSampleProperty() {
        return latestSample.getReadOnlyProperty();
    }

    public TelemetrySample tickElapsed(int deltaSeconds) {//Updates telemetry and check excercise goal
        if (!isRunning() || activeExercise == null) {
            throw new IllegalStateException("Start the session before advancing telemetry");
        }
        boolean timed = activeExerciseGoal.type() == ExerciseGoal.Type.DURATION;
        int exerciseSeconds = timed
                ? (int) Math.min(deltaSeconds, activeExerciseGoal.target() - activeExerciseElapsedSeconds)
                : deltaSeconds;
        TelemetrySample sample = telemetrySource.step(exerciseSeconds, activeExercise.getTargetIntensity(), false);
        advanceExerciseTime(exerciseSeconds, timed);
        latestSample.set(sample);
        return sample;
    }

    private void advanceExerciseTime(int exerciseSeconds, boolean timed) {//counts elapsed time 
        activeExerciseElapsedSeconds += exerciseSeconds;
        if (timed && activeExerciseElapsedSeconds == activeExerciseGoal.target()) {
            finishActiveExercise();
        }
    }

    private void finishActiveExercise() {//iterate excercises till the end
        int nextIndex = getActiveExerciseIndex() + 1;
        if (nextIndex < preparedExercises.size()) {
            activateExercise(nextIndex);
            return;
        }
        activeExercise = null;
        activeExerciseGoal = null;
        activeExerciseIndex.set(-1);
        state.set(SessionStatus.COMPLETED);
    }
}
