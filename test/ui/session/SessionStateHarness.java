package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

/** Exercises state transitions with manually supplied ticks and no JavaFX controls or animation. */
public final class SessionStateHarness {
    private final ObjectProperty<SessionState> state = new SimpleObjectProperty<>(new IdleState());
    private final ObjectProperty<ExerciseProgress> progress = new SimpleObjectProperty<>(ExerciseProgress.EMPTY);
    private final ObjectProperty<TelemetrySample> telemetry = new SimpleObjectProperty<>();

    void startRun(RunningState run) {
        transitionTo(run);
    }

    void startExerciseSession(RehabilitationExercise exercise, ClinicalProfileType profile) {
        transitionTo(state.get().startExercise(exercise, profile));
    }

    public void startProtocolSession(TherapyProtocol protocol) {
        transitionTo(state.get().startProtocol(protocol));
    }

    public boolean pause() {
        return perform(Action.PAUSE);
    }

    public boolean end() {
        return perform(Action.END);
    }

    public boolean skip() {
        return perform(Action.SKIP);
    }

    public boolean newSession() {
        return perform(Action.NEW_SESSION);
    }

    boolean perform(Action action) {
        return state.get().perform(action, this::transitionTo);
    }

    TelemetrySample tickElapsed(int seconds) {
        return state.get().tickElapsed(seconds, this::transitionTo);
    }

    ObjectProperty<SessionState> sessionStateProperty() {
        return state;
    }

    ObjectProperty<ExerciseProgress> exerciseProgressProperty() {
        return progress;
    }

    ObjectProperty<TelemetrySample> telemetrySampleProperty() {
        return telemetry;
    }

    public TherapyProtocol getCurrentProtocol() {
        RunningState run = state.get().run();
        return run == null ? null : run.protocol();
    }

    private void transitionTo(SessionState next) {
        RunningState run = next.run();
        if (run != state.get().run()) {
            if (run == null) {
                progress.unbind();
                telemetry.unbind();
                progress.set(ExerciseProgress.EMPTY);
                telemetry.set(null);
            } else {
                progress.bind(run.exerciseProgressProperty());
                telemetry.bind(run.telemetrySampleProperty());
            }
        }
        state.set(next);
    }
}
