package ui.session;

import Exercise.RehabilitationExercise;
import Funcions.prCommands.protocolUndoManager;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import medsim.TelemetrySample;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

public class SessionMonitorPane extends ScrollPane {
    private final IdleState idleState = new IdleState();
    private final ObjectProperty<SessionState> currentState = new SimpleObjectProperty<>(idleState);
    private final ReadOnlyObjectWrapper<SafetyAlertPresentation> safetyAlertPresentation =
            new ReadOnlyObjectWrapper<>(SafetyAlertPresentation.forState(idleState));
    private final SessionMonitorController sessionController;
    private final ObjectProperty<ExerciseProgress> exerciseProgress = new SimpleObjectProperty<>(ExerciseProgress.EMPTY);
    private final ReadOnlyObjectWrapper<RehabilitationExercise> currentExercise = new ReadOnlyObjectWrapper<>();
    private final ObjectProperty<TelemetrySample> telemetrySample = new SimpleObjectProperty<>();

    private final SessionStatusPane statusPane = new SessionStatusPane(action -> performAction(action));
    private final TelemetryPanel telemetry = new TelemetryPanel(telemetrySample);
    private final SessionModePane modePane = new SessionModePane(
            idleState.setup(), () -> performAction(Action.START));
    private final ExerciseProgressPane previewPane;
    private Consumer<TherapyProtocol> onProtocolCompleted = protocol -> {};

    // Builds the monitor and keeps the exercise choices and preview synced with the catalog.
    public SessionMonitorPane(ExerciseCatalog catalog) {
        this(catalog, new protocolUndoManager());
    }

    public SessionMonitorPane(ExerciseCatalog catalog, protocolUndoManager undoManager) {
        sessionController = new SessionMonitorController(currentState, undoManager);
        var setup = idleState.setup();
        var additionProtocol = Bindings.createObjectBinding(sessionController::protocolForAddition,
                currentState, setup.modeProperty(), setup.protocolProperty());
        additionProtocol.addListener((observable, previous, protocol) -> {
            if (protocol != null) {
                undoManager.getExecutor(protocol);
            }
        });
        var selectedExercises = idleState.setup().selectedExercisesProperty();
        var displayedExercises = Bindings.createObjectBinding(() -> {
            RunningState run = currentState.get().run();
            return run == null ? selectedExercises.getValue() : run.exercises();
        }, currentState, selectedExercises);
        previewPane = new ExerciseProgressPane(
                displayedExercises,
                exerciseProgress,
                () -> performAction(Action.DONE),
                () -> performAction(Action.SKIP),
                () -> performAction(Action.SKIP_MODULE),
                currentState,
                sessionController,
                additionProtocol
        );

        currentState.addListener((observable, old, current) -> renderSessionState(current));
        exerciseProgress.addListener((observable, old, current) -> renderExerciseProgress(current));
        renderSessionState(currentState.get());

        Runnable refreshExercises = () -> {
            var exercises = catalog.getExercises();
            modePane.refreshExercises(exercises);
            previewPane.refreshExercises(exercises);
        };
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();

        TitledPane monitor = new TitledPane("Session Monitor",
                new VBox(12, statusPane, modePane, telemetry, previewPane));
        monitor.setCollapsible(false);
        monitor.setMinHeight(Region.USE_PREF_SIZE);
        monitor.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(previewPane, Priority.ALWAYS);
        setContent(monitor);
        setFitToWidth(true);
        setFitToHeight(true);
    }

    // Applies the result of a button action when it changes the session state.
    private void performAction(Action action) {
        SessionState state = currentState.get();
        SessionState next;
        if (action == Action.CONFIRM_SAFETY_RESUME) {
            if (!(state instanceof SafetyPausedState)) {
                return;
            }
            next = state.confirmSafetyResume(Boolean.TRUE);
        } else {
            next = state.perform(action).orElse(state);
        }
        if (next != state) {
            transitionTo(next);
        }
    }

    // Updates the progress and telemetry bindings when the run changes, then enters and publishes the next state.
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
        next.enter(nextState -> transitionTo(nextState));
        currentState.set(next);
        if (next instanceof FinishedState finished) {
            finished.completedProtocol().ifPresent(onProtocolCompleted);
        }
    }

    // Updates setup availability, the status summary, and the exercise controls for the new state.
    private void renderSessionState(SessionState state) {
        modePane.setSetupAllowed(state.allowsSetup());
        safetyAlertPresentation.set(SafetyAlertPresentation.forState(state));
        statusPane.renderState(state);
        renderExerciseProgress(exerciseProgress.get());
    }

    /** Exposes the current safety alert so the application can display it above every page. */
    public ReadOnlyObjectProperty<SafetyAlertPresentation> safetyAlertPresentationProperty() {
        return safetyAlertPresentation.getReadOnlyProperty();
    }

    /** Confirms resumption from the application-wide safety alert. */
    public void confirmSafetyResume() {
        if (currentState.get() instanceof SafetyPausedState) {
            performAction(Action.CONFIRM_SAFETY_RESUME);
        }
    }

    /** Ends the safety-paused session from the application-wide safety alert. */
    public void endSafetyPausedSession() {
        if (currentState.get() instanceof SafetyPausedState) {
            performAction(Action.END);
        }
    }

    // Updates the current exercise in the summary and refreshes the Done and Skip controls.
    private void renderExerciseProgress(ExerciseProgress progress) {
        SessionState state = currentState.get();
        currentExercise.set(state.isActive() ? progress.exercise() : null);
        statusPane.setCurrentExercise(currentExercise.get());
        previewPane.renderActions(state);
    }

    public ReadOnlyObjectProperty<RehabilitationExercise> currentExerciseProperty() {
        return currentExercise.getReadOnlyProperty();
    }

    // Updates the protocols available in the mode pane.
    public void refreshProtocols(List<TherapyProtocol> protocols) {
        modePane.refreshProtocols(protocols);
    }

    /** Registers a callback for protocols that complete naturally. */
    public void setOnProtocolCompleted(Consumer<TherapyProtocol> handler) {
        onProtocolCompleted = Objects.requireNonNull(handler, "handler");
    }

    // Returns the protocol associated with the retained run, or null when there is none.
    public TherapyProtocol getCurrentProtocol() {
        RunningState run = currentState.get().run();
        return run == null ? null : run.protocol();
    }

    SessionMonitorController sessionController() {
        return sessionController;
    }

    // Stops the session timer if the state still has a run.
    public void stopTimer() {
        RunningState run = currentState.get().run();
        if (run != null) {
            run.stopTimer();
        }
    }
}
