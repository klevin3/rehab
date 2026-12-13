package ui.session;

import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleListProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TitledPane;
import javafx.scene.control.skin.TableViewSkin;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import ui.ExerciseCatalogController;
import ui.ClinicalTagsView;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

public final class ExerciseProgressPane extends TitledPane {
    private record ExerciseRow(RehabilitationExercise exercise) {}

    private static final ExerciseRow ADD_ROW = new ExerciseRow(null);
    private static final String PROGRESS_HEADER_STYLE = "-fx-background-color: -fx-inner-border, -fx-body-color; "
            + "-fx-background-insets: 0, 1; -fx-font-weight: bold;";

    private final IntegerProperty activeRow = new SimpleIntegerProperty(-1);
    private final ObjectProperty<TableRow<ExerciseRow>> renderedActiveRow = new SimpleObjectProperty<>();
    private final Label countdownHeader = new Label();
    private final Label remainingTime = new Label();
    private final Label strategyValue = new Label();
    private final Button doneButton = new Button("Done");
    private final Button skipButton = new Button("Skip");
    private final Button skipModuleButton = new Button("Skip module");
    private final Label upcomingExerciseMessage = new Label();
    private final ObservableList<RehabilitationExercise> catalogExercises = FXCollections.observableArrayList();
    private final ObjectProperty<RehabilitationExercise> selectedExercise = new SimpleObjectProperty<>();
    private final SimpleListProperty<RehabilitationExercise> exerciseListSource = new SimpleListProperty<>();
    private final TableView<ExerciseRow> exerciseTable;

    // Binds the exercise list and owns its progress and upcoming-exercise controls.
    ExerciseProgressPane(ObservableObjectValue<ObservableList<RehabilitationExercise>> exercises,
                         ObservableValue<ExerciseProgress> progress, Runnable onDone, Runnable onSkip,
                         Runnable onSkipModule,
                         ObjectProperty<SessionState> sessionState, SessionMonitorController sessionController,
                         ObservableObjectValue<TherapyProtocol> additionProtocol) {
        exerciseTable = createExerciseTable(progress, sessionController);
        exerciseListSource.bind(exercises);
        Runnable refreshTableRows = () -> refreshTableRows(
                exerciseListSource.get(), additionProtocol.getValue() != null);
        exerciseListSource.addListener((ListChangeListener<RehabilitationExercise>) change -> refreshTableRows.run());
        additionProtocol.addListener((observable, old, current) -> {
            selectedExercise.set(null);
            refreshTableRows.run();
        });
        sessionState.addListener((observable, old, current) -> exerciseTable.refresh());
        refreshTableRows.run();
        countdownHeader.setAlignment(Pos.CENTER);
        countdownHeader.setStyle(PROGRESS_HEADER_STYLE);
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
        skipButton.setStyle("-fx-padding: 1 4;");
        skipButton.setAccessibleText("Skip current exercise");
        skipButton.setVisible(false);
        skipButton.managedProperty().bind(skipButton.visibleProperty());
        skipButton.setOnAction(event -> onSkip.run());
        skipModuleButton.setAccessibleText("Skip the active therapy module");
        skipModuleButton.setVisible(false);
        skipModuleButton.managedProperty().bind(skipModuleButton.visibleProperty());
        skipModuleButton.setOnAction(event -> onSkipModule.run());
        countdownHeader.visibleProperty().bind(countdownHeader.textProperty().isNotEmpty());
        StackPane progressDisplay = new StackPane(remainingTime, doneButton);
        HBox progressCell = new HBox(4, progressDisplay, skipButton);
        progressCell.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(progressDisplay, Priority.ALWAYS);
        Pane countdownLane = new Pane(countdownHeader, progressCell);
        countdownLane.setMinWidth(96);
        countdownLane.setMaxWidth(96);
        countdownHeader.prefWidthProperty().bind(countdownLane.widthProperty());
        progressCell.prefWidthProperty().bind(countdownLane.widthProperty());
        progressCell.prefHeightProperty().bind(countdownHeader.heightProperty());
        trackProgressPosition(countdownLane, progressCell);
        Pane strategyLane = createStrategyLane(progressCell, progress, sessionState);
        HBox exerciseList = new HBox(3, exerciseTable, countdownLane, strategyLane);
        HBox.setHgrow(exerciseTable, Priority.ALWAYS);
        VBox.setVgrow(exerciseList, Priority.ALWAYS);

        Button undo = new Button("↶");
        undo.getStyleClass().add("history-arrow-button");
        undo.setAccessibleText("Undo");
        undo.setTooltip(new Tooltip("Undo"));
        Button redo = new Button("↷");
        redo.getStyleClass().add("history-arrow-button");
        redo.setAccessibleText("Redo");
        redo.setTooltip(new Tooltip("Redo"));
        additionProtocol.addListener((observable, old, protocol) ->
                connectHistoryButtons(undo, redo, protocol, sessionController, sessionState, progress));
        connectHistoryButtons(undo, redo, additionProtocol.getValue(), sessionController, sessionState, progress);
        HBox historyControls = new HBox(8, undo, redo);
        historyControls.setAlignment(Pos.CENTER_LEFT);
        historyControls.visibleProperty().bind(undo.visibleProperty().or(redo.visibleProperty()));
        historyControls.managedProperty().bind(historyControls.visibleProperty());
        upcomingExerciseMessage.setWrapText(true);
        upcomingExerciseMessage.visibleProperty().bind(upcomingExerciseMessage.textProperty().isNotEmpty());
        upcomingExerciseMessage.managedProperty().bind(upcomingExerciseMessage.visibleProperty());

        setText("Exercises to run");
        setContent(new VBox(8, upcomingExerciseMessage, exerciseList,
                new HBox(8, skipModuleButton), historyControls));
        setCollapsible(false);
        setMaxHeight(Double.MAX_VALUE);
        visibleProperty().bind(Bindings.isNotNull(exercises));
        managedProperty().bind(visibleProperty());

        doneButton.setVisible(false);
        doneButton.setOnAction(event -> onDone.run());
        progress.addListener((observable, old, current) -> renderProgress(current));
        renderProgress(progress.getValue());
    }

