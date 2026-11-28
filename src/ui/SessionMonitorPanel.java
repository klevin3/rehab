package ui;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import Session.SessionContext;
import java.util.ArrayList;
import java.util.List;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import medsim.ClinicalProfileType;

public class SessionMonitorPanel extends ScrollPane {
    private final ExerciseCatalogController exerciseController;
    private final ComboBox<TherapyProtocol> protocolChoices = new ComboBox<>();
    private final Runnable updateControls;
    private final Timeline telemetryTimer;

    public SessionMonitorPanel(
            ExerciseCatalog catalog,
            ExerciseCatalogController exerciseController,
            SessionMonitorController sessionController
    ) {
        this.exerciseController = exerciseController;

        Label status = new Label("Idle");
        Label protocolName = new Label("None");
        Label currentExercise = new Label("None");
        Label patientProfile = new Label("None");
        Label telemetryStatus = new Label("Not running");
        GridPane sessionStatus = new GridPane();
        sessionStatus.setHgap(24);
        sessionStatus.setVgap(6);
        sessionStatus.addRow(0, new Label("Status"), status);
        sessionStatus.addRow(1, new Label("Protocol"), protocolName);
        sessionStatus.addRow(2, new Label("Current exercise"), currentExercise);
        sessionStatus.addRow(3, new Label("Patient profile"), patientProfile);
        sessionStatus.addRow(4, new Label("Telemetry simulation"), telemetryStatus);

        ToggleGroup modes = new ToggleGroup();
        RadioButton singleMode = new RadioButton("Single");
        RadioButton protocolMode = new RadioButton("Protocol");
        singleMode.setToggleGroup(modes);
        protocolMode.setToggleGroup(modes);
        singleMode.setMinWidth(68);
        protocolMode.setMinWidth(68);

        ComboBox<RehabilitationExercise> exerciseChoices = new ComboBox<>();
        exerciseChoices.setPrefWidth(150);
        exerciseChoices.setAccessibleText("Single exercise");
        protocolChoices.setPrefWidth(150);
        protocolChoices.setAccessibleText("Therapy protocol");
        ComboBox<ClinicalProfileType> profileChoices = new ComboBox<>(
                FXCollections.observableArrayList(ClinicalProfileType.values()));
        profileChoices.setPrefWidth(145);
        Label profileLabel = new Label("Patient profile");
        profileLabel.setLabelFor(profileChoices);

        exerciseChoices.visibleProperty().bind(singleMode.selectedProperty());
        protocolChoices.visibleProperty().bind(protocolMode.selectedProperty());
        profileChoices.visibleProperty().bind(singleMode.selectedProperty());
        profileLabel.visibleProperty().bind(singleMode.selectedProperty());
        exerciseChoices.managedProperty().bind(exerciseChoices.visibleProperty());
        protocolChoices.managedProperty().bind(protocolChoices.visibleProperty());
        profileChoices.managedProperty().bind(profileChoices.visibleProperty());
        profileLabel.managedProperty().bind(profileLabel.visibleProperty());

        HBox singleRow = new HBox(8, singleMode, exerciseChoices, profileLabel, profileChoices);
        singleRow.setAlignment(Pos.CENTER_LEFT);
        singleRow.setMinHeight(28);
        HBox protocolRow = new HBox(8, protocolMode, protocolChoices);
        protocolRow.setAlignment(Pos.CENTER_LEFT);
        protocolRow.setMinHeight(28);
        TitledPane modePane = new TitledPane("Mode", new VBox(6, singleRow, protocolRow));
        modePane.setCollapsible(false);

        Button startSession = new Button("Start");
        startSession.managedProperty().bind(startSession.visibleProperty());
        Label sessionMessage = new Label();
        sessionMessage.setWrapText(true);
        HBox actions = new HBox(10, startSession, sessionMessage);
        actions.setAlignment(Pos.CENTER_LEFT);
        TableView<String[]> preview = createPreviewTable();
        TitledPane previewPane = new TitledPane("Exercises to run", preview);
        previewPane.setCollapsible(false);
        previewPane.visibleProperty().bind(startSession.visibleProperty());
        previewPane.managedProperty().bind(previewPane.visibleProperty());

        updateControls = () -> {
            boolean single = singleMode.isSelected();
            boolean protocol = protocolMode.isSelected();
            RehabilitationExercise exercise = single ? exerciseChoices.getValue() : null;
            TherapyProtocol selection = protocol ? protocolChoices.getValue() : null;
            boolean hasChoice = exercise != null || selection != null;
            boolean running = sessionController.isSessionRunning();
            startSession.setVisible(hasChoice && !running);
            if (running) {
                return;
            }

            List<RehabilitationExercise> exercises = selection != null ? selection.getExercises()
                    : (exercise == null ? List.of() : List.of(exercise));
            updatePreview(preview, exercises);
            String message = null;
            if (single && exerciseChoices.getItems().isEmpty()) {
                message = "No exercises in the catalog.";
            } else if (exercise != null && profileChoices.getValue() == null) {
                message = "Select a patient profile to start.";
            } else if (protocol && protocolChoices.getItems().isEmpty()) {
                message = "No therapy protocols available.";
            } else if (selection != null) {
                message = sessionController.getProtocolStartError(selection);
            }
            startSession.setDisable(!hasChoice || message != null);
            sessionMessage.setText(message == null ? "" : message);
        };

        Runnable refreshExercises = () -> {
            refreshChoices(exerciseChoices, catalog.getExercises());
            updateControls.run();
        };
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();

        singleMode.setOnAction(event -> {
            updateControls.run();
            showChoices(exerciseChoices);
        });
        protocolMode.setOnAction(event -> {
            updateControls.run();
            showChoices(protocolChoices);
        });
        exerciseChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());
        protocolChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());
        profileChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());

        telemetryTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> sessionController.advanceTelemetry(1)));
        telemetryTimer.setCycleCount(Timeline.INDEFINITE);
        startSession.setOnAction(event -> {
            try {
                long seed = System.nanoTime();
                if (singleMode.isSelected()) {
                    sessionController.selectExercise(exerciseChoices.getValue());
                    sessionController.prepareSession(profileChoices.getValue(), seed);
                } else {
                    sessionController.selectProtocol(protocolChoices.getValue());
                    sessionController.prepareProtocolSession(seed);
                }
                SessionContext session = sessionController.startSession();
                TherapyProtocol activeProtocol = session.getPreparedProtocol();
                status.setText(activeProtocol == null ? "In progress" : "Protocol in progress");
                protocolName.setText(activeProtocol == null ? "None" : activeProtocol.name());
                currentExercise.setText(session.getActiveExercise().name());
                patientProfile.setText(session.getProfileType().toString());
                telemetryStatus.setText("Running");
                sessionMessage.setText("");
                modePane.setDisable(true);
                updateControls.run();
                telemetryTimer.playFromStart();
            } catch (IllegalStateException exception) {
                sessionMessage.setText(exception.getMessage());
            }
        });

        TitledPane monitor = new TitledPane("Session Monitor", new VBox(12, sessionStatus, modePane, actions, previewPane));
        monitor.setCollapsible(false);
        setContent(monitor);
        setFitToWidth(true);
    }

    void refreshProtocols(List<TherapyProtocol> protocols) {
        refreshChoices(protocolChoices, protocols);
        updateControls.run();
    }

    void stopTelemetry() {
        telemetryTimer.stop();
    }

    private void showChoices(ComboBox<?> choices) {
        var scene = getScene();
        if (scene != null && scene.getWindow() != null && scene.getWindow().isShowing()
                && !choices.getItems().isEmpty()) {
            choices.show();
        }
    }

    private TableView<String[]> createPreviewTable() {
        TableView<String[]> table = new TableView<>();
        String[] headers = {"#", "Name", "District", "Goal type", "Target", "Target intensity", "Maximum safe heart rate"};
        int[] widths = {35, 118, 90, 79, 64, 94, 148};
        for (int column = 0; column < headers.length; column++) {
            int index = column;
            TableColumn<String[], String> detail = new TableColumn<>(headers[column]);
            detail.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue()[index]));
            detail.setPrefWidth(widths[column]);
            detail.setSortable(false);
            table.getColumns().add(detail);
        }
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(196);
        table.setPlaceholder(new Label("No exercises to run"));
        table.setAccessibleText("Exercises to run");
        return table;
    }

    private void updatePreview(TableView<String[]> preview, List<RehabilitationExercise> exercises) {
        List<String[]> rows = new ArrayList<>(exercises.size());
        int position = 1;
        for (RehabilitationExercise exercise : exercises) {
            String[] details = exerciseController.getExerciseRow(exercise);
            String type = exercise.getGoal().type() == ExerciseGoal.Type.DURATION ? "Duration" : "Repetitions";
            rows.add(new String[] {
                    Integer.toString(position++), details[0], details[1], type, details[2], details[3] + "/10", details[4]
            });
        }
        preview.getItems().setAll(rows);
    }

    private <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }
}
