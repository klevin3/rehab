package ui;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import Session.SessionContext;
import Session.SessionStatus;
import java.util.List;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ListProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleListProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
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
import medsim.ClinicalProfileType;

public class SessionMonitorPanel extends ScrollPane {
    private final SessionMonitorController sessionController;

    private final Label status = new Label("Idle");
    private final Label protocolName = new Label("None");
    private final Label currentExercise = new Label("None");
    private final Label patientProfile = new Label("None");
    private final Label telemetryStatus = new Label("Not running");
    private final Label sessionMessage = new Label();
    private final TelemetryPanel telemetry;

    private final RadioButton singleMode = new RadioButton("Single");
    private final RadioButton protocolMode = new RadioButton("Protocol");
    private final ComboBox<RehabilitationExercise> exerciseChoices = new ComboBox<>();
    private final ComboBox<TherapyProtocol> protocolChoices = new ComboBox<>();
    private final ObjectProperty<ClinicalProfileType> selectedProtocolProfile = new SimpleObjectProperty<>();
    private final ComboBox<ClinicalProfileType> profileChoices = new ComboBox<>(
            FXCollections.observableArrayList(ClinicalProfileType.values()));
    private final VBox modeSelection = new VBox(6);

    private final Button startSession = createSessionButton("Start");
    private final Button pauseSession = createSessionButton("Pause");
    private final Button skipSession = createSessionButton("Skip");
    private final Button resumeSession = createSessionButton("Resume");
    private final Button endSession = createSessionButton("End");
    private final Button newSession = createSessionButton("New Session");

    private final IntegerProperty activeRow = new SimpleIntegerProperty(-1);
    private final Label countdownHeader = new Label();
    private final Label remainingTime = new Label();
    private final Button doneButton = new Button("Done");
    private final ObservableList<RehabilitationExercise> singleExercisePreview = FXCollections.observableArrayList();
    private final ListProperty<RehabilitationExercise> selectedProtocolExercises =
            new SimpleListProperty<>(FXCollections.emptyObservableList());
    private final ObjectProperty<TableRow<RehabilitationExercise>> renderedActiveRow = new SimpleObjectProperty<>();
    private final TableView<RehabilitationExercise> preview =
            createPreviewTable(activeRow, renderedActiveRow, countdownHeader);
    private final TitledPane previewPane;

    public SessionMonitorPanel(
            ExerciseCatalog catalog,
            SessionMonitorController sessionController
    ) {
        this.sessionController = sessionController;
        telemetry = new TelemetryPanel(sessionController.telemetrySampleProperty());

        GridPane sessionStatus = createStatusGrid();
        TitledPane modePane = createModePane();
        previewPane = createPreviewPane();
        sessionMessage.setWrapText(true);
        sessionMessage.visibleProperty().bind(sessionMessage.textProperty().isNotEmpty());
        sessionMessage.managedProperty().bind(sessionMessage.visibleProperty());

        bindModeSelectionAvailability();
        bindStartButtonVisibility();
        bindPauseButtonVisibility();
        bindSkipButtonVisibility();
        bindDoneButtonVisibility();
        bindResumeButtonVisibility();
        bindEndButtonVisibility();
        bindNewSessionButtonVisibility();
        bindSessionStatus();
        registerHandlers();
        refreshSessionButtons();

        Runnable refreshExercises = () -> {
            refreshChoices(exerciseChoices, catalog.getExercises());
            refreshSelectedMode();
            preview.refresh();
        };
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();

        TitledPane monitor = new TitledPane("Session Monitor",
                new VBox(12, sessionStatus, modePane, telemetry, sessionMessage, previewPane));
        monitor.setCollapsible(false);
        setContent(monitor);
        setFitToWidth(true);
    }

