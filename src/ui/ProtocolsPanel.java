package ui;

import Exercise.RehabilitationExercise;
import Exercise.AnatomicalDistrict;
import Exercise.ExerciseIntensityLimits;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import java.util.List;
import javafx.beans.binding.Bindings;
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
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import medsim.ClinicalProfileType;

public class ProtocolsPanel extends BorderPane {
    private final ProtocolEditorController controller;
    private final ExerciseCatalog catalog;
    private final Runnable onProtocolsChanged;
    private final TableView<TherapyProtocol> table = new TableView<>();
    private final Label message = new Label();

    public ProtocolsPanel(
            ProtocolEditorController controller,
            ExerciseCatalog catalog,
            Runnable onProtocolsChanged
    ) {
        this.controller = controller;
        this.catalog = catalog;
        this.onProtocolsChanged = onProtocolsChanged;

        TableColumn<TherapyProtocol, String> name = new TableColumn<>("Name");
        name.setCellValueFactory(cell -> cell.getValue().nameProperty());
        TableColumn<TherapyProtocol, String> profile = new TableColumn<>("Target profile");
        profile.setCellValueFactory(cell -> Bindings.createStringBinding(() -> {
            var value = cell.getValue().getTargetProfile();
            return value == null ? "" : value.toString();
        }, cell.getValue().targetProfileProperty()));
        name.setSortable(false);
        profile.setSortable(false);
        table.getColumns().setAll(List.of(name, profile));
        ToggleRowSelection.install(table);
        table.getItems().setAll(controller.getProtocols());
        Label emptyProtocols = new Label("No protocols");
        emptyProtocols.setGraphic(EmptyStateIllustration.create());
        emptyProtocols.setContentDisplay(ContentDisplay.RIGHT);
        emptyProtocols.setGraphicTextGap(12);
        table.setPlaceholder(emptyProtocols);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getSelectionModel().selectedItemProperty().addListener((observable, old, selected) ->
                controller.selectProtocolForDeletion(selected));

        Button create = new Button("New");
        create.setOnAction(event -> showNewDialog());
        Button generateSmart = new Button("Generate Smart Protocol");
        generateSmart.setOnAction(event -> showSmartProtocolDialog());
        Button edit = new Button("Edit");
        edit.setOnAction(event -> showEditor(table.getSelectionModel().getSelectedItem()));
        Button delete = new Button("Delete");
        delete.setOnAction(event -> deleteSelection());
        for (Button action : new Button[] {edit, delete}) {
            action.visibleProperty().bind(table.getSelectionModel().selectedItemProperty().isNotNull());
            action.managedProperty().bind(action.visibleProperty());
        }

        HBox toolbar = new HBox(8, create, generateSmart, edit, delete, message);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        message.setWrapText(true);
        setTop(toolbar);
        setCenter(table);
        BorderPane.setMargin(table, new Insets(10, 0, 0, 0));
        setPadding(new Insets(12));
    }