    private void connectHistoryButtons(Button undo, Button redo, TherapyProtocol protocol,
                                       SessionMonitorController sessionController,
                                       ObservableValue<SessionState> sessionState,
                                       ObservableValue<ExerciseProgress> progress) {
        undo.visibleProperty().unbind();
        redo.visibleProperty().unbind();
        undo.disableProperty().unbind();
        redo.disableProperty().unbind();
        if (protocol == null) {
            undo.setVisible(false);
            redo.setVisible(false);
            undo.setOnAction(null);
            redo.setOnAction(null);
            return;
        }
        var executor = sessionController.executorFor(protocol);
        undo.visibleProperty().bind(executor.isUndoStackNotEmptyProperty());
        redo.visibleProperty().bind(executor.isRedoStackNotEmptyProperty());
        undo.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !sessionController.canUndo(protocol), executor.nextUndoCommandProperty(),
                sessionState, progress, protocol.getExercises(), protocol.getComponents()));
        redo.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !sessionController.canRedo(protocol), executor.nextRedoCommandProperty(),
                sessionState, progress, protocol.getExercises(), protocol.getComponents()));
        undo.setOnAction(event -> {
            if (sessionController.undo(protocol)) {
                upcomingExerciseMessage.setText("Exercise change undone.");
            }
        });
        redo.setOnAction(event -> {
            if (sessionController.redo(protocol)) {
                upcomingExerciseMessage.setText("Exercise change redone.");
            }
        });
    }

    private Pane createStrategyLane(HBox progressCell, ObservableValue<ExerciseProgress> progress,
                                    ObservableValue<SessionState> sessionState) {
        var finishedCircuit = Bindings.createBooleanBinding(
                () -> sessionState.getValue() instanceof FinishedState && progress.getValue().totalCycles() > 0,
                sessionState, progress);
        Label strategyHeader = new Label();
        strategyHeader.textProperty().bind(Bindings.createStringBinding(() -> {
            SessionState state = sessionState.getValue();
            return state.isActive() || finishedCircuit.get() ? state.run().strategyColumnLabel() : "";
        }, sessionState, finishedCircuit));
        strategyHeader.setAlignment(Pos.CENTER);
        strategyHeader.setStyle(PROGRESS_HEADER_STYLE);
        strategyHeader.layoutYProperty().bind(countdownHeader.layoutYProperty());
        strategyHeader.prefHeightProperty().bind(countdownHeader.heightProperty());

        strategyValue.setAlignment(Pos.CENTER);
        strategyValue.setStyle("-fx-font-weight: bold;");
        strategyValue.translateYProperty().bind(Bindings.when(finishedCircuit)
                .then(strategyHeader.layoutYProperty().add(strategyHeader.heightProperty()))
                .otherwise(progressCell.translateYProperty()));
        strategyValue.prefHeightProperty().bind(progressCell.heightProperty());
        strategyValue.visibleProperty().bind(progressCell.visibleProperty().or(finishedCircuit)
                .and(strategyValue.textProperty().isNotEmpty()));

        Pane strategyLane = new Pane(strategyHeader, strategyValue);
        strategyLane.setMinWidth(84);
        strategyLane.setMaxWidth(84);
        strategyHeader.prefWidthProperty().bind(strategyLane.widthProperty());
        strategyValue.prefWidthProperty().bind(strategyLane.widthProperty());
        strategyLane.visibleProperty().bind(strategyHeader.textProperty().isNotEmpty());
        strategyLane.managedProperty().bind(strategyLane.visibleProperty());
        return strategyLane;
    }

    // Redraws the cells after catalog edits update exercise details.
    void refreshExercises(List<RehabilitationExercise> exercises) {
        selectedExercise.set(null);
        catalogExercises.setAll(exercises);
        exerciseTable.refresh();
    }

    // Updates the visibility and enabled state of Done and Skip.
    void renderActions(SessionState state) {
        var visible = state.visibleActions();
        doneButton.setVisible(visible.contains(Action.DONE));
        doneButton.setDisable(!state.isActionEnabled(Action.DONE));
        skipButton.setVisible(visible.contains(Action.SKIP));
        skipButton.setDisable(!state.isActionEnabled(Action.SKIP));
        skipModuleButton.setVisible(visible.contains(Action.SKIP_MODULE));
        skipModuleButton.setDisable(!state.isActionEnabled(Action.SKIP_MODULE));
    }

    // Updates the countdown and scrolls the active exercise into view when it changes.
    private void renderProgress(ExerciseProgress progress) {
        int seconds = progress.remainingSeconds().orElse(-1);
        remainingTime.setText(seconds < 0 || progress.adjustedDuration().isPresent() ? "" : formatCountdown(seconds));
        renderStrategyValue(progress);
        countdownHeader.setText(progress.repetitionGoal() ? "Repetitions" : (seconds >= 0 ? "Time left" : ""));

        int index = progress.index();
        if (index >= 0 && index != activeRow.get()) {
            exerciseTable.scrollTo(index);
        }
        activeRow.set(index);
        if (index >= 0) {
            exerciseTable.getSelectionModel().clearAndSelect(index);
        } else {
            exerciseTable.getSelectionModel().clearSelection();
        }
    }

    private void renderStrategyValue(ExerciseProgress progress) {
        if (progress.totalCycles() > 0) {
            strategyValue.setAccessibleText("Completed cycles");
            strategyValue.setText("%d/%d".formatted(progress.completedCycles(), progress.totalCycles()));
        } else if (progress.restSeconds() > 0) {
            strategyValue.setAccessibleText("Rest time left");
            strategyValue.setText(formatCountdown(progress.restSeconds()));
        } else if (progress.adjustedDuration().isPresent()) {
            strategyValue.setAccessibleText("Adjusted duration remaining");
            strategyValue.setText(formatCountdown(progress.remainingSeconds().getAsInt()));
        } else if (progress.adjustedIntensity().isPresent()) {
            strategyValue.setAccessibleText("Adjusted intensity");
            strategyValue.setText(progress.adjustedIntensity().getAsInt() + "/" + ExerciseIntensityLimits.MAX_INTENSITY);
        } else {
            strategyValue.setText("");
        }
    }

    private static String formatCountdown(int seconds) {
        return "%02d:%02d".formatted(seconds / 60, seconds % 60);
    }

    private void refreshTableRows(List<RehabilitationExercise> exercises, boolean showAddRow) {
        var rows = new ArrayList<ExerciseRow>();
        if (exercises != null) {
            for (var exercise : exercises) {
                rows.add(new ExerciseRow(exercise));
            }
        }
        if (showAddRow) {
            rows.add(ADD_ROW);
        }
        exerciseTable.getItems().setAll(rows);
        int index = activeRow.get();
        if (index >= 0 && exercises != null && index < exercises.size()) {
            exerciseTable.getSelectionModel().clearAndSelect(index);
        }
    }

    // Redraws the changed sequence while restoring the exact active exercise progress snapshot.
    private void refreshAfterRemoval(ExerciseProgress activeProgress) {
        exerciseTable.refresh();
        renderProgress(activeProgress);
    }

    // Creates the exercise columns and highlights the active row.
    private TableView<ExerciseRow> createExerciseTable(
            ObservableValue<ExerciseProgress> progress,
            SessionMonitorController sessionController
    ) {
        TableView<ExerciseRow> table = new TableView<>();
        table.setFocusTraversable(false);
        var position = new TableColumn<ExerciseRow, ExerciseRow>("#");
        position.setPrefWidth(35);
        position.setSortable(false);
        position.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        position.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(ExerciseRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null || item == ADD_ROW ? null : Integer.toString(getIndex() + 1));
            }
        });
        TableColumn<ExerciseRow, ExerciseRow> actionColumn = new TableColumn<>("Action");
        actionColumn.setPrefWidth(90);
        actionColumn.setSortable(false);
        actionColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button add = new Button("Add");
            private final Button remove = new Button("Remove");

            {
                add.getStyleClass().add("session-add-button");
                add.setAccessibleText("Add the selected exercise to the protocol");
                add.setTooltip(new Tooltip("Add selected exercise"));
                add.disableProperty().bind(selectedExercise.isNull());
                add.setOnAction(event -> {
                    var result = sessionController.addUpcomingExercise(selectedExercise.get());
                    upcomingExerciseMessage.setText(result.message());
                    if (result.successful()) {
                        selectedExercise.set(null);
                    }
                });
                remove.setStyle("-fx-padding: 2 6; -fx-font-size: 11px;");
                remove.setAccessibleText("Remove upcoming exercise");
                remove.setOnAction(event -> {
                    int index = getIndex();
                    if (index < 0 || index >= getTableView().getItems().size()) {
                        upcomingExerciseMessage.setText("The selected exercise is no longer in the session plan.");
                        return;
                    }
                    RehabilitationExercise selected = getTableView().getItems().get(index).exercise();
                    ExerciseProgress activeProgress = progress.getValue();
                    var result = sessionController.removeUpcomingExercise(index, selected);
                    upcomingExerciseMessage.setText(result.message());
                    if (result.successful()) {
                        refreshAfterRemoval(activeProgress);
                    }
                });
            }

            @Override
            protected void updateItem(ExerciseRow row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) {
                    setGraphic(null);
                    return;
                }
                if (row == ADD_ROW) {
                    setGraphic(add);
                    return;
                }
                boolean removable = sessionController.canRemoveUpcomingExercise(getIndex(), row.exercise());
                setGraphic(removable ? remove : null);
            }
        });
        table.getColumns().setAll(List.of(
                position,
                exerciseNameColumn(),
                detailColumn("District", 90,
                        exercise -> ExerciseCatalogController.formatDistrict(exercise.getAnatomicalDistrict())),
                detailColumn("Goal type", 79,
                        exercise -> exercise.getGoal().type() == ExerciseGoal.Type.DURATION ? "Duration" : "Repetitions"),
                detailColumn("Target", 64, exercise -> ExerciseCatalogController.formatGoal(exercise.getGoal())),
                detailColumn("Target intensity", 94, exercise -> exercise.getTargetIntensity() + "/10"),
                detailColumn("Maximum safe heart rate", 148,
                        exercise -> ExerciseCatalogController.formatHeartRate(exercise.getMaxSafeHeartRateBpm())),
                actionColumn));
        table.setRowFactory(view -> {
            TableRow<ExerciseRow> row = new TableRow<>();
            var active = row.emptyProperty().not()
                    .and(row.indexProperty().isEqualTo(activeRow));
            row.styleProperty().bind(Bindings.when(active)
                    .then("-fx-background: #99D5CF; -fx-font-weight: bold;")
                    .otherwise(""));
            return row;
        });
        table.getSelectionModel().selectedIndexProperty().addListener((observable, previous, selected) -> {
            if (selected.intValue() >= 0 && selected.intValue() != activeRow.get()) {
                table.getSelectionModel().clearSelection();
            }
        });
        table.setSkin(new TableViewSkin<>(table) {
            {
                getVirtualFlow().positionProperty().addListener(observable -> table.requestLayout());
            }

            // Aligns the countdown header and finds the visible row for the active exercise.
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
        activeRow.addListener(observable -> table.refresh());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(196);
        table.setPlaceholder(new Label("No exercises to run"));
        table.setAccessibleText("Exercises to run");
        return table;
    }

    // Keeps the timer and buttons aligned with the active row while it is visible.
    private void trackProgressPosition(Pane lane, HBox progress) {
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

    // Creates a non-sortable column that formats one detail from each exercise.
    private TableColumn<ExerciseRow, String> detailColumn(
            String title, int width, Function<RehabilitationExercise, String> value
    ) {
        TableColumn<ExerciseRow, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(cell -> {
            ExerciseRow row = cell.getValue();
            if (row == ADD_ROW) {
                return Bindings.createStringBinding(() -> {
                    RehabilitationExercise exercise = selectedExercise.get();
                    return exercise == null ? null : value.apply(exercise);
                }, selectedExercise);
            }
            return new ReadOnlyStringWrapper(value.apply(row.exercise()));
        });
        return column;
    }

    private TableColumn<ExerciseRow, ExerciseRow> exerciseNameColumn() {
        var column = new TableColumn<ExerciseRow, ExerciseRow>("Name");
        column.setPrefWidth(190);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        column.setCellFactory(ignored -> new TableCell<>() {
            private SessionExercisePicker picker;

            @Override
            protected void updateItem(ExerciseRow row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) {
                    setGraphic(null);
                    setTooltip(null);
                } else if (row == ADD_ROW) {
                    if (picker == null) {
                        picker = new SessionExercisePicker(catalogExercises, selectedExercise);
                    }
                    setGraphic(picker);
                    setTooltip(null);
                } else {
                    RehabilitationExercise exercise = row.exercise();
                    Label name = new Label(exercise.name());
                    setGraphic(new VBox(1, name, new ClinicalTagsView(exercise)));
                    setTooltip(new Tooltip(exercise.getClinicalTagsDescription()));
                }
            }
        });
        return column;
    }
}