    private void registerHandlers() {
        singleMode.setOnAction(event -> singleModePress(true));
        protocolMode.setOnAction(event -> protocolModePress(true));
        exerciseChoices.valueProperty().addListener((observable, old, current) -> refreshSelectedMode());
        protocolChoices.valueProperty().addListener((observable, old, current) -> {
            selectedProtocolExercises.set(current == null ? FXCollections.emptyObservableList() : current.getExercises());
            if (current == null) {
                selectedProtocolProfile.unbind();
                selectedProtocolProfile.set(null);
            } else {
                selectedProtocolProfile.bind(current.targetProfileProperty());
            }
        });
        selectedProtocolExercises.addListener((ListChangeListener<RehabilitationExercise>) change -> refreshSelectedMode());
        selectedProtocolProfile.addListener((observable, old, current) -> refreshSelectedMode());
        profileChoices.valueProperty().addListener((observable, old, current) -> refreshSelectedMode());

        pauseSession.setOnAction(event -> sessionController.pauseSession());//when Pause button is pressed
        skipSession.setOnAction(event -> sessionController.skipActiveExercise());//when Skip button is pressed
        resumeSession.setOnAction(event -> sessionController.resumeSession());//when Resume button is pressed
        endSession.setOnAction(event -> sessionController.endSession());//when End button is pressed
        newSession.setOnAction(event -> sessionController.newSession());//when newSession in pressed
        doneButton.setOnAction(event -> sessionController.skipActiveExercise());//when Done button is pressed
        startSession.setOnAction(event -> startButtonPress());//when Start button is pressed

        sessionController.sessionStateProperty().addListener((observable, old, current) -> {
            switch (current) {
                case RUNNING -> {
                    if (old == SessionStatus.PAUSED) {
                        telemetryStatus.setText("Running");
                        refreshSessionButtons();
                    } else {
                        showStartedSession(sessionController.getCurrentSession());
                    }
                }
                case PAUSED -> {
                    telemetryStatus.setText("Paused");
                    refreshSessionButtons();
                }
                case ENDED -> showEndedSession();
                case COMPLETED -> showCompletedSession();
                case IDLE -> showIdleSession();
            }
        });
        sessionController.activeExerciseIndexProperty().addListener((observable, old, index) -> {
            if (index.intValue() >= 0 && sessionController.sessionStateProperty().get() == SessionStatus.RUNNING) {
                refreshActiveExercise(sessionController.getCurrentSession());
                sessionMessage.setText("");
            }
        });
        sessionController.telemetrySampleProperty().addListener((observable, old, sample) -> {
            if (sample != null) {
                refreshActiveExercise(sessionController.getCurrentSession());
            }
        });
    }

    private void bindModeSelectionAvailability() {//when mode selection in visible
        var state = sessionController.sessionStateProperty();
        modeSelection.disableProperty().bind(state.isNotEqualTo(SessionStatus.IDLE));
    }

    private void singleModePress(boolean openDropdown) {//when single mode is selected
        RehabilitationExercise exercise = exerciseChoices.getValue();
        if (exercise == null) {
            singleExercisePreview.clear();
        } else if (singleExercisePreview.isEmpty() || singleExercisePreview.get(0) != exercise) {
            singleExercisePreview.setAll(exercise);
        }
        preview.setItems(singleExercisePreview);
        previewPane.setVisible(exercise != null);

        String message = "";
        if (exerciseChoices.getItems().isEmpty()) {
            message = "No exercises in the catalog.";
        } else if (exercise != null && profileChoices.getValue() == null) {
            message = "Select a patient profile to start.";
        }
        sessionMessage.setText(message);

        if (openDropdown) {
            showChoices(exerciseChoices);
        }
    }

    private void protocolModePress(boolean openDropdown) {//when protocol mode is selected
        TherapyProtocol protocol = protocolChoices.getValue();
        preview.setItems(selectedProtocolExercises.get());
        previewPane.setVisible(protocol != null);

        String message = "";
        if (protocolChoices.getItems().isEmpty()) {
            message = "No therapy protocols available.";
        } else if (protocol != null && protocol.getTargetProfile() == null) {
            message = "Assign a target patient profile to the protocol first";
        } else if (protocol != null && !protocol.hasExercises()) {
            message = "Add at least one exercise to the protocol before starting it";
        }
        sessionMessage.setText(message);

        if (openDropdown) {
            showChoices(protocolChoices);
        }
    }

