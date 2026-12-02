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
import javafx.util.Duration;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

final class RunningState extends SessionState {
    record ExerciseProgress(RehabilitationExercise exercise, int index, long elapsedSeconds,
                            OptionalInt remainingSeconds, boolean repetitionGoal) {
        static final ExerciseProgress EMPTY = new ExerciseProgress(null, -1, 0, OptionalInt.empty(), false);
    }

    private final ClinicalProfileType profile;
    private final TherapyProtocol protocol;
    private final List<RehabilitationExercise> exercises;
    private final TelemetrySource telemetrySource;
    private final ReadOnlyObjectWrapper<ExerciseProgress> exerciseProgress;
    private final ReadOnlyObjectWrapper<TelemetrySample> telemetrySample;
    private Timeline fxTimer;
    private int index;
    private RehabilitationExercise exercise;
    private ExerciseGoal goal;
    private long elapsedSeconds;

    RunningState(ClinicalProfileType profile, TherapyProtocol protocol, List<RehabilitationExercise> exercises) {
        this(profile, protocol, exercises, generateSeed());
    }

    RunningState(ClinicalProfileType profile, TherapyProtocol protocol, List<RehabilitationExercise> exercises, long seed) {
        this.profile = Objects.requireNonNull(profile, "profileType");
        this.protocol = protocol;
        this.exercises = exercises;
        telemetrySource = new PatientTelemetryAdapter(profile, seed);
        activateExercise(0);
        exerciseProgress = new ReadOnlyObjectWrapper<>(progress());
        telemetrySample = new ReadOnlyObjectWrapper<>(telemetrySource.getCurrentSample());
    }

    private static long generateSeed() {
        return System.nanoTime();
    }

    ClinicalProfileType profile() {
        return profile;
    }

    TherapyProtocol protocol() {
        return protocol;
    }

    List<RehabilitationExercise> exercises() {
        return exercises;
    }

    ReadOnlyObjectProperty<ExerciseProgress> exerciseProgressProperty() {
        return exerciseProgress.getReadOnlyProperty();
    }

    ReadOnlyObjectProperty<TelemetrySample> telemetrySampleProperty() {
        return telemetrySample.getReadOnlyProperty();
    }

    private ExerciseProgress progress() {
        OptionalInt remainingSeconds = goal != null && goal.type() == ExerciseGoal.Type.DURATION
                ? OptionalInt.of((int) (goal.target() - elapsedSeconds)) : OptionalInt.empty();
        return new ExerciseProgress(exercise, index, elapsedSeconds, remainingSeconds, hasRepetitionGoal());
    }

    boolean hasRepetitionGoal() {
        return goal != null && goal.type() == ExerciseGoal.Type.REPETITIONS;
    }

    @Override
    String statusText() {
        return protocol == null ? "In progress" : "Protocol in progress";
    }

    @Override
    String telemetryStatusText() {
        return "Running";
    }

    @Override
    Set<Action> visibleActions() {
        return hasRepetitionGoal() ? Set.of(Action.PAUSE, Action.SKIP, Action.END, Action.DONE)
                : Set.of(Action.PAUSE, Action.SKIP, Action.END);
    }

    @Override
    boolean isActive() {
        return true;
    }

    @Override
    RunningState run() {
        return this;
    }

    @Override
    void enter(Consumer<SessionState> transition) {
        if (fxTimer == null) {
            fxTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> tickElapsed(1, transition)));
            fxTimer.setCycleCount(Timeline.INDEFINITE);
        }
        fxTimer.play();
    }

    void pauseTimer() {
        if (fxTimer != null) {
            fxTimer.pause();
        }
    }

    void stopTimer() {
        if (fxTimer != null) {
            fxTimer.stop();
        }
    }

    @Override
    boolean perform(Action action, Consumer<SessionState> transition) {
        switch (action) {
            case PAUSE -> transition.accept(new PausedState(this));
            case END -> transition.accept(new EndedState(this));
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
        transition.accept(new CompletedState(this));
        return false;
    }

    private void activateExercise(int index) {
        this.index = index;
        exercise = exercises.get(index);
        goal = exercise.getGoal();
        elapsedSeconds = 0;
    }
}
