package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import java.util.function.BooleanSupplier;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import java.util.Set;

public class ExerciseCatalogPanel extends BorderPane {
    private final ExerciseCatalogController controller;
    private final TableView<RehabilitationExercise> table = new TableView<>();
    private final Label message = new Label();

    public ExerciseCatalogPanel(ExerciseCatalog catalog, ExerciseCatalogController controller) {
        this.controller = controller;
        ExerciseCatalogTableModel model = new ExerciseCatalogTableModel(catalog, controller);
        table.setItems(model.getRows());
        Label emptyCatalog = new Label("No exercises in the catalog");
        emptyCatalog.setGraphic(EmptyStateIllustration.create());
        emptyCatalog.setContentDisplay(ContentDisplay.RIGHT);
        emptyCatalog.setGraphicTextGap(12);
        table.setPlaceholder(emptyCatalog);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        for (int column = 0; column < model.getColumnCount(); column++) {
            int index = column;
            TableColumn<RehabilitationExercise, String> detail = new TableColumn<>(model.getColumnName(column));
            detail.setCellValueFactory(cell -> new ReadOnlyStringWrapper(model.getCell(cell.getValue(), index)));
            detail.setSortable(false);
            if (column == 5) {
                detail.setCellFactory(ignored -> new TableCell<>() {
                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        RehabilitationExercise exercise = empty || getTableRow() == null
                                ? null : getTableRow().getItem();
                        setText(null);
                        setGraphic(exercise == null ? null : new ClinicalTagsView(exercise));
                        setTooltip(exercise == null ? null : new Tooltip(exercise.getClinicalTagsDescription()));
                    }
                });
            }
            table.getColumns().add(detail);
        }

        Button create = new Button("New");
        create.setOnAction(event -> showExerciseDialog(null));
        Button edit = new Button("Edit");
        edit.setOnAction(event -> showExerciseDialog(table.getSelectionModel().getSelectedItem()));
        Button delete = new Button("Delete");
        delete.setOnAction(event -> deleteSelection());
        for (Button action : new Button[] {edit, delete}) {
            action.visibleProperty().bind(table.getSelectionModel().selectedItemProperty().isNotNull());
            action.managedProperty().bind(action.visibleProperty());
        }

        Button undo = new Button("↶");
        undo.getStyleClass().add("history-arrow-button");
        undo.setAccessibleText("Undo");
        undo.setTooltip(new Tooltip("Undo"));
        undo.visibleProperty().bind(controller.isUndoStackNotEmptyProperty());
        undo.disableProperty().bind(controller.undoEditBlocked());
        undo.setOnAction(event -> applyHistoryAction(controller::undoEdit, "Exercise edit undone"));
        Button redo = new Button("↷");
        redo.getStyleClass().add("history-arrow-button");
        redo.setAccessibleText("Redo");
        redo.setTooltip(new Tooltip("Redo"));
        redo.visibleProperty().bind(controller.isRedoStackNotEmptyProperty());
        redo.disableProperty().bind(controller.redoEditBlocked());
        redo.setOnAction(event -> applyHistoryAction(controller::redoEdit, "Exercise edit redone"));

        HBox toolbar = new HBox(8, create, edit, delete, message, undo, redo);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        message.setWrapText(true);
        message.setMinWidth(0);
        message.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(message, Priority.ALWAYS);
        setTop(toolbar);
        setCenter(table);
        BorderPane.setMargin(table, new Insets(10, 0, 0, 0));
        setPadding(new Insets(12));
    }

    private void applyHistoryAction(BooleanSupplier action, String successMessage) {
        try {
            if (action.getAsBoolean()) {
                message.setText(successMessage);
            }
        } catch (IllegalArgumentException exception) {
            message.setText(exception.getMessage());
        }
    }

    private void deleteSelection() {
        RehabilitationExercise selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        String blockedReason = controller.getDeleteBlockedReason(selected);
        if (blockedReason != null) {
            message.setText(blockedReason);
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + selected.name() + "\" from the catalog?", ButtonType.YES, ButtonType.NO);
        confirmation.initOwner(getScene().getWindow());
        confirmation.setTitle("Delete exercise");
        confirmation.setHeaderText(null);
        if (confirmation.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            var result = controller.tryDeleteExercise(selected);
            message.setText(result.isSuccess() ? "Deleted: " + selected.name() : result.errorMessage());
        }
    }

    private void showExerciseDialog(RehabilitationExercise exercise) {
        TextField name = new TextField();
        ComboBox<AnatomicalDistrict> district = new ComboBox<>(FXCollections.observableArrayList(AnatomicalDistrict.values()));
        ComboBox<ExerciseGoal.Type> goalType = new ComboBox<>(FXCollections.observableArrayList(ExerciseGoal.Type.values()));
        TextField target = new TextField();
        TextField heartRate = new TextField();
        TextField intensity = new TextField();
        ClinicalTagMenu clinicalTagChoices = new ClinicalTagMenu("Clinical tags");
        if (exercise != null) {
            name.setText(exercise.name());
            district.setValue(exercise.getAnatomicalDistrict());
            goalType.setValue(exercise.getGoal().type());
            target.setText(Integer.toString(exercise.getGoal().target()));
            if (exercise.getMaxSafeHeartRateBpm() != 0) {
                heartRate.setText(Integer.toString(exercise.getMaxSafeHeartRateBpm()));
            }
            intensity.setText(Integer.toString(exercise.getTargetIntensity()));
            clinicalTagChoices.selectTags(exercise.getClinicalTags());
        }

        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(8);
        fields.addRow(0, new Label("Name"), name);
        fields.addRow(1, new Label("District"), district);
        fields.addRow(2, new Label("Goal type"), goalType);
        fields.addRow(3, new Label("Target (seconds or repetitions)"), target);
        fields.addRow(4, new Label("Maximum safe heart rate (BPM)"), heartRate);
        fields.addRow(5, new Label("Target intensity (0-10)"), intensity);
        fields.addRow(6, new Label("Clinical tags"), clinicalTagChoices);
        district.setMaxWidth(Double.MAX_VALUE);
        goalType.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(name, Priority.ALWAYS);

        Label error = new Label();
        error.setWrapText(true);
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle(exercise == null ? "Excercise" : "Edit Exercise");
        dialog.getDialogPane().setPrefWidth(560);
        dialog.getDialogPane().setContent(new VBox(10, fields, error));
        ButtonType save = new ButtonType("Save", ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().add(save);
        dialog.getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            Set<ClinicalTag> selectedTags = clinicalTagChoices.selectedTags();
            var result = exercise == null
                    ? controller.tryCreateExercise(name.getText(), district.getValue(), goalType.getValue(),
                            target.getText(), heartRate.getText(), intensity.getText(), selectedTags)
                    : controller.tryUpdateExercise(exercise, name.getText(), district.getValue(), goalType.getValue(),
                            target.getText(), heartRate.getText(), intensity.getText(), selectedTags);
            if (result.isSuccess()) {
                message.setText((exercise == null ? "Added: " : "Updated: ") + result.exercise().name());
            } else {
                error.setText(result.errorMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }
}