    private void bindStartButtonVisibility() {//when Start button is visible
        var state = sessionController.sessionStateProperty();
        var sessionIdle = state.isEqualTo(SessionStatus.IDLE);
        var singleReady = singleMode.selectedProperty()
                .and(exerciseChoices.valueProperty().isNotNull())
                .and(profileChoices.valueProperty().isNotNull());
        var protocolReady = protocolMode.selectedProperty()
                .and(protocolChoices.valueProperty().isNotNull())
                .and(selectedProtocolExercises.emptyProperty().not())
                .and(selectedProtocolProfile.isNotNull());
        startSession.visibleProperty().bind(sessionIdle.and(singleReady.or(protocolReady)));
        startSession.disableProperty().bind(startSession.visibleProperty().not());
    }

    private void startButtonPress() {//when Start button is pressed
        try {
            if (singleMode.isSelected()) {
                sessionController.startExerciseSession(exerciseChoices.getValue(), profileChoices.getValue());//start single session
            } else {
                sessionController.startProtocolSession(protocolChoices.getValue());//start protocol session
            }
        } catch (IllegalStateException exception) {
            sessionMessage.setText(exception.getMessage());
        }
    }

    private void bindPauseButtonVisibility() {//when Pause button is visible
        var state = sessionController.sessionStateProperty();
        pauseSession.visibleProperty().bind(state.isEqualTo(SessionStatus.RUNNING));
    }

    private void bindSkipButtonVisibility() {//when Skip button is visible
        var state = sessionController.sessionStateProperty();
        skipSession.visibleProperty().bind(state.isEqualTo(SessionStatus.RUNNING));
    }

    private void bindDoneButtonVisibility() {//when Done button is visible
        var state = sessionController.sessionStateProperty();
        var running = state.isEqualTo(SessionStatus.RUNNING);
        doneButton.visibleProperty().bind(Bindings.createBooleanBinding(() -> {
            var current = state.get();
            if (current != SessionStatus.RUNNING && current != SessionStatus.PAUSED) {
                return false;
            }
            SessionContext session = sessionController.getCurrentSession();
            return session != null && session.hasActiveRepetitionGoal();
        }, state, sessionController.activeExerciseIndexProperty()));
        doneButton.disableProperty().bind(running.not());
    }

    private void bindResumeButtonVisibility() {//when Resume button is visible
        var state = sessionController.sessionStateProperty();
        resumeSession.visibleProperty().bind(state.isEqualTo(SessionStatus.PAUSED));
    }

    private void bindEndButtonVisibility() {//when End button is visible
        var state = sessionController.sessionStateProperty();
        endSession.visibleProperty().bind(state.isEqualTo(SessionStatus.RUNNING).or(state.isEqualTo(SessionStatus.PAUSED)));
    }

    private void bindNewSessionButtonVisibility() {//when newSession button is visible
        var state = sessionController.sessionStateProperty();
        newSession.visibleProperty().bind(state.isEqualTo(SessionStatus.ENDED).or(state.isEqualTo(SessionStatus.COMPLETED)));
    }

    private void bindSessionStatus() {//state label binding
        var state = sessionController.sessionStateProperty();
        status.textProperty().bind(Bindings.createStringBinding(() -> switch (state.get()) {
            case RUNNING -> sessionController.getCurrentSession().getPreparedProtocol() == null
                    ? "In progress" : "Protocol in progress";
            case PAUSED -> "Paused";
            case COMPLETED -> "Completed";
            case ENDED -> "Ended";
            case IDLE -> "Idle";
        }, state));
    }

    private void showStartedSession(SessionContext session) {
        TherapyProtocol activeProtocol = session.getPreparedProtocol();
        protocolName.setText(activeProtocol == null ? "None" : activeProtocol.name());
        currentExercise.setText(session.getActiveExercise().name());
        patientProfile.setText(session.getProfileType().toString());
        telemetryStatus.setText("Running");
        updateActiveRow(session);
        refreshSessionButtons();
    }

    private void refreshSelectedMode() {
        var state = sessionController.sessionStateProperty().get();
        if (state == SessionStatus.RUNNING || state == SessionStatus.PAUSED) {
            sessionMessage.setText("");
        } else if (singleMode.isSelected()) {
            singleModePress(false);
        } else if (protocolMode.isSelected()) {
            protocolModePress(false);
        } else {
            preview.setItems(FXCollections.emptyObservableList());
            previewPane.setVisible(false);
            sessionMessage.setText("");
        }
    }

