package ui.session;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Organization.TherapyModule;
import Protocol.ProtocolComponent;
import Session.PatientTelemetryAdapter;
import Session.SafetyChecker;
import Session.TelemetrySource;
import Session.strategy.circuitStrategy;
import Session.strategy.interfaceStrategy;
import Session.strategy.sequentialStrategy;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Consumer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.util.Duration;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

final class RunningState extends SessionState {
    // Captures the current exercise, its position, and its timing for the monitor.
    record ExerciseProgress(RehabilitationExercise exercise, int index, long elapsedSeconds,
                            OptionalInt remainingSeconds, boolean repetitionGoal, int restSeconds,
                            OptionalInt adjustedDuration, OptionalInt adjustedIntensity,
                            int completedCycles, int totalCycles) {
        static final ExerciseProgress EMPTY = new ExerciseProgress(null, -1, 0, OptionalInt.empty(),
                false, 0, OptionalInt.empty(), OptionalInt.empty(), 0, 0);
    }

    private final IdleState idleState;
    private final ClinicalProfileType profile;
    private final TherapyProtocol protocol;
    private final ObservableList<RehabilitationExercise> exercises;
    private final TelemetrySource telemetrySource;
    private final interfaceStrategy strategy;
    private final int totalCycles;
    private final ReadOnlyObjectWrapper<ExerciseProgress> exerciseProgress;
    private final ReadOnlyObjectWrapper<TelemetrySample> telemetrySample;
    private Timeline fxTimer;
    private int index;
    private RehabilitationExercise exercise;
    private ExerciseGoal goal;
    private int prescribedIntensity;
    private long elapsedSeconds;
    private boolean heartRateBreachConfirmed;
    private boolean painBreachConfirmed;

