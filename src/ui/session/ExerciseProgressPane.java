package ui.session;

import Exercise.ExerciseGoal;
import Exercise.ExerciseIntensityLimits;
import Exercise.RehabilitationExercise;
import java.util.List;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableValue;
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
    private static final String PROGRESS_HEADER_STYLE = "-fx-background-color: -fx-inner-border, -fx-body-color; "
            + "-fx-background-insets: 0, 1; -fx-font-weight: bold;";

    private final IntegerProperty activeRow = new SimpleIntegerProperty(-1);
    private final ObjectProperty<TableRow<RehabilitationExercise>> renderedActiveRow = new SimpleObjectProperty<>();
    private final Label countdownHeader = new Label();
    private final Label remainingTime = new Label();
    private final Label strategyValue = new Label();
    private final Button doneButton = new Button("Done");
    private final Button skipButton = new Button("Skip");
    private final Button skipModuleButton = new Button("Skip module");
    private final Button addUpcomingExercise = new Button("+");
    private final Label upcomingExerciseMessage = new Label();
    private final TableView<RehabilitationExercise> exerciseTable;

    // Binds the exercise list and owns its progress and upcoming-exercise controls.
    ExerciseProgressPane(ObservableObjectValue<ObservableList<RehabilitationExercise>> exercises,
                         ObservableValue<ExerciseProgress> progress, Runnable onDone, Runnable onSkip,
                         Runnable onSkipModule,
                         ObjectProperty<SessionState> sessionState, SessionMonitorController sessionController,
                         Runnable openExerciseCatalog) {
        exerciseTable = createExerciseTable(progress, sessionController);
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

        addUpcomingExercise.getStyleClass().add("session-add-button");
        addUpcomingExercise.setAccessibleText("Browse exercise catalog and add an upcoming exercise");
        addUpcomingExercise.setTooltip(new Tooltip("Add an exercise from the catalog"));
        addUpcomingExercise.setOnAction(event -> openExerciseCatalog.run());
        Button undo = new Button("↶");
        undo.getStyleClass().add("history-arrow-button");
        undo.setAccessibleText("Undo");
        undo.setTooltip(new Tooltip("Undo"));
        undo.setDisable(true);
        Button redo = new Button("↷");
        redo.getStyleClass().add("history-arrow-button");
        redo.setAccessibleText("Redo");
        redo.setTooltip(new Tooltip("Redo"));
        redo.setDisable(true);
        HBox addUpcomingControls = new HBox(8, addUpcomingExercise, undo, redo);
        addUpcomingControls.setAlignment(Pos.CENTER_LEFT);
        addUpcomingControls.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> sessionState.get().canAddUpcomingExercise(), sessionState));
        addUpcomingControls.managedProperty().bind(addUpcomingControls.visibleProperty());
        upcomingExerciseMessage.setWrapText(true);
        upcomingExerciseMessage.visibleProperty().bind(upcomingExerciseMessage.textProperty().isNotEmpty());
        upcomingExerciseMessage.managedProperty().bind(upcomingExerciseMessage.visibleProperty());

        setText("Exercises to run");
        setContent(new VBox(8, upcomingExerciseMessage, exerciseList,
                new HBox(8, skipModuleButton), addUpcomingControls));
        setCollapsible(false);
        exerciseTable.itemsProperty().bind(exercises);
        visibleProperty().bind(Bindings.isNotNull(exercises));
        managedProperty().bind(visibleProperty());

        doneButton.setVisible(false);
        doneButton.setOnAction(event -> onDone.run());
        progress.addListener((observable, old, current) -> renderProgress(current));
        renderProgress(progress.getValue());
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
    void refreshExercises() {
        exerciseTable.refresh();
    }

    // Adds a catalog row through the session controller and reports the result in the monitor.
    String addCatalogExercise(RehabilitationExercise exercise, SessionMonitorController sessionController) {
        var result = sessionController.addUpcomingExercise(exercise);
        upcomingExerciseMessage.setText(result.message());
        return result.message();
    }

    // Creates the row action used only while the catalog was opened from the session's plus button.
    public static Button createCatalogAddButton(Runnable onAdd) {
        Button button = new Button("Add");
        button.setStyle("-fx-padding: 2 8; -fx-font-size: 11px;");
        button.setAccessibleText("Add exercise to the active protocol session");
        button.setOnAction(event -> onAdd.run());
        return button;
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
        exerciseTable.refresh();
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

    // Redraws the changed sequence while restoring the exact active exercise progress snapshot.
    private void refreshAfterRemoval(ExerciseProgress activeProgress) {
        exerciseTable.refresh();
        renderProgress(activeProgress);
    }

    // Creates the exercise columns and highlights the active row.
    private TableView<RehabilitationExercise> createExerciseTable(
            ObservableValue<ExerciseProgress> progress,
            SessionMonitorController sessionController
    ) {
        TableView<RehabilitationExercise> table = new TableView<>();
        table.setFocusTraversable(false);
        var position = detailColumn("#", 35, exercise -> "");
        position.setCellFactory(column -> {
            var cell = new TableCell<RehabilitationExercise, String>();
            cell.textProperty().bind(Bindings.when(cell.emptyProperty()).then("")
                    .otherwise(cell.indexProperty().add(1).asString()));
            return cell;
        });
        TableColumn<RehabilitationExercise, Void> removeColumn = new TableColumn<>("Action");
        removeColumn.setPrefWidth(90);
        removeColumn.setSortable(false);
        removeColumn.setCellFactory(column -> new TableCell<>() {
            private final Button remove = new Button("Remove");

            {
                remove.setStyle("-fx-padding: 2 6; -fx-font-size: 11px;");
                remove.setAccessibleText("Remove upcoming exercise");
                remove.setOnAction(event -> {
                    int index = getIndex();
                    if (index < 0 || index >= getTableView().getItems().size()) {
                        upcomingExerciseMessage.setText("The selected exercise is no longer in the session plan.");
                        return;
                    }
                    RehabilitationExercise selected = getTableView().getItems().get(index);
                    ExerciseProgress activeProgress = progress.getValue();
                    var result = sessionController.removeUpcomingExercise(index, selected);
                    upcomingExerciseMessage.setText(result.message());
                    if (result.successful()) {
                        refreshAfterRemoval(activeProgress);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                int index = getIndex();
                if (empty || index < 0 || index >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                RehabilitationExercise exercise = getTableView().getItems().get(index);
                boolean removable = sessionController.canRemoveUpcomingExercise(index, exercise);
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
                removeColumn));
        table.setRowFactory(view -> {
            TableRow<RehabilitationExercise> row = new TableRow<>();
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
        activeRow.addListener(observable -> table.requestLayout());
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
    private TableColumn<RehabilitationExercise, String> detailColumn(
            String title, int width, Function<RehabilitationExercise, String> value
    ) {
        TableColumn<RehabilitationExercise, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private TableColumn<RehabilitationExercise, String> exerciseNameColumn() {
        TableColumn<RehabilitationExercise, String> column = detailColumn("Name", 190, RehabilitationExercise::name);
        column.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                RehabilitationExercise exercise = empty || getTableRow() == null
                        ? null : getTableRow().getItem();
                if (exercise == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                } else {
                    Label name = new Label(exercise.name());
                    setText(null);
                    setGraphic(new VBox(1, name, new ClinicalTagsView(exercise)));
                    setTooltip(new Tooltip(exercise.getClinicalTagsDescription()));
                }
            }
        });
        return column;
    }
}