    private GridPane createStatusGrid() {
        GridPane sessionStatus = new GridPane();
        sessionStatus.setHgap(24);
        sessionStatus.setVgap(6);
        sessionStatus.addRow(0, new Label("Status"), status);
        sessionStatus.addRow(1, new Label("Protocol"), protocolName);
        sessionStatus.addRow(2, new Label("Current exercise"), currentExercise);
        sessionStatus.addRow(3, new Label("Patient profile"), patientProfile);
        sessionStatus.addRow(4, new Label("Telemetry simulation"), telemetryStatus);
        return sessionStatus;
    }

    private TitledPane createModePane() {
        ToggleGroup modes = new ToggleGroup();
        singleMode.setToggleGroup(modes);
        protocolMode.setToggleGroup(modes);
        singleMode.setMinWidth(68);
        protocolMode.setMinWidth(68);

        exerciseChoices.setPrefWidth(150);
        exerciseChoices.setAccessibleText("Single exercise");
        // tell the user what the box is for, also when it is empty
        exerciseChoices.setPromptText("Select an exercise");
        exerciseChoices.setPlaceholder(new Label("No exercises in the catalog"));
        protocolChoices.setPrefWidth(150);
        protocolChoices.setAccessibleText("Therapy protocol");
        protocolChoices.setPromptText("Select a protocol");
        protocolChoices.setPlaceholder(new Label("No protocols created yet"));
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
        HBox sessionActions = new HBox(
                8, startSession, pauseSession, skipSession, resumeSession, endSession, newSession);
        sessionActions.setAlignment(Pos.CENTER_RIGHT);
        modeSelection.getChildren().setAll(singleRow, protocolRow);
        BorderPane modeContent = new BorderPane(modeSelection);
        modeContent.setRight(sessionActions);
        BorderPane.setAlignment(sessionActions, Pos.CENTER_RIGHT);
        BorderPane.setMargin(sessionActions, new Insets(0, 0, 0, 12));
        TitledPane modePane = new TitledPane("Mode", modeContent);
        modePane.setCollapsible(false);
        return modePane;
    }

    private TitledPane createPreviewPane() {
        countdownHeader.setAlignment(Pos.CENTER);
        countdownHeader.setStyle("-fx-background-color: -fx-inner-border, -fx-body-color; "
                + "-fx-background-insets: 0, 1; -fx-font-weight: bold;");
        remainingTime.setAlignment(Pos.CENTER);
        remainingTime.setAccessibleText("Time left");
        remainingTime.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        remainingTime.setStyle("-fx-font-weight: bold;");
        remainingTime.visibleProperty().bind(remainingTime.textProperty().isNotEmpty());
        remainingTime.managedProperty().bind(remainingTime.visibleProperty());
        doneButton.setMinSize(0, 0);
        doneButton.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        doneButton.setStyle("-fx-padding: 1 4;");
        doneButton.setAccessibleText("Complete exercise");
        doneButton.managedProperty().bind(doneButton.visibleProperty());
        countdownHeader.visibleProperty().bind(countdownHeader.textProperty().isNotEmpty());
        StackPane progress = new StackPane(remainingTime, doneButton);
        Pane countdownLane = new Pane(countdownHeader, progress);
        countdownLane.setMinWidth(96);
        countdownLane.setMaxWidth(96);
        countdownHeader.prefWidthProperty().bind(countdownLane.widthProperty());
        progress.prefWidthProperty().bind(countdownLane.widthProperty());
        progress.prefHeightProperty().bind(countdownHeader.heightProperty());
        trackProgressPosition(activeRow, renderedActiveRow, countdownLane, progress, countdownHeader);
        HBox exerciseList = new HBox(3, preview, countdownLane);
        HBox.setHgrow(preview, Priority.ALWAYS);
        TitledPane pane = new TitledPane("Exercises to run", exerciseList);
        pane.setCollapsible(false);
        pane.managedProperty().bind(pane.visibleProperty());
        return pane;
    }