    private void showSmartProtocolDialog() {
        TextField name = new TextField();
        name.setPromptText("Protocol name");
        ComboBox<ClinicalProfileType> profile = new ComboBox<>(
                FXCollections.observableArrayList(ClinicalProfileType.values()));
        profile.setPromptText("Select patient profile");
        profile.setMaxWidth(Double.MAX_VALUE);
        ComboBox<AnatomicalDistrict> district = new ComboBox<>(
                FXCollections.observableArrayList(AnatomicalDistrict.values()));
        district.setPromptText("All districts");
        district.setAccessibleText("Filter generated exercises by anatomical district");
        district.setMaxWidth(Double.MAX_VALUE);
        Button clearDistrict = new Button("Clear");
        clearDistrict.setOnAction(event -> district.getSelectionModel().clearSelection());
        HBox districtControls = new HBox(8, district, clearDistrict);
        HBox.setHgrow(district, Priority.ALWAYS);
        var difficultyLevels = FXCollections.<Integer>observableArrayList();
        for (int level = ExerciseIntensityLimits.MIN_INTENSITY;
                level <= ExerciseIntensityLimits.MAX_INTENSITY; level++) {
            difficultyLevels.add(level);
        }
        ComboBox<Integer> maximumDifficulty = new ComboBox<>(difficultyLevels);
        maximumDifficulty.setPromptText("No maximum");
        maximumDifficulty.setAccessibleText("Maximum exercise difficulty, using target intensity levels");
        maximumDifficulty.setMaxWidth(Double.MAX_VALUE);
        Label error = new Label();
        error.setWrapText(true);

        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(8);
        fields.addRow(0, new Label("Name"), name);
        fields.addRow(1, new Label("Target profile"), profile);
        fields.addRow(2, new Label("Anatomical district"), districtControls);
        fields.addRow(3, new Label("Maximum difficulty"), maximumDifficulty);
        GridPane.setHgrow(name, Priority.ALWAYS);
        GridPane.setHgrow(profile, Priority.ALWAYS);
        GridPane.setHgrow(districtControls, Priority.ALWAYS);
        GridPane.setHgrow(maximumDifficulty, Priority.ALWAYS);

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("Generate Smart Protocol");
        dialog.getDialogPane().setPrefWidth(430);
        dialog.getDialogPane().setContent(new VBox(10,
                new Label("Create a protocol for the selected patient profile and optional district."),
                fields, error));
        ButtonType generate = new ButtonType("Generate", ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().add(generate);
        dialog.getDialogPane().lookupButton(generate).addEventFilter(ActionEvent.ACTION, event -> {
            var result = controller.tryGenerateSmartProtocol(name.getText(), profile.getValue(),
                    district.getValue(), maximumDifficulty.getValue());
            if (!result.isSuccess()) {
                error.setText(result.errorMessage());
                event.consume();
                return;
            }
            table.getItems().add(result.protocol());
            table.getSelectionModel().select(result.protocol());
            message.setText("Generated: " + result.protocol().name() + " ("
                    + result.protocol().getExercises().size() + " exercises)");
            onProtocolsChanged.run();
        });
        dialog.showAndWait();
    }

    private void showNewDialog() {
        TextField name = new TextField();
        ComboBox<ClinicalProfileType> profile = new ComboBox<>(FXCollections.observableArrayList(ClinicalProfileType.values()));
        profile.setMaxWidth(Double.MAX_VALUE);
        Label error = new Label();
        error.setWrapText(true);
        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(8);
        fields.addRow(0, new Label("Name"), name);
        fields.addRow(1, new Label("Target profile"), profile);
        GridPane.setHgrow(name, Priority.ALWAYS);

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("New Therapy Protocol");
        dialog.getDialogPane().setPrefWidth(390);
        dialog.getDialogPane().setContent(new VBox(10, fields, error));
        ButtonType save = new ButtonType("Save", ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().add(save);
        dialog.getDialogPane().lookupButton(save).addEventFilter(ActionEvent.ACTION, event -> {
            var result = controller.tryCreateProtocol(name.getText(), profile.getValue());
            if (!result.isSuccess()) {
                error.setText(result.errorMessage());
                event.consume();
                return;
            }
            table.getItems().add(result.protocol());
            table.getSelectionModel().select(result.protocol());
            message.setText("Created: " + result.protocol().name());
            onProtocolsChanged.run();
        });
        dialog.showAndWait();
    }

    private void deleteSelection() {
        TherapyProtocol protocol = controller.getSelectedProtocolForDeletion();
        if (protocol == null) {
            return;
        }
        String blockedReason = controller.getDeleteBlockedReason(protocol);
        if (blockedReason != null) {
            message.setText(blockedReason);
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + protocol.name() + "\"?", ButtonType.YES, ButtonType.NO);
        confirmation.initOwner(getScene().getWindow());
        confirmation.setTitle("Delete Therapy Protocol");
        confirmation.setHeaderText(null);
        if (confirmation.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            if (controller.deleteSelectedProtocol()) {
                table.getSelectionModel().clearSelection();
                table.getItems().remove(protocol);
                message.setText("Deleted: " + protocol.name());
                onProtocolsChanged.run();
            } else {
                blockedReason = controller.getDeleteBlockedReason(protocol);
                message.setText(blockedReason == null ? "The selected protocol is no longer available." : blockedReason);
            }
        }
    }

    private void showEditor(TherapyProtocol protocol) {
        if (protocol == null) {
            return;
        }
        ListView<RehabilitationExercise> catalogExercises =
                new ListView<>(FXCollections.observableArrayList(catalog.getExercises()));
        ListView<RehabilitationExercise> protocolExercises =
                new ListView<>(protocol.getExercises());
        Label status = new Label();
        status.setWrapText(true);

        Button add = new Button("Add");
        add.setOnAction(event -> {
            for (RehabilitationExercise exercise : List.copyOf(catalogExercises.getSelectionModel().getSelectedItems())) {
                var result = controller.tryAddExerciseToProtocol(protocol, exercise);
                if (!result.isSuccess()) {
                    status.setText(result.errorMessage());
                    return;
                }
                status.setText("Added exercises to " + protocol.name());
            }
        });

        Button remove = new Button("Remove");
        remove.setOnAction(event -> {
            var indices = List.copyOf(protocolExercises.getSelectionModel().getSelectedIndices());
            boolean changed = false;
            for (int index = indices.size() - 1; index >= 0; index--) {
                var result = controller.tryRemoveExerciseFromProtocol(protocol, indices.get(index));
                if (!result.isSuccess()) {
                    status.setText(result.errorMessage());
                    break;
                }
                changed = true;
                status.setText("Removed exercises from " + protocol.name());
            }
            if (changed) {
                protocolExercises.getSelectionModel().clearSelection();
            }
        });

        HBox lists = new HBox(12, exerciseList("Exercise Catalog", catalogExercises, add),
                exerciseList("Protocol Exercises", protocolExercises, remove));
        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.titleProperty().bind(Bindings.concat("Edit Protocol - ", protocol.nameProperty()));

        TextField name = new TextField(protocol.name());
        Label nameLabel = new Label("Name");
        nameLabel.setLabelFor(name);
        ComboBox<ClinicalProfileType> profile =
                new ComboBox<>(FXCollections.observableArrayList(ClinicalProfileType.values()));
        profile.setValue(protocol.getTargetProfile());
        profile.setPromptText("Select a target profile");
        profile.setMaxWidth(Double.MAX_VALUE);
        Label profileLabel = new Label("Target profile");
        profileLabel.setLabelFor(profile);
        Button save = new Button("Save");
        save.disableProperty().bind(name.textProperty().isEqualTo(protocol.nameProperty())
                .and(profile.valueProperty().isEqualTo(protocol.targetProfileProperty())));
        save.setOnAction(event -> {
            String error = controller.tryUpdateProtocol(protocol, name.getText(), profile.getValue());
            if (error != null) {
                status.setText(error);
                return;
            }
            name.setText(protocol.name());
            status.setText("Protocol saved");
        });
        name.setOnAction(event -> save.fire());
        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(8);
        fields.addRow(0, nameLabel, name);
        fields.addRow(1, profileLabel, profile, save);
        GridPane.setHgrow(name, Priority.ALWAYS);

        dialog.getDialogPane().setContent(new VBox(8, fields, lists, status));
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Close", ButtonType.CLOSE.getButtonData()));
        dialog.showAndWait();
    }

    private TitledPane exerciseList(String title, ListView<RehabilitationExercise> exercises, Button action) {
        exercises.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        exercises.setPrefSize(260, 240);
        action.visibleProperty().bind(exercises.getSelectionModel().selectedItemProperty().isNotNull());
        action.managedProperty().bind(action.visibleProperty());
        TitledPane section = new TitledPane(title, new VBox(6, exercises, action));
        section.setCollapsible(false);
        HBox.setHgrow(section, Priority.ALWAYS);
        return section;
    }
}
