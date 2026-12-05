package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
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
    private final VBox safetyAlert = new VBox(10);
    private final Label safetyAlertIcon = new Label("!");
    private final Label safetyAlertTitle = new Label();
    private final Label safetyAlertMessage = new Label();
    private final Button confirmSafetyResume = new Button("Confirm safety resume");
    private final Button endSafetySession = new Button("End session");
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

        safetyAlert.getStyleClass().add("safety-alert-card");
        HBox messageRow = new HBox(12);
        messageRow.setAlignment(Pos.CENTER_LEFT);
        safetyAlert.setMaxWidth(Double.MAX_VALUE);
        safetyAlertIcon.getStyleClass().add("safety-alert-icon");
        safetyAlertIcon.setAccessibleText("Safety warning");
        safetyAlertTitle.getStyleClass().add("safety-alert-title");
        safetyAlertMessage.getStyleClass().add("safety-alert-message");
        safetyAlertMessage.setWrapText(true);
        VBox alertText = new VBox(4, safetyAlertTitle, safetyAlertMessage);
        HBox.setHgrow(alertText, Priority.ALWAYS);
        messageRow.getChildren().setAll(safetyAlertIcon, alertText);
        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);
        HBox alertActions = new HBox(8, actionSpacer, endSafetySession, confirmSafetyResume);
        alertActions.setAlignment(Pos.CENTER_RIGHT);
        safetyAlert.getChildren().setAll(messageRow, alertActions);
        confirmSafetyResume.getStyleClass().add("safety-alert-confirm-button");
        confirmSafetyResume.setAccessibleText("Clinician confirms resuming the safety-paused session");
        confirmSafetyResume.managedProperty().bind(confirmSafetyResume.visibleProperty());
        confirmSafetyResume.setOnAction(event -> onAction.accept(Action.CONFIRM_SAFETY_RESUME));
        endSafetySession.getStyleClass().add("safety-alert-end-button");
        endSafetySession.setAccessibleText("End the safety-paused session");
        endSafetySession.managedProperty().bind(endSafetySession.visibleProperty());
        endSafetySession.setOnAction(event -> onAction.accept(Action.END));
        safetyAlert.setVisible(false);
        safetyAlert.setManaged(false);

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
        setTop(safetyAlert);
        BorderPane.setMargin(safetyAlert, new Insets(0, 0, 12, 0));
        setCenter(summary);
        setRight(actions);
        BorderPane.setMargin(actions, new Insets(0, 0, 0, 12));
    }

    // Updates the summary and the visibility and enabled state of the session buttons.
    void renderState(SessionState state) {
        status.setText(state.statusText());
        telemetryStatus.setText(state.telemetryStatusText());
        SafetyAlertPresentation alert = SafetyAlertPresentation.forState(state);
        safetyAlertTitle.setText(alert.title());
        safetyAlertMessage.setText(alert.message());
        safetyAlert.setVisible(alert.visible());
        safetyAlert.setManaged(alert.visible());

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
        boolean safetyPaused = state instanceof SafetyPausedState;
        confirmSafetyResume.setVisible(visible.contains(Action.CONFIRM_SAFETY_RESUME));
        confirmSafetyResume.setDisable(!state.isActionEnabled(Action.CONFIRM_SAFETY_RESUME));
        endSafetySession.setVisible(safetyPaused && visible.contains(Action.END));
        endSafetySession.setDisable(!state.isActionEnabled(Action.END));
        buttons.forEach((action, button) -> {
            boolean moveControlIntoAlert = safetyPaused
                    && (action == Action.END || action == Action.RESUME);
            button.setVisible(visible.contains(action) && !moveControlIntoAlert);
            button.setDisable(!state.isActionEnabled(action));
        });
        actions.setVisible(buttons.values().stream().anyMatch(Button::isVisible));
    }

    // Shows the current exercise name or None when no exercise is active.
    void setCurrentExercise(RehabilitationExercise exercise) {
        currentExercise.setText(exercise == null ? "None" : exercise.name());
    }
}