    private void updateActiveRow(SessionContext session) {
        int index = session.getActiveExerciseIndex();
        int seconds = session.getActiveExerciseRemainingSeconds().orElse(-1);
        boolean repetitionGoal = session.hasActiveRepetitionGoal();
        remainingTime.setText(seconds < 0 ? "" : "%02d:%02d".formatted(seconds / 60, seconds % 60));
        countdownHeader.setText(repetitionGoal ? "Repetitions" : (seconds >= 0 ? "Time left" : ""));
        if (index >= 0 && index != activeRow.get()) {
            preview.scrollTo(index);
        }
        activeRow.set(index);
    }

    private void refreshSessionButtons() {
        var state = sessionController.sessionStateProperty().get();
        if (state == SessionStatus.RUNNING || state == SessionStatus.PAUSED) {
            previewPane.setVisible(true);
            sessionMessage.setText("");
        }
    }

    private void refreshActiveExercise(SessionContext session) {
        RehabilitationExercise activeExercise = session.getActiveExercise();
        currentExercise.setText(activeExercise == null ? "None" : activeExercise.name());
        updateActiveRow(session);
    }

    private void showCompletedSession() {
        refreshActiveExercise(sessionController.getCurrentSession());
        telemetryStatus.setText("Not running");
        refreshSelectedMode();
    }

    private void showEndedSession() {
        SessionContext session = sessionController.getCurrentSession();
        currentExercise.setText("None");
        updateActiveRow(session);
        telemetryStatus.setText("Not running");
        sessionMessage.setText("");
        refreshSessionButtons();
        refreshSelectedMode();
    }

    private void showIdleSession() {
        protocolName.setText("None");
        currentExercise.setText("None");
        patientProfile.setText("None");
        telemetryStatus.setText("Not running");
        remainingTime.setText("");
        countdownHeader.setText("");
        activeRow.set(-1);
        sessionMessage.setText("");
        refreshSelectedMode();
    }

    private static Button createSessionButton(String text) {
        Button button = new Button(text);
        button.setMinSize(112, 44);
        button.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        button.managedProperty().bind(button.visibleProperty());
        return button;
    }

    void refreshProtocols(List<TherapyProtocol> protocols) {
        refreshChoices(protocolChoices, protocols);
        refreshSelectedMode();
    }

    private void showChoices(ComboBox<?> choices) {
        var scene = getScene();
        if (scene != null && scene.getWindow() != null && scene.getWindow().isShowing()
                && !choices.getItems().isEmpty()) {
            choices.show();
        }
    }

    private TableView<RehabilitationExercise> createPreviewTable(
            IntegerProperty activeRow, ObjectProperty<TableRow<RehabilitationExercise>> renderedActiveRow,
            Label countdownHeader
    ) {
        TableView<RehabilitationExercise> table = new TableView<>();
        var position = detailColumn("#", 35, exercise -> "");
        position.setCellFactory(column -> {
            var cell = new TableCell<RehabilitationExercise, String>();
            cell.textProperty().bind(Bindings.when(cell.emptyProperty()).then("")
                    .otherwise(cell.indexProperty().add(1).asString()));
            return cell;
        });
        table.getColumns().setAll(List.of(
                position,
                detailColumn("Name", 118, RehabilitationExercise::name),
                detailColumn("District", 90,
                        exercise -> ExerciseCatalogController.formatDistrict(exercise.getAnatomicalDistrict())),
                detailColumn("Goal type", 79,
                        exercise -> exercise.getGoal().type() == ExerciseGoal.Type.DURATION ? "Duration" : "Repetitions"),
                detailColumn("Target", 64, exercise -> ExerciseCatalogController.formatGoal(exercise.getGoal())),
                detailColumn("Target intensity", 94, exercise -> exercise.getTargetIntensity() + "/10"),
                detailColumn("Maximum safe heart rate", 148,
                        exercise -> ExerciseCatalogController.formatHeartRate(exercise.getMaxSafeHeartRateBpm()))));
        table.setRowFactory(view -> {
            TableRow<RehabilitationExercise> row = new TableRow<>();
            var active = row.emptyProperty().not().and(row.indexProperty().isEqualTo(activeRow));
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
            IntegerProperty activeRow, ObjectProperty<TableRow<RehabilitationExercise>> renderedActiveRow,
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

    private TableColumn<RehabilitationExercise, String> detailColumn(
            String title, int width, Function<RehabilitationExercise, String> value
    ) {
        TableColumn<RehabilitationExercise, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }
}
