package ui.session;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Session.PatientTelemetryAdapter;
import Session.TelemetrySource;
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
                            OptionalInt remainingSeconds, boolean repetitionGoal) {
        static final ExerciseProgress EMPTY = new ExerciseProgress(null, -1, 0, OptionalInt.empty(), false);
    }

    private final IdleState idleState;
    private final ClinicalProfileType profile;
    private final TherapyProtocol protocol;
    private final ObservableList<RehabilitationExercise> exercises;
    private final TelemetrySource telemetrySource;
    private final ReadOnlyObjectWrapper<ExerciseProgress> exerciseProgress;
    private final ReadOnlyObjectWrapper<TelemetrySample> telemetrySample;
    private Timeline fxTimer;
    private int index;
    private RehabilitationExercise exercise;
    private ExerciseGoal goal;
    private long elapsedSeconds;

    // Creates a run with a generated seed for the telemetry simulation.
    RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                 List<RehabilitationExercise> exercises) {
        this(idleState, profile, protocol, exercises, generateSeed());
    }

    // Initializes seeded telemetry and publishes the first exercise and sample.
    RunningState(IdleState idleState, ClinicalProfileType profile, TherapyProtocol protocol,
                 List<RehabilitationExercise> exercises, long seed) {
        this.idleState = idleState;
        this.profile = Objects.requireNonNull(profile, "profileType");
        this.protocol = protocol;
        this.exercises = exercises instanceof ObservableList<RehabilitationExercise> observableExercises
                ? observableExercises : FXCollections.observableList(exercises);
        telemetrySource = new PatientTelemetryAdapter(profile, seed);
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

    // Returns the exercise sequence in run order.
    ObservableList<RehabilitationExercise> exercises() {
        return exercises;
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
        OptionalInt remainingSeconds = goal != null && goal.type() == ExerciseGoal.Type.DURATION
                ? OptionalInt.of((int) (goal.target() - elapsedSeconds)) : OptionalInt.empty();
        return new ExerciseProgress(exercise, index, elapsedSeconds, remainingSeconds, hasRepetitionGoal());
    }

    // Checks whether the current exercise ends by counting repetitions.
    boolean hasRepetitionGoal() {
        return goal != null && goal.type() == ExerciseGoal.Type.REPETITIONS;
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

    // Shows Pause, Skip, and End, plus Done for repetition exercises.
    @Override
    Set<Action> visibleActions() {
        return hasRepetitionGoal() ? Set.of(Action.PAUSE, Action.SKIP, Action.END, Action.DONE)
                : Set.of(Action.PAUSE, Action.SKIP, Action.END);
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
            fxTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> tickElapsed(1, transition)));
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
    boolean perform(Action action, Consumer<SessionState> transition) {
        switch (action) {
            case PAUSE -> transition.accept(new PausedState(this));
            case END -> transition.accept(new FinishedState(this, FinishedState.Outcome.ENDED));
            case SKIP, DONE -> {
                if (action == Action.DONE && !hasRepetitionGoal()) {
                    return false;
                }
                if (advanceExercise(transition) && fxTimer != null) {
                    fxTimer.playFromStart();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // Advances telemetry and exercise time, moving on when a timed goal is reached.
    @Override
    TelemetrySample tickElapsed(int deltaSeconds, Consumer<SessionState> transition) {
        boolean timed = goal.type() == ExerciseGoal.Type.DURATION;
        int exerciseSeconds = timed ? (int) Math.min(deltaSeconds, goal.target() - elapsedSeconds) : deltaSeconds;
        TelemetrySample sample = telemetrySource.step(exerciseSeconds, exercise.getTargetIntensity(), false);
        elapsedSeconds += exerciseSeconds;
        if (timed && elapsedSeconds == goal.target()) {
            advanceExercise(transition);
        } else {
            exerciseProgress.set(progress());
        }
        telemetrySample.set(sample);
        return sample;
    }

    // Activates the next exercise or completes the run when the sequence is exhausted.
    private boolean advanceExercise(Consumer<SessionState> transition) {
        int nextIndex = index + 1;
        if (nextIndex < exercises.size()) {
            activateExercise(nextIndex);
            exerciseProgress.set(progress());
            return true;
        }
        index = -1;
        exercise = null;
        goal = null;
        exerciseProgress.set(progress());
        transition.accept(new FinishedState(this, FinishedState.Outcome.COMPLETED));
        return false;
    }

    // Loads the exercise and goal at the given index and resets the elapsed time.
    private void activateExercise(int index) {
        this.index = index;
        exercise = exercises.get(index);
        goal = exercise.getGoal();
        elapsedSeconds = 0;
    }
}