    // Creates a run with a generated seed for the telemetry simulation.
    RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                 List<RehabilitationExercise> exercises) {
        this(idleState, profile, protocol, exercises, generateSeed());
    }

    RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                 List<RehabilitationExercise> exercises, interfaceStrategy strategy) {
        this(idleState, profile, protocol, exercises, new PatientTelemetryAdapter(profile, generateSeed()), strategy);
    }

    // Initializes seeded telemetry and publishes the first exercise and sample.
    RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                 List<RehabilitationExercise> exercises, long seed) {
        this(idleState, profile, protocol, exercises, new PatientTelemetryAdapter(profile, seed));
    }

    // Initializes a run with an explicit telemetry source, including deterministic test sources.
    RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                 List<RehabilitationExercise> exercises, TelemetrySource telemetrySource) {
        this(idleState, profile, protocol, exercises, telemetrySource, new sequentialStrategy());
    }

    private RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                         List<RehabilitationExercise> exercises, TelemetrySource telemetrySource,
                         interfaceStrategy strategy) {
        this.idleState = idleState;
        this.profile = Objects.requireNonNull(profile, "profileType");
        this.protocol = protocol;
        // The run owns its working list; future additions and removals are also persisted to the protocol.
        this.exercises = FXCollections.observableArrayList(exercises);
        this.telemetrySource = Objects.requireNonNull(telemetrySource, "telemetrySource");
        this.strategy = Objects.requireNonNull(strategy, "strategy");
        totalCycles = strategy instanceof circuitStrategy ? strategy.getLoop() + 1 : 0;
        strategy.resetTrigger();
        activateExercise(0);
        exerciseProgress = new ReadOnlyObjectWrapper<>(progress());
        telemetrySample = new ReadOnlyObjectWrapper<>(telemetrySource.getCurrentSample());
    }

    // Uses the current monotonic clock reading to seed telemetry.
    private static long generateSeed() {
        return System.nanoTime();
    }

    // Returns the idle state so New Session restores the same setup.
    IdleState idleState() {
        return idleState;
    }

    // Returns the patient profile used by the run.
    ClinicalProfileType profile() {
        return profile;
    }

    // Returns the selected protocol, or null for a single-exercise run.
    TherapyProtocol protocol() {
        return protocol;
    }

    String strategyColumnLabel() {
        return strategy.columnLabel();
    }

    // Returns the exercise sequence in run order.
    ObservableList<RehabilitationExercise> exercises() {
        return exercises;
    }

    // Reports whether this run still has an exercise that can be resumed.
    boolean hasActiveExercise() {
        return exercise != null && index >= 0;
    }

    /** Returns the top-level module containing the current exercise, if any. */
    TherapyModule activeModule() {
        if (protocol == null || exercise == null || index < 0) {
            return null;
        }
        int offset = 0;
        for (ProtocolComponent component : protocol.getComponents()) {
            int count = component.getExercises().size();
            if (index >= offset && index < offset + count) {
                return component instanceof TherapyModule module ? module : null;
            }
            offset += count;
        }
        return null;
    }

    // A clinician-confirmed breach remains acknowledged until its reading returns within limits.
    void acknowledgeSafetyBreach(SafetyPausedState.Reason reason) {
        switch (reason) {
            case HEART_RATE_LIMIT_EXCEEDED -> heartRateBreachConfirmed = true;
            case PAIN_SCORE_LIMIT_EXCEEDED -> painBreachConfirmed = true;
            default -> { }
        }
    }

    // Allows edits only while a protocol still has an active exercise.
    @Override
    boolean canAddUpcomingExercise() {
        return protocol != null && exercise != null && index >= 0;
    }

    // Appends after the already planned future exercises, preserving the active index and order.
    @Override
    boolean addUpcomingExercise(RehabilitationExercise upcomingExercise) {
        Objects.requireNonNull(upcomingExercise, "upcomingExercise");
        if (!canAddUpcomingExercise()) {
            return false;
        }
        // Persist the in-session change so the protocol editor shows it after the run ends.
        protocol.addExercise(upcomingExercise);
        exercises.add(upcomingExercise);
        return true;
    }

    /**
     * Checks a removal request without changing the plan. The zero-based index identifies the
     * requested position in this run's current sequence, and the exercise must still be the same
     * object at that position. Only indexes after the active exercise are eligible.
     */
    @Override
    boolean canRemoveUpcomingExercise(int index, RehabilitationExercise expectedExercise) {
        return expectedExercise != null
                && canAddUpcomingExercise()
                && index > this.index
                && index < exercises.size()
                && exercises.get(index) == expectedExercise
                && index < protocol.getExercises().size()
                && protocol.getExercises().get(index) == expectedExercise;
    }

    // Removes only a still-matching future occurrence from both the run and its source protocol.
    @Override
    boolean removeUpcomingExercise(int index, RehabilitationExercise expectedExercise) {
        if (!canRemoveUpcomingExercise(index, expectedExercise)) {
            return false;
        }

        // Recheck both positions immediately before changing either list.
        if (exercises.get(index) != expectedExercise
                || protocol.getExercises().get(index) != expectedExercise) {
            return false;
        }
        RehabilitationExercise removedFromProtocol = protocol.removeExerciseAt(index);
        if (removedFromProtocol != expectedExercise) {
            return false;
        }
        RehabilitationExercise removedFromRun = exercises.remove(index);
        return removedFromRun == expectedExercise;
    }

    // Exposes exercise progress for the monitor to observe or bind to.
    ReadOnlyObjectProperty<ExerciseProgress> exerciseProgressProperty() {
        return exerciseProgress.getReadOnlyProperty();
    }

    // Exposes the latest telemetry sample as a read-only property.
    ReadOnlyObjectProperty<TelemetrySample> telemetrySampleProperty() {
        return telemetrySample.getReadOnlyProperty();
    }

    // Builds a progress snapshot with a countdown for timed exercises.
    private ExerciseProgress progress() {
        boolean timed = goal != null && goal.type() == ExerciseGoal.Type.DURATION;
        int duration = timed ? strategy.getDuration() : 0;
        OptionalInt remainingSeconds = timed
                ? OptionalInt.of((int) (duration - elapsedSeconds)) : OptionalInt.empty();
        OptionalInt adjustedDuration = timed && duration < goal.target()
                ? OptionalInt.of(duration) : OptionalInt.empty();
        int intensity = strategy.getIntensity();
        OptionalInt adjustedIntensity = exercise != null && intensity < prescribedIntensity
                ? OptionalInt.of(intensity) : OptionalInt.empty();
        int restSeconds = exercise == null ? 0 : strategy.getRestSeconds();
        int completedCycles = totalCycles;
        if (totalCycles > 0 && exercise != null) {
            completedCycles -= strategy.getLoop() + 1;
        }
        return new ExerciseProgress(exercise, index, elapsedSeconds, remainingSeconds, hasRepetitionGoal(),
                restSeconds, adjustedDuration, adjustedIntensity, completedCycles, totalCycles);
    }

    // Checks whether the current exercise ends by counting repetitions.
    boolean hasRepetitionGoal() {
        return goal != null && goal.type() == ExerciseGoal.Type.REPETITIONS;
    }

    boolean isResting() {
        return strategy.getRestSeconds() > 0;
    }

    // Shows whether a single exercise or a protocol is in progress.
    @Override
    String statusText() {
        return protocol == null ? "In progress" : "Protocol in progress";
    }

    // Shows that telemetry is running.
    @Override
    String telemetryStatusText() {
        return "Running";
    }

    // Shows Pause and End during recovery, and exercise actions when exercising.
    @Override
    Set<Action> visibleActions() {
        if (isResting()) {
            return activeModule() == null ? Set.of(Action.PAUSE, Action.END)
                    : Set.of(Action.PAUSE, Action.SKIP_MODULE, Action.END);
        }
        Set<Action> actions = hasRepetitionGoal()
                ? new java.util.HashSet<>(Set.of(Action.PAUSE, Action.SKIP, Action.END, Action.DONE))
                : new java.util.HashSet<>(Set.of(Action.PAUSE, Action.SKIP, Action.END));
        if (activeModule() != null) {
            actions.add(Action.SKIP_MODULE);
        }
        return Set.copyOf(actions);
    }

    // Marks the running session as active for the monitor.
    @Override
    boolean isActive() {
        return true;
    }

    // Returns this run so the monitor can bind to its properties.
    @Override
    RunningState run() {
        return this;
    }

    // Starts or resumes the timer that advances the run once per second.
    @Override
    void enter(Consumer<SessionState> transition) {
        if (fxTimer == null) {
            fxTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> tick(transition)));
            fxTimer.setCycleCount(Timeline.INDEFINITE);
        }
        fxTimer.play();
    }

    // Pauses scheduled ticks and preserves the timer position.
    void pauseTimer() {
        if (fxTimer != null) {
            fxTimer.pause();
        }
    }

    // Stops scheduled ticks and resets the timer to the beginning.
    void stopTimer() {
        if (fxTimer != null) {
            fxTimer.stop();
        }
    }

    // Handles Pause, End, Skip, and Done, restarting the timer when an action advances the run.
    @Override
    SessionState handleAction(Action action) {
        return switch (action) {
            case PAUSE -> new PausedState(this);
            case END -> new FinishedState(this, FinishedState.Outcome.ENDED);
            case SKIP, DONE -> {
                SessionState next = advanceExercise();
                if (next == this && fxTimer != null) {
                    fxTimer.playFromStart();
                }
                yield next;
            }
            case SKIP_MODULE -> skipActiveModule();
            default -> throw new IllegalStateException("Unexpected running action: " + action);
        };
    }

    private SessionState skipActiveModule() {
        TherapyModule module = activeModule();
        if (module == null) {
            return this;
        }
        int start = 0;
        for (ProtocolComponent component : protocol.getComponents()) {
            int count = component.getExercises().size();
            if (component == module) {
                int endExclusive = start + count;
                if (endExclusive < exercises.size()) {
                    activateExercise(endExclusive);
                    exerciseProgress.set(progress());
                    return this;
                }
                index = exercises.size() - 1;
                return advanceExercise();
            }
            start += count;
        }
        return this;
    }

    // Advances recovery or exercise time, moving on when a timed goal is reached.
    @Override
    TelemetrySample tick(Consumer<SessionState> transition) {
        int maxSafeHeartRateBpm = exercise.getMaxSafeHeartRateBpm();
        if (!SafetyChecker.isValidMaxSafeHeartRate(maxSafeHeartRateBpm)) {
            transition.accept(new SafetyPausedState(this, SafetyPausedState.Reason.INVALID_HEART_RATE_LIMIT));
            return telemetrySample.get();
        }
        int criticalPainScoreLimit = SafetyChecker.CRITICAL_PAIN_SCORE_LIMIT;
        if (!SafetyChecker.isValidCriticalPainScoreLimit(criticalPainScoreLimit)) {
            transition.accept(new SafetyPausedState(this, SafetyPausedState.Reason.INVALID_PAIN_SCORE_LIMIT));
            return telemetrySample.get();
        }

        boolean resting = isResting();

        final TelemetrySample sample;
        try {
            sample = telemetrySource.step(1, resting ? 0 : strategy.getIntensity(), resting);

        } catch (RuntimeException exception) {
            transition.accept(new SafetyPausedState(this, SafetyPausedState.Reason.INVALID_TELEMETRY));
            return telemetrySample.get();
        }
        if (!SafetyChecker.isValidSample(sample)) {
            transition.accept(new SafetyPausedState(this, SafetyPausedState.Reason.INVALID_TELEMETRY));
            return telemetrySample.get();
        }

        telemetrySample.set(sample);
        if (SafetyChecker.exceedsMaxSafeHeartRate(sample, maxSafeHeartRateBpm)) {
            if (!heartRateBreachConfirmed) {
                transition.accept(new SafetyPausedState(this, SafetyPausedState.Reason.HEART_RATE_LIMIT_EXCEEDED));
                return sample;
            }
        } else {
            heartRateBreachConfirmed = false;
        }
        if (SafetyChecker.exceedsCriticalPainScore(sample, criticalPainScoreLimit)) {
            if (!painBreachConfirmed) {
                transition.accept(new SafetyPausedState(this, SafetyPausedState.Reason.PAIN_SCORE_LIMIT_EXCEEDED));
                return sample;
            }
        } else {
            painBreachConfirmed = false;
        }

        if (resting) {
            strategy.rest();
            exerciseProgress.set(progress());
            return sample;
        }

        strategy.setTrigger(sample, maxSafeHeartRateBpm);//sets a trigger if a threshold has been exceeded

        elapsedSeconds++;
        if (goal.type() == ExerciseGoal.Type.DURATION && elapsedSeconds == strategy.getDuration()) {
            SessionState next = advanceExercise();
            if (next != this) {
                transition.accept(next);
            }
        } else {
            exerciseProgress.set(progress());
        }
        return sample;
    }

    // Advances the sequence, starts the next cycle, or completes the run.
    private SessionState advanceExercise() {
        int nextIndex = index + 1;
        if (nextIndex == exercises.size() && strategy.getLoop() > 0) {//restart if strategy has a loop
            strategy.loop();
            nextIndex = 0;
        }
        if (nextIndex < exercises.size()) {
            activateExercise(nextIndex);
            exerciseProgress.set(progress());
            return this;
        }
        index = -1;
        exercise = null;
        goal = null;
        exerciseProgress.set(progress());
        return new FinishedState(this, FinishedState.Outcome.COMPLETED);
    }

    // Loads the exercise and goal at the given index and resets the elapsed time.
    private void activateExercise(int index) {
        this.index = index;
        exercise = exercises.get(index);
        goal = exercise.getGoal();

        elapsedSeconds = 0;
        heartRateBreachConfirmed = false;
        painBreachConfirmed = false;

        prescribedIntensity = exercise.getTargetIntensity();
        strategy.setIntensity(prescribedIntensity);
        if(goal.type() == ExerciseGoal.Type.DURATION){
            strategy.setDuration(goal.target());
        }
        strategy.setRecovery();
        strategy.resetTrigger();//resets the trigger
    }
}
