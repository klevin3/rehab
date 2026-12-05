package ui;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import Session.CompletedState;
import Session.SessionContext;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.skin.TableViewSkin;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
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
        // tell the user what the box is for, also when it is empty
        exerciseChoices.setPromptText("Select an exercise");
        exerciseChoices.setPlaceholder(new Label("No exercises in the catalog"));
        ComboBox<RehabilitationExercise> upcomingExerciseChoices = new ComboBox<>();
        upcomingExerciseChoices.setPrefWidth(220);
        upcomingExerciseChoices.setAccessibleText("Upcoming exercise");
        upcomingExerciseChoices.setPromptText("Select an exercise to add");
        upcomingExerciseChoices.setPlaceholder(new Label("No exercises in the catalog"));
        Button addUpcomingExercise = new Button("Add exercise");
        HBox addUpcomingControls = new HBox(
                8, new Label("Add upcoming exercise"), upcomingExerciseChoices, addUpcomingExercise);
        addUpcomingControls.setAlignment(Pos.CENTER_LEFT);
        addUpcomingControls.setVisible(false);
        addUpcomingControls.setManaged(false);
        protocolChoices.setPrefWidth(150);
        protocolChoices.setAccessibleText("Therapy protocol");
        protocolChoices.setPromptText("Select a protocol");
        protocolChoices.setPlaceholder(new Label("No protocols created yet"));
        ComboBox<ClinicalProfileType> profileChoices = new ComboBox<>(
                FXCollections.observableArrayList(ClinicalProfileType.values()));
        profileChoices.setPrefWidth(145);
        profileChoices.setPromptText("Select a profile");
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
        Button startSession = new Button("Start");
        startSession.setMinSize(112, 44);
        startSession.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        startSession.managedProperty().bind(startSession.visibleProperty());
        Button pauseSession = new Button("Pause");
        pauseSession.setMinSize(112, 44);
        pauseSession.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        pauseSession.managedProperty().bind(pauseSession.visibleProperty());
        Button skipSession = new Button("Skip");
        skipSession.setMinSize(112, 44);
        skipSession.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        skipSession.managedProperty().bind(skipSession.visibleProperty());
        Button resumeSession = new Button("Resume");
        resumeSession.setMinSize(112, 44);
        resumeSession.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        resumeSession.managedProperty().bind(resumeSession.visibleProperty());
        Button endSession = new Button("End");
        endSession.setMinSize(112, 44);
        endSession.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        endSession.managedProperty().bind(endSession.visibleProperty());
        Button newSession = new Button("New Session");
        newSession.setMinSize(112, 44);
        newSession.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        newSession.managedProperty().bind(newSession.visibleProperty());
        HBox sessionActions = new HBox(
                8, startSession, pauseSession, skipSession, resumeSession, endSession, newSession);
        sessionActions.setAlignment(Pos.CENTER_RIGHT);
        VBox modeSelection = new VBox(6, singleRow, protocolRow);
        BorderPane modeContent = new BorderPane(modeSelection);
        modeContent.setRight(sessionActions);
        BorderPane.setAlignment(sessionActions, Pos.CENTER_RIGHT);
        BorderPane.setMargin(sessionActions, new Insets(0, 0, 0, 12));
        TitledPane modePane = new TitledPane("Mode", modeContent);
        modePane.setCollapsible(false);
        TelemetryPanel telemetry = new TelemetryPanel();

        Label sessionMessage = new Label();
        sessionMessage.setWrapText(true);
        sessionMessage.visibleProperty().bind(sessionMessage.textProperty().isNotEmpty());
        sessionMessage.managedProperty().bind(sessionMessage.visibleProperty());

        IntegerProperty activeRow = new SimpleIntegerProperty(-1);
        ObjectProperty<TableRow<ExerciseRow>> renderedActiveRow = new SimpleObjectProperty<>();
        Label countdownHeader = new Label();
        countdownHeader.setAlignment(Pos.CENTER);
        countdownHeader.setStyle("-fx-background-color: -fx-inner-border, -fx-body-color; "
                + "-fx-background-insets: 0, 1; -fx-font-weight: bold;");
        TableView<ExerciseRow> preview = createPreviewTable(activeRow, renderedActiveRow, countdownHeader);
        Label remainingTime = new Label();
        remainingTime.setAlignment(Pos.CENTER);
        remainingTime.setAccessibleText("Time left");
        remainingTime.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        remainingTime.setStyle("-fx-font-weight: bold;");
        remainingTime.visibleProperty().bind(remainingTime.textProperty().isNotEmpty());
        remainingTime.managedProperty().bind(remainingTime.visibleProperty());
        Button recordRep = new Button();
        recordRep.setMinSize(0, 0);
        recordRep.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        recordRep.setStyle("-fx-padding: 1 4;");
        recordRep.accessibleTextProperty().bind(Bindings.concat("Record a repetition, ", recordRep.textProperty(), " left"));
        recordRep.visibleProperty().bind(recordRep.textProperty().isNotEmpty());
        recordRep.managedProperty().bind(recordRep.visibleProperty());
        countdownHeader.visibleProperty().bind(countdownHeader.textProperty().isNotEmpty());
        StackPane progress = new StackPane(remainingTime, recordRep);
        Pane countdownLane = new Pane(countdownHeader, progress);
        countdownLane.setMinWidth(96);
        countdownLane.setMaxWidth(96);
        countdownHeader.prefWidthProperty().bind(countdownLane.widthProperty());
        progress.prefWidthProperty().bind(countdownLane.widthProperty());
        progress.prefHeightProperty().bind(countdownHeader.heightProperty());
        trackProgressPosition(activeRow, renderedActiveRow, countdownLane, progress, countdownHeader);
        HBox exerciseList = new HBox(3, preview, countdownLane);
        HBox.setHgrow(preview, Priority.ALWAYS);
        TitledPane previewPane = new TitledPane("Exercises to run", exerciseList);
        previewPane.setCollapsible(false);
        previewPane.managedProperty().bind(previewPane.visibleProperty());

        Consumer<SessionContext> updateActiveRow = session -> {
            int index = session.getActiveExerciseIndex();
            int seconds = session.getActiveExerciseRemainingSeconds().orElse(-1);
            int repetitions = session.getActiveExerciseRemainingRepetitions().orElse(-1);
            remainingTime.setText(seconds < 0 ? "" : "%02d:%02d".formatted(seconds / 60, seconds % 60));
            recordRep.setText(repetitions < 0 ? "" : Integer.toString(repetitions));
            countdownHeader.setText(repetitions >= 0 ? "Reps left" : (seconds >= 0 ? "Time left" : ""));
            if (index >= 0 && index != activeRow.get()) {
                preview.getItems().set(index, exerciseRow(index, session.getActiveExercise()));
                preview.scrollTo(index);
            }
            activeRow.set(index);
            if (index >= 0) {
                preview.getSelectionModel().clearAndSelect(index);
            } else {
                preview.getSelectionModel().clearSelection();
            }
        };

        updateControls = () -> {
            boolean single = singleMode.isSelected();
            boolean protocol = protocolMode.isSelected();
            RehabilitationExercise exercise = single ? exerciseChoices.getValue() : null;
            TherapyProtocol selection = protocol ? protocolChoices.getValue() : null;
            boolean hasChoice = exercise != null || selection != null;
            boolean running = sessionController.isSessionRunning();
            boolean paused = sessionController.isSessionPaused();
            boolean active = running || paused;
            boolean canAddUpcoming = sessionController.canAddUpcomingExercise();
            modeSelection.setDisable(active);
            SessionContext session = sessionController.getActiveSession();
            boolean terminal = session != null
                    && (session.getState() instanceof CompletedState || session.isEnded());
            startSession.setVisible(hasChoice && !active && !terminal);
            pauseSession.setVisible(running);
            skipSession.setVisible(running);
            resumeSession.setVisible(paused);
            endSession.setVisible(active);
            newSession.setVisible(terminal);
            addUpcomingControls.setVisible(canAddUpcoming);
            addUpcomingControls.setManaged(canAddUpcoming);
            addUpcomingExercise.setDisable(!canAddUpcoming || upcomingExerciseChoices.getValue() == null);
            previewPane.setVisible(hasChoice || active);
            if (active) {
                sessionMessage.setText("");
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
            refreshChoices(upcomingExerciseChoices, catalog.getExercises());
            updateControls.run();
        };
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();

        singleMode.setOnAction(event -> {
            updateControls.run();
        });
        protocolMode.setOnAction(event -> {
            updateControls.run();
        });
        exerciseChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());
        upcomingExerciseChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());
        protocolChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());
        profileChoices.valueProperty().addListener((observable, old, current) -> updateControls.run());

        Consumer<SessionContext> refreshActiveExercise = session -> {
            RehabilitationExercise activeExercise = session.getActiveExercise();
            currentExercise.setText(activeExercise == null ? "None" : activeExercise.name());
            updateActiveRow.accept(session);
            if (session.getState() instanceof CompletedState) {
                stopTelemetry();
                status.setText("Completed");
                telemetryStatus.setText("Not running");
                updateControls.run();
            }
        };
        telemetryTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            telemetry.updateSample(sessionController.advanceTelemetry(1));
            refreshActiveExercise.accept(sessionController.getActiveSession());
        }));
        telemetryTimer.setCycleCount(Timeline.INDEFINITE);
        pauseSession.setOnAction(event -> {
            if (!sessionController.pauseSession()) {
                sessionMessage.setText("Only a running session can be paused.");
                return;
            }
            telemetryTimer.stop();
            status.setText("Paused");
            telemetryStatus.setText("Paused");
            updateControls.run();
        });
        skipSession.setOnAction(event -> {
            if (!sessionController.skipActiveExercise()) {
                sessionMessage.setText("Only a running session can skip its active exercise.");
                return;
            }
            SessionContext session = sessionController.getActiveSession();
            sessionMessage.setText("");
            refreshActiveExercise.accept(session);
            if (sessionController.isSessionRunning()) {
                telemetryStatus.setText("Running");
                telemetryTimer.playFromStart();
            }
        });
        resumeSession.setOnAction(event -> {
            if (!sessionController.resumeSession()) {
                sessionMessage.setText("Only a paused session can be resumed.");
                return;
            }
            SessionContext session = sessionController.getActiveSession();
            status.setText(session.getPreparedProtocol() == null ? "In progress" : "Protocol in progress");
            telemetryStatus.setText("Running");
            sessionMessage.setText("");
            updateControls.run();
            telemetryTimer.playFromStart();
        });
        endSession.setOnAction(event -> {
            if (!sessionController.endSession()) {
                sessionMessage.setText("Only a running or paused session can be ended.");
                return;
            }
            telemetryTimer.stop();
            SessionContext session = sessionController.getActiveSession();
            currentExercise.setText("None");
            updateActiveRow.accept(session);
            status.setText("Ended");
            telemetryStatus.setText("Not running");
            sessionMessage.setText("");
            updateControls.run();
        });
        newSession.setOnAction(event -> {
            if (!sessionController.prepareForNewSession()) {
                sessionMessage.setText("End or complete the current session before setting up a new one.");
                return;
            }
            telemetryTimer.stop();
            status.setText("Idle");
            protocolName.setText("None");
            currentExercise.setText("None");
            patientProfile.setText("None");
            telemetryStatus.setText("Not running");
            telemetry.clearSample();
            remainingTime.setText("");
            recordRep.setText("");
            countdownHeader.setText("");
            activeRow.set(-1);
            sessionMessage.setText("");
            updateControls.run();
        });
        recordRep.setOnAction(event -> {
            try {
                sessionController.recordRepetition();
                SessionContext session = sessionController.getActiveSession();
                refreshActiveExercise.accept(session);
                if (session.getActiveExerciseRemainingSeconds().isPresent()) {
                    telemetryTimer.playFromStart();
                }
            } catch (IllegalStateException exception) {
                sessionMessage.setText(exception.getMessage());
            }
        });
        addUpcomingExercise.setOnAction(event -> {
            RehabilitationExercise selected = upcomingExerciseChoices.getValue();
            if (selected == null) {
                sessionMessage.setText("Select an exercise to add to the session.");
                return;
            }
            if (!sessionController.addUpcomingExercise(selected)) {
                sessionMessage.setText("An exercise can only be added to a running or normally paused protocol session.");
                updateControls.run();
                return;
            }
            SessionContext session = sessionController.getActiveSession();
            updatePreview(preview, session.getPreparedExercises());
            updateActiveRow.accept(session);
            sessionMessage.setText("Added " + selected.name() + " to the upcoming session plan.");
        });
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
                telemetry.updateSample(session.getLatestSample());
                sessionMessage.setText("");
                updatePreview(preview, session.getPreparedExercises());
                updateActiveRow.accept(session);
                updateControls.run();
                telemetryTimer.playFromStart();
            } catch (IllegalStateException exception) {
                sessionMessage.setText(exception.getMessage());
            }
        });

        TitledPane monitor = new TitledPane("Session Monitor",
                new VBox(12, sessionStatus, modePane, telemetry, sessionMessage,
                        addUpcomingControls, previewPane));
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

    private TableView<ExerciseRow> createPreviewTable(
            IntegerProperty activeRow, ObjectProperty<TableRow<ExerciseRow>> renderedActiveRow, Label countdownHeader
    ) {
        TableView<ExerciseRow> table = new TableView<>();
        table.setFocusTraversable(false);
        table.getColumns().setAll(List.of(
                detailColumn("#", 35, row -> Integer.toString(row.index() + 1)),
                detailColumn("Name", 118, ExerciseRow::name),
                detailColumn("District", 90, ExerciseRow::district),
                detailColumn("Goal type", 79, ExerciseRow::goalType),
                detailColumn("Target", 64, ExerciseRow::target),
                detailColumn("Target intensity", 94, ExerciseRow::intensity),
                detailColumn("Maximum safe heart rate", 148, ExerciseRow::maxHeartRate)));
        table.setRowFactory(view -> {
            TableRow<ExerciseRow> row = new TableRow<>();
            var active = row.emptyProperty().not()
                    .and(row.indexProperty().isEqualTo(activeRow))
                    .and(row.selectedProperty());
            row.styleProperty().bind(Bindings.when(active)
                    .then("-fx-background: derive(-fx-accent, 70%); -fx-font-weight: bold;")
                    .otherwise(""));
            return row;
        });
        table.setSkin(new TableViewSkin<>(table) {
            {
                getVirtualFlow().positionProperty().addListener(observable -> table.requestLayout());
            }

            @Override
            protected void layoutChildren(double x, double y, double width, double height) {
                super.layoutChildren(x, y, width, height);
                var header = getTableHeaderRow();
                countdownHeader.setLayoutY(header.getLayoutY());
                countdownHeader.setPrefHeight(header.getHeight());
                var flow = getVirtualFlow();
                flow.layout();
                int index = activeRow.get();
                renderedActiveRow.set(index < 0 ? null : flow.getVisibleCell(index));
            }
        });
        activeRow.addListener(observable -> table.requestLayout());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(196);
        table.setPlaceholder(new Label("No exercises to run"));
        table.setAccessibleText("Exercises to run");
        return table;
    }

    private void trackProgressPosition(
            IntegerProperty activeRow, ObjectProperty<TableRow<ExerciseRow>> renderedActiveRow,
            Pane lane, StackPane progress, Label countdownHeader
    ) {
        DoubleProperty position = new SimpleDoubleProperty(-1);
        progress.translateYProperty().bind(position);
        progress.visibleProperty().bind(countdownHeader.visibleProperty().and(position.greaterThanOrEqualTo(0)));
        renderedActiveRow.addListener((observable, previous, row) -> {
            position.unbind();
            if (row == null) {
                position.set(-1);
                return;
            }
            position.bind(Bindings.createDoubleBinding(() -> {
                if (row.getIndex() != activeRow.get() || row.getScene() == null
                        || row.getScene() != lane.getScene() || !row.isVisible()) {
                    return -1.0;
                }
                var bounds = lane.sceneToLocal(row.localToScene(row.getLayoutBounds()));
                double y = bounds.getMinY() + (bounds.getHeight() - progress.getHeight()) / 2;
                return y >= 0 && y + progress.getHeight() <= lane.getHeight() ? y : -1;
            }, activeRow, row.indexProperty(), row.sceneProperty(), row.visibleProperty(), row.localToSceneTransformProperty(),
                    row.layoutBoundsProperty(), lane.sceneProperty(), lane.localToSceneTransformProperty(),
                    lane.heightProperty(), progress.heightProperty()));
        });
    }

    private TableColumn<ExerciseRow, String> detailColumn(String title, int width, Function<ExerciseRow, String> value) {
        TableColumn<ExerciseRow, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private void updatePreview(TableView<ExerciseRow> preview, List<RehabilitationExercise> exercises) {
        List<ExerciseRow> rows = new ArrayList<>(exercises.size());
        for (int index = 0; index < exercises.size(); index++) {
            rows.add(exerciseRow(index, exercises.get(index)));
        }
        preview.getItems().setAll(rows);
    }

    private ExerciseRow exerciseRow(int index, RehabilitationExercise exercise) {
        String[] details = exerciseController.getExerciseRow(exercise);
        String type = exercise.getGoal().type() == ExerciseGoal.Type.DURATION ? "Duration" : "Repetitions";
        return new ExerciseRow(index, details[0], details[1], type, details[2], details[3] + "/10", details[4]);
    }

    private record ExerciseRow(
            int index, String name, String district, String goalType, String target, String intensity, String maxHeartRate
    ) {}

    private <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }
}
