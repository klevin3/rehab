package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ui.session.SessionState.Action;

final class SessionStatusPane extends BorderPane {
    private final Label status = new Label();
    private final Label protocolName = new Label();
    private final Label currentExercise = new Label();
    private final Label patientProfile = new Label();
    private final Label telemetryStatus = new Label();
    private final Map<Action, Button> buttons = new LinkedHashMap<>();
    private final HBox actions = new HBox(8);

    // Builds the status summary and connects the session buttons to the monitor.
    SessionStatusPane(Consumer<Action> onAction) {
        GridPane summary = new GridPane();
        summary.setHgap(24);
        summary.setVgap(6);
        summary.addRow(0, new Label("Status"), status);
        summary.addRow(1, new Label("Protocol"), protocolName);
        summary.addRow(2, new Label("Current exercise"), currentExercise);
        summary.addRow(3, new Label("Patient profile"), patientProfile);
        summary.addRow(4, new Label("Telemetry simulation"), telemetryStatus);

        buttons.put(Action.PAUSE, new Button("Pause"));
        buttons.put(Action.RESUME, new Button("Resume"));
        buttons.put(Action.END, new Button("End"));
        buttons.put(Action.NEW_SESSION, new Button("New Session"));
        buttons.forEach((action, button) -> {
            button.getStyleClass().add("session-button");
            button.managedProperty().bind(button.visibleProperty());
            button.setOnAction(event -> onAction.accept(action));
        });
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getChildren().addAll(buttons.values());
        actions.managedProperty().bind(actions.visibleProperty());
        setCenter(summary);
        setRight(actions);
        BorderPane.setMargin(actions, new Insets(0, 0, 0, 12));
    }

    // Updates the summary and the visibility and enabled state of the session buttons.
    void renderState(SessionState state) {
        status.setText(state.statusText());
        telemetryStatus.setText(state.telemetryStatusText());
        RunningState run = state.run();
        TherapyProtocol protocol = run == null ? null : run.protocol();
        protocolName.textProperty().unbind();
        if (protocol == null) {
            protocolName.setText("None");
        } else {
            protocolName.textProperty().bind(protocol.nameProperty());
        }
        patientProfile.setText(run == null ? "None" : run.profile().toString());

        var visible = state.visibleActions();
        buttons.forEach((action, button) -> {
            button.setVisible(visible.contains(action)
                    && action != Action.CONFIRM_SAFETY_RESUME
                    && !(state instanceof SafetyPausedState
                    && (action == Action.END || action == Action.RESUME)));
            button.setDisable(!state.isActionEnabled(action));
        });
        actions.setVisible(buttons.values().stream().anyMatch(Button::isVisible));
    }

    // Shows the current exercise name or None when no exercise is active.
    void setCurrentExercise(RehabilitationExercise exercise) {
        currentExercise.setText(exercise == null ? "None" : exercise.name());
    }
}
