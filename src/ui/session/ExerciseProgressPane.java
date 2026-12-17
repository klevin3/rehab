package ui.session;

import Exercise.ExerciseIntensityLimits;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Organization.TherapyModule;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleListProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableIntegerValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TitledPane;
import javafx.scene.control.skin.TableViewSkin;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.control.OverrunStyle;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import ui.ExerciseCatalogController;
import ui.ExerciseCatalogTableModel;
import ui.ClinicalTagsView;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

public final class ExerciseProgressPane extends TitledPane {
    private record ExerciseRow(RehabilitationExercise exercise, TherapyModule module, String moduleLabel) {}

    private static final ExerciseRow ADD_ROW = new ExerciseRow(null, null, null);
    private static final PseudoClass ACTIVE_EXERCISE = PseudoClass.getPseudoClass("active-exercise");
    private static final PseudoClass MODULE_SELECTED = PseudoClass.getPseudoClass("module-selected");
    private static final double ACTION_BUTTON_HEIGHT = 24;
    private static final String HEADER_STYLE = "-fx-background-color: -fx-inner-border, -fx-body-color; "
            + "-fx-background-insets: 0, 1; -fx-font-weight: bold;";

    private final IntegerProperty activeRow = new SimpleIntegerProperty(-1);
    private final IntegerProperty addRowIndex = new SimpleIntegerProperty(-1);
    private final ObjectProperty<TableRow<ExerciseRow>> renderedActiveRow = new SimpleObjectProperty<>();
    private final ObjectProperty<TableRow<ExerciseRow>> renderedSelectedRow = new SimpleObjectProperty<>();
    private final ObjectProperty<TableRow<ExerciseRow>> renderedAddRow = new SimpleObjectProperty<>();
    private final Label actionHeader = new Label("Action");
    private final Label remainingTime = new Label();
    private final Label strategyValue = new Label();
    private final Button doneButton = new Button("Done");
    private final Button skipButton = new Button("Skip");
    private final Button skipModuleButton = new Button("Skip module");
    private final Label upcomingExerciseMessage = new Label();
    private final ObservableList<RehabilitationExercise> catalogExercises = FXCollections.observableArrayList();
    private final ObjectProperty<RehabilitationExercise> selectedExercise = new SimpleObjectProperty<>();
    private final SimpleListProperty<RehabilitationExercise> exerciseListSource = new SimpleListProperty<>();
    private final ObjectProperty<TherapyModule> selectedModule = new SimpleObjectProperty<>();
    private final TableView<ExerciseRow> exerciseTable;
    private boolean selectingModuleRows;

