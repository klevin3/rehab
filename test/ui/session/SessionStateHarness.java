package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Session.TelemetrySource;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionSetup.Mode;
import ui.session.SessionState.Action;

/** Exercises state transitions with manually supplied ticks and no JavaFX controls or animation. */
public final class SessionStateHarness {
    private final IdleState idle = new IdleState();
    private final ObjectProperty<SessionState> state = new SimpleObjectProperty<>(idle);
    private final ObjectProperty<ExerciseProgress> progress = new SimpleObjectProperty<>(ExerciseProgress.EMPTY);
    private final ObjectProperty<TelemetrySample> telemetry = new SimpleObjectProperty<>();

    void startSeededRun(ClinicalProfileType profile, TherapyProtocol protocol,
                        List<RehabilitationExercise> exercises, long seed) {
        transitionTo(new RunningState(idle, profile, protocol, exercises, seed));
    }

    void startRun(ClinicalProfileType profile, TherapyProtocol protocol,
                  List<RehabilitationExercise> exercises, TelemetrySource telemetrySource) {
        transitionTo(new RunningState(idle, profile, protocol, exercises, telemetrySource));
    }

    void startExerciseSession(RehabilitationExercise exercise, ClinicalProfileType profile) {
        SessionSetup setup = idleSetup();
        setup.modeProperty().set(Mode.SINGLE);
        setup.exerciseProperty().set(exercise);
        setup.profileProperty().set(profile);
        perform(Action.START);
    }

    public void startProtocolSession(TherapyProtocol protocol) {
        SessionSetup setup = idleSetup();
        setup.modeProperty().set(Mode.PROTOCOL);
        setup.protocolProperty().set(protocol);
        perform(Action.START);
    }

    private SessionSetup idleSetup() {
        if (state.get() != idle) {
            throw new IllegalStateException("Start a new session from the idle screen.");
        }
        return idle.setup();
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

    public boolean skipModule() {
        return perform(Action.SKIP_MODULE);
    }

    public boolean newSession() {
        return perform(Action.NEW_SESSION);
    }

    boolean perform(Action action) {
        SessionState current = state.get();
        var result = current.perform(action);
        SessionState next = result.orElse(current);
        if (next != current) {
            transitionTo(next);
        }
        return result.isPresent();
    }

    TelemetrySample tick() {
        return state.get().tick(this::transitionTo);
    }

    TelemetrySample advanceSeconds(int seconds) {
        for (int second = 0; second < seconds; second++) {
            tick();
        }
        return telemetry.get();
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

    public RehabilitationExercise getCurrentExercise() {
        return progress.get().exercise();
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
