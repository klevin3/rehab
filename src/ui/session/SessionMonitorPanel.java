package ui.session;

import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;
import medsim.TelemetrySample;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

public class SessionMonitorPanel extends ScrollPane {
    private final ObjectProperty<SessionState> currentState = new SimpleObjectProperty<>(new IdleState());
    private final ObjectProperty<ExerciseProgress> exerciseProgress = new SimpleObjectProperty<>(ExerciseProgress.EMPTY);
    private final ObjectProperty<TelemetrySample> telemetrySample = new SimpleObjectProperty<>();

    private final SessionStatusPane statusPane = new SessionStatusPane(this::performAction);
    private final TelemetryPanel telemetry = new TelemetryPanel(telemetrySample);
    private final ExerciseProgressPane previewPane = new ExerciseProgressPane(exerciseProgress,
            () -> performAction(Action.DONE), () -> performAction(Action.SKIP));
    private final SessionSetupPane setupPane = new SessionSetupPane(this::refreshSelectedMode,
            (exercise, profile) -> transitionTo(currentState.get().startExercise(exercise, profile)),
            protocol -> transitionTo(currentState.get().startProtocol(protocol)));

    public SessionMonitorPanel(ExerciseCatalog catalog) {
        currentState.addListener((observable, old, current) -> renderSessionState(current));
        exerciseProgress.addListener((observable, old, current) -> renderExerciseProgress(current));
        renderSessionState(currentState.get());

        Runnable refreshExercises = () -> {
            setupPane.refreshExercises(catalog.getExercises());
            previewPane.refreshExercises();
        };
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();

        TitledPane monitor = new TitledPane("Session Monitor",
                new VBox(12, statusPane, setupPane, telemetry, previewPane));
        monitor.setCollapsible(false);
        setContent(monitor);
        setFitToWidth(true);
    }

    private void performAction(Action action) {
        currentState.get().perform(action, this::transitionTo);
    }

    private void transitionTo(SessionState next) {
        RunningState run = next.run();
        if (run != currentState.get().run()) {
            if (run == null) {
                exerciseProgress.unbind();
                telemetrySample.unbind();
                exerciseProgress.set(ExerciseProgress.EMPTY);
                telemetrySample.set(null);
            } else {
                exerciseProgress.bind(run.exerciseProgressProperty());
                telemetrySample.bind(run.telemetrySampleProperty());
            }
        }
        next.enter(this::transitionTo);
        currentState.set(next);
    }

    private void renderSessionState(SessionState state) {
        setupPane.setSetupAllowed(state.allowsSetup());
        statusPane.renderState(state);
        renderExerciseProgress(exerciseProgress.get());
        refreshSelectedMode();
    }

    private void refreshSelectedMode() {
        boolean sessionActive = currentState.get().isActive();
        setupPane.refreshMessage(sessionActive);
        if (sessionActive) {
            previewPane.setVisible(true);
            return;
        }
        var exercises = setupPane.selectedExercises();
        previewPane.setExercises(exercises == null ? FXCollections.emptyObservableList() : exercises);
        previewPane.setVisible(exercises != null);
    }

    private void renderExerciseProgress(ExerciseProgress progress) {
        SessionState state = currentState.get();
        statusPane.setCurrentExercise(state.isActive() ? progress.exercise() : null);
        previewPane.renderActions(state);
    }

    public void refreshProtocols(List<TherapyProtocol> protocols) {
        setupPane.refreshProtocols(protocols);
    }

    public TherapyProtocol getCurrentProtocol() {
        RunningState run = currentState.get().run();
        return run == null ? null : run.protocol();
    }

    public void stopTimer() {
        RunningState run = currentState.get().run();
        if (run != null) {
            run.stopTimer();
        }
    }
}