    // Binds the exercise list and owns its progress and upcoming-exercise controls.
    ExerciseProgressPane(ObservableObjectValue<ObservableList<RehabilitationExercise>> exercises,
                         ObservableValue<ExerciseProgress> progress, Runnable onDone, Runnable onSkip,
                         Runnable onSkipModule,
                         ObjectProperty<SessionState> sessionState, SessionMonitorController sessionController,
                         ObservableObjectValue<TherapyProtocol> additionProtocol) {
        exerciseTable = createExerciseTable();
        exerciseListSource.bind(exercises);
        Runnable refreshTableRows = () -> refreshTableRows(exerciseListSource.get(), additionProtocol.getValue());
        exerciseListSource.addListener((ListChangeListener<RehabilitationExercise>) change -> refreshTableRows.run());
        additionProtocol.addListener((observable, old, current) -> {
            selectedExercise.set(null);
            refreshTableRows.run();
        });
        sessionState.addListener((observable, old, current) -> exerciseTable.refresh());
        refreshTableRows.run();
        actionHeader.setAlignment(Pos.CENTER);
        actionHeader.setStyle(HEADER_STYLE);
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
        skipButton.setMinWidth(0);
        skipButton.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        skipButton.setAccessibleText("Skip current exercise");
        skipButton.setVisible(false);
        skipButton.managedProperty().bind(skipButton.visibleProperty());
        skipButton.setOnAction(event -> onSkip.run());
        skipModuleButton.setAccessibleText("Skip the active therapy module");
        skipModuleButton.setVisible(false);
        skipModuleButton.managedProperty().bind(skipModuleButton.visibleProperty());
        skipModuleButton.setOnAction(event -> onSkipModule.run());
        StackPane progressDisplay = new StackPane(remainingTime, doneButton);
        progressDisplay.setMinWidth(0);
        HBox progressCell = new HBox(4, progressDisplay, skipButton);
        progressCell.setAlignment(Pos.CENTER_LEFT);
        Pane actionLane = new Pane(actionHeader, progressCell);
        actionLane.setMinWidth(112);
        actionLane.setMaxWidth(112);
        var halfActionWidth = actionLane.widthProperty().subtract(progressCell.spacingProperty()).divide(2);
        skipButton.prefWidthProperty().bind(halfActionWidth);
        progressDisplay.prefWidthProperty().bind(Bindings.when(skipButton.managedProperty())
                .then(halfActionWidth).otherwise(actionLane.widthProperty()));
        actionHeader.prefWidthProperty().bind(actionLane.widthProperty());
        progressCell.prefWidthProperty().bind(actionLane.widthProperty());
        progressCell.setPrefHeight(ACTION_BUTTON_HEIGHT);
        var progressPosition = trackRowPosition(actionLane, progressCell, renderedActiveRow, activeRow);
        progressCell.visibleProperty().bind(progressPosition.greaterThanOrEqualTo(0));
        var editableProtocol = Bindings.createBooleanBinding(sessionController::canReorderUpcomingExercises,
                sessionState, additionProtocol);
        addSelectedExerciseControls(actionLane, sessionController, sessionState, progress, editableProtocol);
        addCatalogExerciseControls(actionLane, sessionController);
        Pane strategyLane = createStrategyLane(progressCell, progress, sessionState);
        HBox exerciseList = new HBox(3, exerciseTable, actionLane, strategyLane);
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
                connectHistoryButtons(undo, redo, protocol, sessionController, sessionState));
        connectHistoryButtons(undo, redo, additionProtocol.getValue(), sessionController, sessionState);
        HBox historyControls = new HBox(8, undo, redo);
        historyControls.setAlignment(Pos.CENTER_LEFT);
        historyControls.setMinWidth(HBox.USE_PREF_SIZE);
        upcomingExerciseMessage.setMinWidth(0);
        upcomingExerciseMessage.setPrefWidth(0);
        upcomingExerciseMessage.setMaxWidth(Double.MAX_VALUE);
        upcomingExerciseMessage.visibleProperty().bind(upcomingExerciseMessage.textProperty().isNotEmpty());
        var messageTooltip = new Tooltip();
        messageTooltip.textProperty().bind(upcomingExerciseMessage.textProperty());
        messageTooltip.setWrapText(true);
        messageTooltip.setMaxWidth(420);
        upcomingExerciseMessage.setTooltip(messageTooltip);
        HBox.setHgrow(upcomingExerciseMessage, Priority.ALWAYS);
        HBox footer = new HBox(8, historyControls, upcomingExerciseMessage);
        footer.setAlignment(Pos.CENTER_LEFT);

