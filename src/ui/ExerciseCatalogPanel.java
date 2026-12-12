package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ClinicalTag;
import Exercise.ExerciseContraindication;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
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
import ui.session.ExerciseProgressPane;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class ExerciseCatalogPanel extends BorderPane {
    private final ExerciseCatalogController controller;
    private final TableView<RehabilitationExercise> table = new TableView<>();
    private final Label message = new Label();
    private final TableColumn<RehabilitationExercise, Void> sessionAddColumn = new TableColumn<>("Action");
    private Function<RehabilitationExercise, String> sessionAdditionHandler;
    private boolean sessionAdditionMode;

    public ExerciseCatalogPanel(ExerciseCatalog catalog, ExerciseCatalogController controller) {
        this.controller = controller;
        ExerciseCatalogTableModel model = new ExerciseCatalogTableModel(catalog, controller);
        table.setItems(model.getRows());
        ToggleRowSelection.install(table);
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
        configureSessionAddColumn();
        table.getColumns().add(sessionAddColumn);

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
        undo.visibleProperty().bind(controller.canUndoProperty());
        undo.managedProperty().bind(undo.visibleProperty());
        undo.setOnAction(event -> applyHistoryAction(controller::undoEdit, "Exercise edit undone"));
        Button redo = new Button("↷");
        redo.getStyleClass().add("history-arrow-button");
        redo.setAccessibleText("Redo");
        redo.setTooltip(new Tooltip("Redo"));
        redo.visibleProperty().bind(controller.canRedoProperty());
        redo.managedProperty().bind(redo.visibleProperty());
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

    /** Shows per-row Add buttons while this catalog is opened from the session's plus button. */
    public void openSessionAdditionMode(Function<RehabilitationExercise, String> addToSession) {
        sessionAdditionHandler = addToSession;
        sessionAdditionMode = true;
        table.getSelectionModel().clearSelection();
        sessionAddColumn.setVisible(true);
        message.setText("Choose an exercise to add it to the active session and protocol.");
        table.refresh();
    }

    /** Hides the contextual Add buttons when the user leaves this catalog flow. */
    public void closeSessionAdditionMode() {
        sessionAdditionMode = false;
        sessionAdditionHandler = null;
        sessionAddColumn.setVisible(false);
        message.setText("");
        table.refresh();
    }

    private void configureSessionAddColumn() {
        sessionAddColumn.setPrefWidth(86);
        sessionAddColumn.setSortable(false);
        sessionAddColumn.setVisible(false);
        sessionAddColumn.setCellFactory(column -> new TableCell<>() {
            private final Button add = ExerciseProgressPane.createCatalogAddButton(this::addCurrentExercise);

            private void addCurrentExercise() {
                RehabilitationExercise exercise = getTableRow() == null ? null : getTableRow().getItem();
                if (exercise == null || sessionAdditionHandler == null) {
                    message.setText("The selected catalog exercise is no longer available.");
                    return;
                }
                table.getSelectionModel().clearSelection();
                message.setText(sessionAdditionHandler.apply(exercise));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || !sessionAdditionMode ? null : add);
            }
        });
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
        Map<ClinicalTag, CheckMenuItem> clinicalTagInputs = new EnumMap<>(ClinicalTag.class);
        Map<ExerciseContraindication, CheckMenuItem> contraindicationInputs =
                new EnumMap<>(ExerciseContraindication.class);
        MenuButton clinicalTagChoices = new MenuButton("Select clinical tags");
        MenuButton contraindicationChoices = new MenuButton("Select contraindications");
        for (ClinicalTag tag : ClinicalTag.values()) {
            CheckMenuItem choice = new CheckMenuItem(tag.displayName());
            choice.setGraphic(ClinicalTagsView.createDot(tag));
            clinicalTagInputs.put(tag, choice);
            choice.selectedProperty().addListener((observable, wasSelected, isSelected) ->
                    updateClinicalTagMenuText(clinicalTagChoices, clinicalTagInputs));
            clinicalTagChoices.getItems().add(choice);
        }
        for (ExerciseContraindication contraindication : ExerciseContraindication.values()) {
            CheckMenuItem choice = new CheckMenuItem(contraindication.displayName());
            contraindicationInputs.put(contraindication, choice);
            choice.selectedProperty().addListener((observable, wasSelected, isSelected) ->
                    updateContraindicationMenuText(contraindicationChoices, contraindicationInputs));
            contraindicationChoices.getItems().add(choice);
        }

        if (exercise != null) {
            name.setText(exercise.name());
            district.setValue(exercise.getAnatomicalDistrict());
            goalType.setValue(exercise.getGoal().type());
            target.setText(Integer.toString(exercise.getGoal().target()));
            if (exercise.getMaxSafeHeartRateBpm() != 0) {
                heartRate.setText(Integer.toString(exercise.getMaxSafeHeartRateBpm()));
            }
            intensity.setText(Integer.toString(exercise.getTargetIntensity()));
            exercise.getClinicalTags().forEach(tag -> clinicalTagInputs.get(tag).setSelected(true));
            exercise.getContraindications().forEach(
                    contraindication -> contraindicationInputs.get(contraindication).setSelected(true));
        }
        updateClinicalTagMenuText(clinicalTagChoices, clinicalTagInputs);
        updateContraindicationMenuText(contraindicationChoices, contraindicationInputs);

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
        fields.addRow(7, new Label("Exercise contraindications"), contraindicationChoices);
        district.setMaxWidth(Double.MAX_VALUE);
        goalType.setMaxWidth(Double.MAX_VALUE);
        clinicalTagChoices.setMaxWidth(Double.MAX_VALUE);
        contraindicationChoices.setMaxWidth(Double.MAX_VALUE);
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
            Set<ClinicalTag> selectedTags = EnumSet.noneOf(ClinicalTag.class);
            clinicalTagInputs.forEach((tag, choice) -> {
                if (choice.isSelected()) {
                    selectedTags.add(tag);
                }
            });
            Set<ExerciseContraindication> selectedContraindications = EnumSet.noneOf(ExerciseContraindication.class);
            contraindicationInputs.forEach((contraindication, choice) -> {
                if (choice.isSelected()) {
                    selectedContraindications.add(contraindication);
                }
            });
            var result = exercise == null
                    ? controller.tryCreateExercise(name.getText(), district.getValue(), goalType.getValue(),
                            target.getText(), heartRate.getText(), intensity.getText(), selectedTags,
                            selectedContraindications)
                    : controller.tryUpdateExercise(exercise, name.getText(), district.getValue(), goalType.getValue(),
                            target.getText(), heartRate.getText(), intensity.getText(), selectedTags,
                            selectedContraindications);
            if (result.isSuccess()) {
                message.setText((exercise == null ? "Added: " : "Updated: ") + result.exercise().name());
            } else {
                error.setText(result.errorMessage());
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    private static void updateClinicalTagMenuText(
            MenuButton menu, Map<ClinicalTag, CheckMenuItem> tagInputs) {
        Set<ClinicalTag> selectedTags = tagInputs.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected())
                .map(Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
        if (selectedTags.isEmpty()) {
            menu.setText("Select clinical tags");
            menu.setGraphic(null);
        } else {
            menu.setText("");
            menu.setGraphic(new ClinicalTagsView(selectedTags));
        }
    }

    private static void updateContraindicationMenuText(
            MenuButton menu, Map<ExerciseContraindication, CheckMenuItem> contraindicationInputs) {
        String selected = contraindicationInputs.entrySet().stream()
                .filter(entry -> entry.getValue().isSelected())
                .map(entry -> entry.getKey().displayName())
                .collect(java.util.stream.Collectors.joining(", "));
        menu.setText(selected.isEmpty() ? "Select contraindications" : selected);
    }
}
