package ui.session;

import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import java.util.List;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;
import javafx.scene.layout.VBox;
import medsim.TelemetrySample;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

public class SessionMonitorPane extends ScrollPane {
    private final IdleState idleState = new IdleState();
    private final ObjectProperty<SessionState> currentState = new SimpleObjectProperty<>(idleState);
    private final ObjectProperty<ExerciseProgress> exerciseProgress = new SimpleObjectProperty<>(ExerciseProgress.EMPTY);
    private final ObjectProperty<TelemetrySample> telemetrySample = new SimpleObjectProperty<>();

    private final SessionStatusPane statusPane = new SessionStatusPane(action -> performAction(action));
    private final TelemetryPanel telemetry = new TelemetryPanel(telemetrySample);
    private final SessionModePane modePane = new SessionModePane(
            idleState.setup(), () -> performAction(Action.START));
    private final ExerciseProgressPane previewPane;
    private final ComboBox<RehabilitationExercise> upcomingExerciseChoices = new ComboBox<>();
    private final Button addUpcomingExercise = new Button("Add exercise");
    private final Label upcomingExerciseMessage = new Label();

    // Builds the monitor and keeps the exercise choices and preview synced with the catalog.
    public SessionMonitorPane(ExerciseCatalog catalog) {
        var selectedExercises = idleState.setup().selectedExercisesProperty();
        var displayedExercises = Bindings.createObjectBinding(() -> {
            RunningState run = currentState.get().run();
            return run == null ? selectedExercises.getValue() : run.exercises();
        }, currentState, selectedExercises);
        previewPane = new ExerciseProgressPane(
                displayedExercises,
                exerciseProgress,
                () -> performAction(Action.DONE),
                () -> performAction(Action.SKIP)
        );
        upcomingExerciseChoices.setPrefWidth(220);
        upcomingExerciseChoices.setAccessibleText("Upcoming exercise");
        upcomingExerciseChoices.setPromptText("Select an exercise to add");
        upcomingExerciseChoices.setPlaceholder(new Label("No exercises in the catalog"));
        addUpcomingExercise.getStyleClass().add("session-button");
        addUpcomingExercise.disableProperty().bind(upcomingExerciseChoices.valueProperty().isNull());
        HBox addUpcomingControls = new HBox(
                8, new Label("Add upcoming exercise"), upcomingExerciseChoices, addUpcomingExercise);
        addUpcomingControls.setAlignment(Pos.CENTER_LEFT);
        addUpcomingControls.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> currentState.get().canAddUpcomingExercise(), currentState));
        addUpcomingControls.managedProperty().bind(addUpcomingControls.visibleProperty());
        upcomingExerciseMessage.setWrapText(true);
        upcomingExerciseMessage.visibleProperty().bind(upcomingExerciseMessage.textProperty().isNotEmpty());
        upcomingExerciseMessage.managedProperty().bind(upcomingExerciseMessage.visibleProperty());
        addUpcomingExercise.setOnAction(event -> addSelectedUpcomingExercise());

        currentState.addListener((observable, old, current) -> renderSessionState(current));
        exerciseProgress.addListener((observable, old, current) -> renderExerciseProgress(current));
        renderSessionState(currentState.get());

        Runnable refreshExercises = () -> {
            modePane.refreshExercises(catalog.getExercises());
            refreshChoices(upcomingExerciseChoices, catalog.getExercises());
            previewPane.refreshExercises();
        };
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();

        TitledPane monitor = new TitledPane("Session Monitor",
                new VBox(12, statusPane, modePane, telemetry, addUpcomingControls,
                        upcomingExerciseMessage, previewPane));
        monitor.setCollapsible(false);
        setContent(monitor);
        setFitToWidth(true);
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
    }

    // Updates setup availability, the status summary, and the exercise controls for the new state.
    private void renderSessionState(SessionState state) {
        modePane.setSetupAllowed(state.allowsSetup());
        statusPane.renderState(state);
        renderExerciseProgress(exerciseProgress.get());
    }

    // Updates the current exercise in the summary and refreshes the Done and Skip controls.
    private void renderExerciseProgress(ExerciseProgress progress) {
        SessionState state = currentState.get();
        statusPane.setCurrentExercise(state.isActive() ? progress.exercise() : null);
        previewPane.renderActions(state);
    }

    // Adds the selected item without changing the current exercise or its progress.
    private void addSelectedUpcomingExercise() {
        RehabilitationExercise exercise = upcomingExerciseChoices.getValue();
        if (exercise == null) {
            upcomingExerciseMessage.setText("Select an exercise to add to the session.");
            return;
        }
        if (!currentState.get().addUpcomingExercise(exercise)) {
            upcomingExerciseMessage.setText(
                    "An exercise can only be added to a running or normally paused protocol session.");
            return;
        }
        upcomingExerciseMessage.setText("Added " + exercise.name() + " to the upcoming session plan.");
    }

    private static <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }

    // Updates the protocols available in the mode pane.
    public void refreshProtocols(List<TherapyProtocol> protocols) {
        modePane.refreshProtocols(protocols);
    }

    // Returns the protocol associated with the retained run, or null when there is none.
    public TherapyProtocol getCurrentProtocol() {
        RunningState run = currentState.get().run();
        return run == null ? null : run.protocol();
    }

    // Stops the session timer if the state still has a run.
    public void stopTimer() {
        RunningState run = currentState.get().run();
        if (run != null) {
            run.stopTimer();
        }
    }
}