        setText("Exercises to run");
        setContent(new VBox(8, exerciseList, new HBox(8, skipModuleButton), footer));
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
                                       ObservableValue<SessionState> sessionState) {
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
                sessionState, activeRow, protocol.getExercises(), protocol.getComponents()));
        redo.disableProperty().bind(Bindings.createBooleanBinding(
                () -> !sessionController.canRedo(protocol), executor.nextRedoCommandProperty(),
                sessionState, activeRow, protocol.getExercises(), protocol.getComponents()));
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

    private void addSelectedExerciseControls(Pane actionLane, SessionMonitorController controller,
                                              ObservableValue<SessionState> sessionState,
                                              ObservableValue<ExerciseProgress> progress,
                                              BooleanBinding editableProtocol) {
        var selection = exerciseTable.getSelectionModel();
        var selectedIndex = selection.selectedIndexProperty();
        var up = createMoveButton("↑", "Move exercise up", -1, controller, sessionState);
        var down = createMoveButton("↓", "Move exercise down", 1, controller, sessionState);
        var remove = new Button("Remove");
        remove.setStyle("-fx-padding: 2 6; -fx-font-size: 11px;");
        remove.setAccessibleText("Remove the selected exercise or module");
        remove.setTooltip(new Tooltip("Remove the selected exercise, or the selected module"));
        remove.disableProperty().bind(Bindings.createBooleanBinding(
                () -> selectedModule.get() == null
                        ? !controller.canRemoveUpcomingExercise(selectedIndex.get(), selectedRowExercise())
                        : !controller.canRemoveUpcomingModule(selectedIndex.get(), selectedModule.get()),
                selectedIndex, selection.selectedItemProperty(), selectedModule, activeRow,
                exerciseListSource, sessionState));
        remove.visibleProperty().bind(Bindings.createBooleanBinding(
                () -> selectedModule.get() == null
                        ? controller.canRemoveUpcomingExercise(selectedIndex.get(), selectedRowExercise())
                        : controller.canRemoveUpcomingModule(selectedIndex.get(), selectedModule.get()),
                selectedIndex, selection.selectedItemProperty(), selectedModule, activeRow,
                exerciseListSource, sessionState));
        remove.managedProperty().bind(remove.visibleProperty());
        remove.setOnAction(event -> {
            var result = selectedModule.get() == null
                    ? controller.removeUpcomingExercise(selectedIndex.get(), selectedRowExercise())
                    : controller.removeUpcomingModule(selectedIndex.get(), selectedModule.get());
            upcomingExerciseMessage.setText(result.message());
            if (result.successful()) {
                selection.clearSelection();
                selectedModule.set(null);
                refreshAfterRemoval(progress.getValue());
            }
        });
        var buttons = new HBox(3, up, down, remove);
        buttons.setAlignment(Pos.CENTER);
        buttons.setPrefHeight(ACTION_BUTTON_HEIGHT);
        HBox.setMargin(remove, new Insets(0, 0, 0, 4));
        for (var button : List.of(up, down, remove)) {
            button.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            HBox.setHgrow(button, Priority.ALWAYS);
        }
        actionLane.getChildren().add(buttons);
        buttons.prefWidthProperty().bind(actionLane.widthProperty());
        var position = trackRowPosition(actionLane, buttons, renderedSelectedRow, selectedIndex);
        var exerciseSelected = Bindings.createBooleanBinding(() -> selectedRowExercise() != null,
                selection.selectedItemProperty());
        buttons.visibleProperty().bind(editableProtocol.and(exerciseSelected)
                .and(selectedIndex.greaterThan(activeRow)).and(position.greaterThanOrEqualTo(0)));
    }

    private void addCatalogExerciseControls(Pane actionLane, SessionMonitorController controller) {
        var add = new Button("Add");
        add.getStyleClass().add("session-add-button");
        add.setAccessibleText("Add the selected exercise to the protocol");
        add.setTooltip(new Tooltip("Add selected exercise"));
        add.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        add.disableProperty().bind(selectedExercise.isNull());
        add.setOnAction(event -> {
            var result = controller.addUpcomingExercise(selectedExercise.get());
            upcomingExerciseMessage.setText(result.message());
            if (result.successful()) {
                selectedExercise.set(null);
            }
        });
        var controls = new HBox(add);
        controls.setAlignment(Pos.CENTER);
        controls.setPrefHeight(ACTION_BUTTON_HEIGHT);
        HBox.setHgrow(add, Priority.ALWAYS);
        actionLane.getChildren().add(controls);
        controls.prefWidthProperty().bind(actionLane.widthProperty());
        var position = trackRowPosition(actionLane, controls, renderedAddRow, addRowIndex);
        controls.visibleProperty().bind(position.greaterThanOrEqualTo(0));
    }

    private Button createMoveButton(String symbol, String label, int direction, SessionMonitorController controller,
                                    ObservableValue<SessionState> sessionState) {
        var selection = exerciseTable.getSelectionModel();
        var button = new Button(symbol);
        button.setStyle("-fx-padding: 1 5;");
        button.setAccessibleText(label);
        button.setTooltip(new Tooltip(label));
        button.disableProperty().bind(Bindings.createBooleanBinding(
                () -> {
                    TherapyModule module = selectedRowModule();
                    if (module != null && selectedModule.get() != module) {
                        return !controller.canMoveUpcomingExerciseWithinModule(
                                selection.getSelectedIndex(), direction, module, selectedRowExercise());
                    }
                    return !controller.canMoveUpcomingExercise(
                            selection.getSelectedIndex(), direction, selectedRowExercise());
                },
                selection.selectedIndexProperty(), selection.selectedItemProperty(), activeRow, exerciseListSource,
                selectedModule, sessionState));
        button.setOnAction(event -> {
            TherapyModule module = selectedRowModule();
            boolean wholeModuleSelected = module != null && selectedModule.get() == module;
            OptionalInt destination = module != null && !wholeModuleSelected
                    ? controller.moveUpcomingExerciseWithinModule(
                            selection.getSelectedIndex(), direction, module, selectedRowExercise())
                    : controller.moveUpcomingExercise(
                            selection.getSelectedIndex(), direction, selectedRowExercise());
            destination.ifPresent(index -> {
                if (wholeModuleSelected) {
                    selectModuleRows(module);
                } else {
                    selection.clearAndSelect(index);
                    selectedModule.set(null);
                }
                exerciseTable.scrollTo(selection.getSelectedIndex());
                upcomingExerciseMessage.setText("Exercise reordered.");
            });
        });
        return button;
    }

    private RehabilitationExercise selectedRowExercise() {
        ExerciseRow row = exerciseTable.getSelectionModel().getSelectedItem();
        return row == null ? null : row.exercise();
    }

    private TherapyModule selectedRowModule() {
        ExerciseRow row = exerciseTable.getSelectionModel().getSelectedItem();
        return row == null ? null : row.module();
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
        strategyHeader.setStyle(HEADER_STYLE);
        strategyHeader.layoutYProperty().bind(actionHeader.layoutYProperty());
        strategyHeader.prefHeightProperty().bind(actionHeader.heightProperty());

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

        int index = progress.index();
        if (index >= 0 && index != activeRow.get()) {
            exerciseTable.scrollTo(index);
        }
        activeRow.set(index);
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

    private void refreshTableRows(List<RehabilitationExercise> exercises, TherapyProtocol protocol) {
        var rows = new ArrayList<ExerciseRow>();
        if (exercises != null) {
            var modulesByIndex = new ArrayList<TherapyModule>();
            var labelsByIndex = new ArrayList<String>();
            int moduleNumber = 0;
            if (protocol != null) {
                for (var component : protocol.getComponents()) {
                    TherapyModule module = component instanceof TherapyModule therapyModule ? therapyModule : null;
                    String moduleLabel = module == null ? null
                            : "Module " + (++moduleNumber) + ": " + module.getName();
                    for (int child = 0; child < component.getExercises().size(); child++) {
                        modulesByIndex.add(module);
                        labelsByIndex.add(moduleLabel);
                    }
                }
            }
            for (int index = 0; index < exercises.size(); index++) {
                TherapyModule module = index < modulesByIndex.size() ? modulesByIndex.get(index) : null;
                String moduleLabel = index < labelsByIndex.size() ? labelsByIndex.get(index) : null;
                rows.add(new ExerciseRow(exercises.get(index), module, moduleLabel));
            }
        }
        boolean showAddRow = protocol != null;
        if (showAddRow) {
            rows.add(ADD_ROW);
        }
        exerciseTable.getItems().setAll(rows);
        addRowIndex.set(showAddRow ? rows.size() - 1 : -1);
    }

    // Redraws the changed sequence while restoring the exact active exercise progress snapshot.
    private void refreshAfterRemoval(ExerciseProgress activeProgress) {
        exerciseTable.refresh();
        renderProgress(activeProgress);
    }

    // Creates the exercise columns and highlights the active row.
    private TableView<ExerciseRow> createExerciseTable() {
        TableView<ExerciseRow> table = new TableView<>();
        table.setFocusTraversable(false);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                TherapyModule module = moduleBadgeFromTarget(event.getTarget());
                if (module != null) {
                    event.consume();
                    if (selectedModule.get() == module) {
                        exerciseTable.getSelectionModel().clearSelection();
                        selectedModule.set(null);
                    } else {
                        selectModuleRows(module);
                    }
                }
            }
        });
        table.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (moduleBadgeFromTarget(event.getTarget()) != null) {
                event.consume();
            }
        });
        var position = new TableColumn<ExerciseRow, ExerciseRow>("#");
        position.setPrefWidth(28);
        position.setResizable(false);
        position.setSortable(false);
        position.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        position.setCellFactory(column -> new TableCell<>() {
            {
                setAlignment(Pos.CENTER);
                setPadding(new Insets(0, 2, 0, 2));
            }

            @Override
            protected void updateItem(ExerciseRow item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null || item == ADD_ROW ? null : Integer.toString(getIndex() + 1));
            }
        });
        var district = detailColumn(ExerciseCatalogTableModel.DISTRICT_COLUMN, 110,
                exercise -> ExerciseCatalogController.formatDistrict(exercise.getAnatomicalDistrict()));
        district.setMinWidth(90);
        var heartRate = detailColumn(ExerciseCatalogTableModel.HEART_RATE_COLUMN, 102,
                exercise -> ExerciseCatalogController.formatHeartRate(exercise.getMaxSafeHeartRateBpm()));
        heartRate.setResizable(false);
        table.getColumns().setAll(List.of(
                position,
                exerciseNameColumn(),
                district,
                detailColumn(ExerciseCatalogTableModel.GOAL_COLUMN, 70,
                        exercise -> ExerciseCatalogController.formatGoal(exercise.getGoal())),
                detailColumn(ExerciseCatalogTableModel.INTENSITY_COLUMN, 74,
                        exercise -> exercise.getTargetIntensity() + "/10"),
                heartRate,
                clinicalTagsColumn()));
        table.setRowFactory(view -> new TableRow<>() {
            private final BooleanBinding active = emptyProperty().not()
                    .and(indexProperty().isEqualTo(activeRow));
            private final BooleanBinding partOfSelectedModule = Bindings.createBooleanBinding(
                    () -> !isEmpty() && getItem() != null && getItem().module() != null
                            && getItem().module() == selectedModule.get()
                            && table.getSelectionModel().isSelected(getIndex()),
                    itemProperty(), emptyProperty(), indexProperty(), selectedModule);

            {
                active.addListener((observable, wasActive, isActive) ->
                        pseudoClassStateChanged(ACTIVE_EXERCISE, isActive));
                partOfSelectedModule.addListener((observable, wasSelected, isSelected) ->
                        pseudoClassStateChanged(MODULE_SELECTED, isSelected));
            }
        });
        table.setSkin(new TableViewSkin<>(table) {
            {
                getVirtualFlow().positionProperty().addListener(observable -> table.requestLayout());
            }

            // Aligns the Action header and finds the visible rows with controls.
            @Override
            protected void layoutChildren(double x, double y, double width, double height) {
                super.layoutChildren(x, y, width, height);
                var header = getTableHeaderRow();
                actionHeader.setLayoutY(header.getLayoutY());
                actionHeader.setPrefHeight(header.getHeight());
                var flow = getVirtualFlow();
                flow.layout();
                int index = activeRow.get();
                renderedActiveRow.set(index < 0 ? null : flow.getVisibleCell(index));
                int selected = table.getSelectionModel().getSelectedIndex();
                renderedSelectedRow.set(selected < 0 ? null : flow.getVisibleCell(selected));
                int add = addRowIndex.get();
                renderedAddRow.set(add < 0 ? null : flow.getVisibleCell(add));
            }
        });
        activeRow.addListener(observable -> table.refresh());
        table.getSelectionModel().selectedIndexProperty().addListener(observable -> table.requestLayout());
        table.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) -> {
            table.refresh();
        });
        table.getSelectionModel().getSelectedIndices().addListener(
                (ListChangeListener<Integer>) change -> {
                    if (!selectingModuleRows) {
                        selectedModule.set(null);
                    }
                    table.refresh();
                });
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPrefHeight(196);
        table.setPlaceholder(new Label("No exercises to run"));
        table.setAccessibleText("Exercises to run");
        return table;
    }

    private TherapyModule moduleBadgeFromTarget(Object target) {
        if (!(target instanceof Node node)) {
            return null;
        }
        while (node != null && node != exerciseTable) {
            if (node.getStyleClass().contains("module-selection-badge")
                    && node.getUserData() instanceof TherapyModule module) {
                return module;
            }
            node = node.getParent();
        }
        return null;
    }

    private void selectModuleRows(TherapyModule module) {
        if (module == null) {
            return;
        }
        var selection = exerciseTable.getSelectionModel();
        selectingModuleRows = true;
        try {
            selection.clearSelection();
            int firstIndex = -1;
            int lastIndex = -1;
            for (int index = 0; index < exerciseTable.getItems().size(); index++) {
                if (exerciseTable.getItems().get(index).module() == module) {
                    if (firstIndex < 0) {
                        firstIndex = index;
                    }
                    lastIndex = index;
                }
            }
            if (firstIndex >= 0) {
                selection.selectRange(firstIndex, lastIndex + 1);
                selectedModule.set(module);
            }
        } finally {
            selectingModuleRows = false;
        }
    }

    // Positions controls beside a table row while the row is visible.
    private DoubleProperty trackRowPosition(Pane lane, HBox controls,
                                            ObservableValue<TableRow<ExerciseRow>> renderedRow,
                                            ObservableIntegerValue rowIndex) {
        DoubleProperty position = new SimpleDoubleProperty(-1);
        controls.translateYProperty().bind(position);
        renderedRow.addListener((observable, previous, row) -> {
            position.unbind();
            if (row == null) {
                position.set(-1);
                return;
            }
            position.bind(Bindings.createDoubleBinding(() -> {
                if (row.getIndex() != rowIndex.get() || row.getScene() == null
                        || row.getScene() != lane.getScene() || !row.isVisible()) {
                    return -1.0;
                }
                var bounds = lane.sceneToLocal(row.localToScene(row.getLayoutBounds()));
                double height = controls.getHeight();
                double y = bounds.getMinY() + (bounds.getHeight() - height) / 2;
                double bodyTop = actionHeader.getLayoutY() + actionHeader.getHeight();
                if (y >= bodyTop && y + height <= lane.getHeight()) {
                    return y;
                }
                // A preview can expand the last row past the bottom of the table.
                if (row.getItem() == ADD_ROW && bounds.getMinY() >= bodyTop
                        && bounds.getMinY() + height <= lane.getHeight()) {
                    return lane.getHeight() - height;
                }
                return -1.0;
            }, rowIndex, row.indexProperty(), row.sceneProperty(), row.visibleProperty(), row.localToSceneTransformProperty(),
                    row.layoutBoundsProperty(), lane.sceneProperty(), lane.localToSceneTransformProperty(),
                    lane.heightProperty(), controls.heightProperty(), actionHeader.layoutYProperty(),
                    actionHeader.heightProperty()));
        });
        return position;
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
        var column = new TableColumn<ExerciseRow, ExerciseRow>(ExerciseCatalogTableModel.NAME_COLUMN);
        column.setMinWidth(180);
        column.setPrefWidth(260);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue()));
        column.setCellFactory(ignored -> new TableCell<>() {
            private final Text name = new Text();
            private final Label moduleBadge = new Label();
            private final HBox content = new HBox(6);
            private SessionExercisePicker picker;

            {
                name.fontProperty().bind(fontProperty());
                name.fillProperty().bind(textFillProperty());
                name.wrappingWidthProperty().bind(Bindings.createDoubleBinding(() -> {
                    var insets = getInsets();
                    return Math.max(0, column.getWidth() - insets.getLeft() - insets.getRight()
                            - (moduleBadge.isVisible() ? moduleBadge.getWidth() + content.getSpacing() : 0));
                }, column.widthProperty(), insetsProperty(), moduleBadge.widthProperty(),
                        moduleBadge.visibleProperty(), content.spacingProperty()));
                moduleBadge.setVisible(false);
                moduleBadge.setManaged(false);
                moduleBadge.setMinWidth(USE_PREF_SIZE);
                moduleBadge.setPrefWidth(USE_COMPUTED_SIZE);
                moduleBadge.setMaxWidth(180);
                moduleBadge.setTextOverrun(OverrunStyle.CLIP);
                moduleBadge.setStyle("-fx-background-color: #D5E9E7; -fx-text-fill: #134E4A; "
                        + "-fx-background-radius: 8; -fx-padding: 2 6; -fx-font-size: 10px; -fx-font-weight: bold;");
                content.setAlignment(Pos.CENTER_LEFT);
                content.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(name, Priority.ALWAYS);
            }

            @Override
            protected void updateItem(ExerciseRow row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) {
                    setGraphic(null);
                } else if (row == ADD_ROW) {
                    if (picker == null) {
                        picker = new SessionExercisePicker(catalogExercises, selectedExercise);
                    }
                    setGraphic(picker);
                } else {
                    name.setText(row.exercise().name());
                    if (row.moduleLabel() == null) {
                        moduleBadge.setVisible(false);
                        moduleBadge.setManaged(false);
                        moduleBadge.setTooltip(null);
                        content.getChildren().setAll(name);
                    } else {
                        moduleBadge.setText(row.module().getName());
                        moduleBadge.setTooltip(new Tooltip("Click to select all exercises in " + row.moduleLabel()));
                        if (!moduleBadge.getStyleClass().contains("module-selection-badge")) {
                            moduleBadge.getStyleClass().add("module-selection-badge");
                        }
                        moduleBadge.setUserData(row.module());
                        moduleBadge.setStyle("-fx-background-color: #D5E9E7; -fx-text-fill: #134E4A; "
                                + "-fx-background-radius: 8; -fx-padding: 2 6; -fx-font-size: 10px; "
                                + "-fx-font-weight: bold; -fx-cursor: hand;");
                        moduleBadge.setVisible(true);
                        moduleBadge.setManaged(true);
                        content.getChildren().setAll(moduleBadge, name);
                    }
                    setGraphic(content);
                }
            }
        });
        return column;
    }

    private TableColumn<ExerciseRow, RehabilitationExercise> clinicalTagsColumn() {
        var column = new TableColumn<ExerciseRow, RehabilitationExercise>(ExerciseCatalogTableModel.CLINICAL_TAGS_COLUMN);
        column.setPrefWidth(136);
        column.setSortable(false);
        column.setCellValueFactory(cell -> cell.getValue() == ADD_ROW
                ? selectedExercise : new ReadOnlyObjectWrapper<>(cell.getValue().exercise()));
        column.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(RehabilitationExercise exercise, boolean empty) {
                super.updateItem(exercise, empty);
                boolean hasExercise = !empty && exercise != null;
                setGraphic(hasExercise ? new ClinicalTagsView(exercise) : null);
                setTooltip(hasExercise ? new Tooltip(exercise.getClinicalTagsDescription()) : null);
            }
        });
        return column;
    }
}
