package ui;

import Exercise.RehabilitationExercise;
import Exercise.AnatomicalDistrict;
import Exercise.ExerciseIntensityLimits;
import Exercise.ExerciseContraindication;
import Funcions.prCommands.prCommandExecutor;
import Funcions.prCommands.moEditCommand;
import Funcions.prCommands.protocolUndoManager;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import Protocol.ProtocolComponent;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import medsim.ClinicalProfileType;

public class ProtocolsPanel extends BorderPane {
    private final ProtocolEditorController controller;
    private final ExerciseCatalog catalog;
    private final protocolUndoManager protocolUndoManager;
    private final Runnable onProtocolsChanged;
    private final TableView<TherapyProtocol> table = new TableView<>();
    private final Label message = new Label();

    public ProtocolsPanel(
            ProtocolEditorController controller,
            ExerciseCatalog catalog,
            protocolUndoManager protocolUndoManager,
            Runnable onProtocolsChanged
    ) {
        this.controller = controller;
        this.catalog = catalog;
        this.protocolUndoManager = protocolUndoManager;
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
        List<CheckMenuItem> profileItems = java.util.Arrays.stream(ClinicalProfileType.values())
                .map(value -> checkMenuItem(value.toString(), value))
                .toList();
        MenuButton profile = createExclusiveMenu(
                "Select patient profile", "Select patient profile", profileItems);
        List<CheckMenuItem> districtItems = java.util.Arrays.stream(AnatomicalDistrict.values())
                .map(value -> checkMenuItem(value.toString(), value))
                .toList();
        MenuButton district = createExclusiveMenu("All districts", "All districts", districtItems);
        district.setAccessibleText("Filter generated exercises by anatomical district");
        var difficultyLevels = FXCollections.<Integer>observableArrayList();
        for (int level = ExerciseIntensityLimits.MIN_INTENSITY;
                level <= ExerciseIntensityLimits.MAX_INTENSITY; level++) {
            difficultyLevels.add(level);
        }
        List<CheckMenuItem> difficultyItems = difficultyLevels.stream()
                .map(value -> checkMenuItem(Integer.toString(value), value))
                .toList();
        MenuButton maximumDifficulty = createExclusiveMenu("No maximum", "No maximum", difficultyItems);
        maximumDifficulty.setAccessibleText("Maximum exercise difficulty, using target intensity levels");
        MenuButton contraindicationChoices = new MenuButton("No contraindications selected");
        contraindicationChoices.setAccessibleText("Select patient contraindications");
        List<CheckMenuItem> contraindicationItems = java.util.Arrays.stream(ExerciseContraindication.values())
                .map(value -> {
                    CheckMenuItem item = new CheckMenuItem(value.displayName());
                    item.setUserData(value);
                    return item;
                })
                .toList();
        contraindicationChoices.getItems().setAll(contraindicationItems);
        Runnable refreshContraindicationLabel = () -> {
            List<String> selectedNames = contraindicationItems.stream()
                    .filter(CheckMenuItem::isSelected)
                    .map(CheckMenuItem::getText)
                    .toList();
            contraindicationChoices.setText(selectedNames.isEmpty()
                    ? "No contraindications selected"
                    : String.join(", ", selectedNames));
        };
        contraindicationItems.forEach(item -> item.setOnAction(event -> refreshContraindicationLabel.run()));
        contraindicationChoices.setMaxWidth(Double.MAX_VALUE);
        Label error = new Label();
        error.setWrapText(true);

        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(8);
        fields.addRow(0, new Label("Name"), name);
        fields.addRow(1, new Label("Target profile"), profile);
        fields.addRow(2, new Label("Anatomical district"), district);
        fields.addRow(3, new Label("Maximum difficulty"), maximumDifficulty);
        fields.addRow(4, new Label("Patient contraindications"), contraindicationChoices);
        GridPane.setHgrow(name, Priority.ALWAYS);
        GridPane.setHgrow(profile, Priority.ALWAYS);
        GridPane.setHgrow(district, Priority.ALWAYS);
        GridPane.setHgrow(maximumDifficulty, Priority.ALWAYS);
        GridPane.setHgrow(contraindicationChoices, Priority.ALWAYS);
        Label contraindicationHelp = new Label(
                "Exercises with no contraindications recorded remain eligible.");
        contraindicationHelp.setWrapText(true);

        Dialog<Void> dialog = new Dialog<>();
        dialog.initOwner(getScene().getWindow());
        dialog.setTitle("Generate Smart Protocol");
        dialog.getDialogPane().setPrefWidth(430);
        dialog.getDialogPane().setContent(new VBox(10,
                new Label("Create a protocol using the selected patient constraints."),
                fields, contraindicationHelp, error));
        ButtonType generate = new ButtonType("Generate", ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().add(generate);
        dialog.getDialogPane().lookupButton(generate).addEventFilter(ActionEvent.ACTION, event -> {
            java.util.Set<ExerciseContraindication> selectedContraindications = contraindicationItems.stream()
                    .filter(CheckMenuItem::isSelected)
                    .map(check -> (ExerciseContraindication) check.getUserData())
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
            ClinicalProfileType selectedProfile = selectedMenuValue(profileItems);
            AnatomicalDistrict selectedDistrict = selectedMenuValue(districtItems);
            Integer selectedMaximumDifficulty = selectedMenuValue(difficultyItems);
            var result = controller.tryGenerateSmartProtocol(name.getText(), selectedProfile,
                    selectedDistrict, selectedMaximumDifficulty, selectedContraindications);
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

    private static CheckMenuItem checkMenuItem(String label, Object value) {
        CheckMenuItem item = new CheckMenuItem(label);
        item.setUserData(value);
        return item;
    }

    private static MenuButton createExclusiveMenu(
            String prompt,
            String accessibleText,
            List<CheckMenuItem> items
    ) {
        MenuButton menu = new MenuButton(prompt);
        menu.setAccessibleText(accessibleText);
        menu.setMaxWidth(Double.MAX_VALUE);
        menu.getItems().setAll(items);
        items.forEach(item -> item.setOnAction(event -> {
            if (item.isSelected()) {
                items.stream().filter(other -> other != item).forEach(other -> other.setSelected(false));
            }
            menu.setText(items.stream()
                    .filter(CheckMenuItem::isSelected)
                    .map(CheckMenuItem::getText)
                    .findFirst()
                    .orElse(prompt));
        }));
        return menu;
    }

    private static <T> T selectedMenuValue(List<CheckMenuItem> items) {
        return items.stream()
                .filter(CheckMenuItem::isSelected)
                .map(item -> (T) item.getUserData())
                .findFirst()
                .orElse(null);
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
        var executor = protocolUndoManager.getExecutor(protocol);
        ListView<RehabilitationExercise> catalogExercises =
                new ListView<>(FXCollections.observableArrayList(catalog.getExercises()));
        catalogExercises.setCellFactory(list -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(RehabilitationExercise exercise, boolean empty) {
                super.updateItem(exercise, empty);
                if (empty || exercise == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label name = new Label(exercise.name());
                    setText(null);
                    setGraphic(new VBox(1, name, new ClinicalTagsView(exercise)));
                }
            }
        });
        TreeItem<ProtocolComponent> protocolRoot = new TreeItem<>();
        protocolRoot.setExpanded(true);
        protocolRoot.getChildren().setAll(protocol.getComponents().stream()
                .map(this::createProtocolTreeItem).toList());
        TreeView<ProtocolComponent> protocolExercises = new TreeView<>(protocolRoot);
        protocolExercises.setShowRoot(false);
        protocolExercises.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        protocolExercises.setCellFactory(tree -> new TreeCell<>() {
            @Override
            protected void updateItem(ProtocolComponent component, boolean empty) {
                super.updateItem(component, empty);
                if (empty || component == null) {
                    setText(null);
                    setGraphic(null);
                } else if (component instanceof Organization.TherapyModule module) {
                    int count = module.getExercises().size();
                    setText("Module · " + module.getName() + " (" + count
                            + (count == 1 ? " exercise)" : " exercises)"));
                    setGraphic(null);
                } else if (component instanceof RehabilitationExercise exercise) {
                    Label name = new Label(exercise.name());
                    setText(null);
                    setGraphic(new VBox(1, name, new ClinicalTagsView(exercise)));
                } else {
                    setText(component.getName());
                    setGraphic(null);
                }
            }
        });
        Label status = new Label();
        status.setWrapText(true);

        Button undo = new Button("↶");
        undo.getStyleClass().add("history-arrow-button");
        undo.setAccessibleText("Undo");
        undo.setTooltip(new Tooltip("Undo"));
        undo.visibleProperty().bind(executor.isUndoStackNotEmptyProperty());
        Button redo = new Button("↷");
        redo.getStyleClass().add("history-arrow-button");
        redo.setAccessibleText("Redo");
        redo.setTooltip(new Tooltip("Redo"));
        redo.visibleProperty().bind(executor.isRedoStackNotEmptyProperty());
        Runnable refreshAfterHistory = () -> {
            protocolExercises.getSelectionModel().clearSelection();
            refreshProtocolTree(protocolRoot, protocol);
        };
        undo.setOnAction(event -> applyHistoryAction(
                protocol, executor, true, refreshAfterHistory, status, "Protocol change undone"));
        redo.setOnAction(event -> applyHistoryAction(
                protocol, executor, false, refreshAfterHistory, status, "Protocol change redone"));

        Button add = new Button("Add");
        add.getStyleClass().addAll("protocol-action-button", "protocol-catalog-add-button");
        add.setOnAction(event -> {
            for (RehabilitationExercise exercise : List.copyOf(catalogExercises.getSelectionModel().getSelectedItems())) {
                var result = controller.tryAddExerciseToProtocol(protocol, exercise, executor);
                if (!result.isSuccess()) {
                    status.setText(result.errorMessage());
                    break;
                }
                status.setText("Added exercises to " + protocol.name());
            }
            refreshProtocolTree(protocolRoot, protocol);
        });

        Button remove = new Button("Remove");
        remove.setOnAction(event -> {
            var selectedItems = List.copyOf(protocolExercises.getSelectionModel().getSelectedItems());
            var componentIndices = selectedItems.stream()
                    .map(protocolRoot.getChildren()::indexOf)
                    .sorted()
                    .toList();
            boolean changed = false;
            for (int index = componentIndices.size() - 1; index >= 0; index--) {
                int componentIndex = componentIndices.get(index);
                if (componentIndex < 0
                        || !(protocol.getComponents().get(componentIndex) instanceof RehabilitationExercise)) {
                    status.setText("Modules cannot be removed with this action");
                    return;
                }
                int exerciseIndex = protocol.getComponents().subList(0, componentIndex).stream()
                        .mapToInt(component -> component.getExercises().size())
                        .sum();
                var result = controller.tryRemoveExerciseFromProtocol(protocol, exerciseIndex, executor);
                if (!result.isSuccess()) {
                    status.setText(result.errorMessage());
                    break;
                }
                changed = true;
                status.setText("Removed exercises from " + protocol.name());
            }
            if (changed) {
                protocolExercises.getSelectionModel().clearSelection();
                refreshProtocolTree(protocolRoot, protocol);
            }
        });

        Button duplicate = new Button("Duplicate");
        duplicate.setOnAction(event -> {
            TreeItem<ProtocolComponent> selectedItem = protocolExercises.getSelectionModel().getSelectedItem();
            if (selectedItem == null || !(selectedItem.getValue() instanceof Organization.TherapyModule module)) {
                status.setText("Select a module to duplicate");
                return;
            }
            Organization.TherapyModule[] duplicateResult = new Organization.TherapyModule[1];
            if (!recordModuleChange(protocol, executor, () -> {
                var result = controller.tryDuplicateModule(protocol, module);
                if (!result.isSuccess()) {
                    throw new IllegalArgumentException(result.errorMessage());
                }
                duplicateResult[0] = result.module();
            }, status)) {
                return;
            }
            status.setText("Created module: " + duplicateResult[0].getName());
            refreshProtocolTree(protocolRoot, protocol);
        });

        Button deleteModule = new Button("Delete");
        deleteModule.setOnAction(event -> {
            TreeItem<ProtocolComponent> selectedItem = protocolExercises.getSelectionModel().getSelectedItem();
            if (selectedItem == null || !(selectedItem.getValue() instanceof Organization.TherapyModule module)) {
                status.setText("Select a module to delete");
                return;
            }
            if (!recordModuleChange(protocol, executor, () -> {
                var result = controller.tryDeleteModule(protocol, module);
                if (!result.isSuccess()) {
                    throw new IllegalArgumentException(result.errorMessage());
                }
            }, status)) {
                return;
            }
            protocolExercises.getSelectionModel().clearSelection();
            refreshProtocolTree(protocolRoot, protocol);
            status.setText("Deleted module: " + module.getName());
        });

        Button ungroupModule = new Button("Ungroup");
        ungroupModule.setOnAction(event -> {
            TreeItem<ProtocolComponent> selectedItem = protocolExercises.getSelectionModel().getSelectedItem();
            if (selectedItem == null || !(selectedItem.getValue() instanceof Organization.TherapyModule module)) {
                status.setText("Select a module to ungroup");
                return;
            }
            if (!recordModuleChange(protocol, executor, () -> {
                var result = controller.tryUngroupModule(protocol, module);
                if (!result.isSuccess()) {
                    throw new IllegalArgumentException(result.errorMessage());
                }
            }, status)) {
                return;
            }
            protocolExercises.getSelectionModel().clearSelection();
            refreshProtocolTree(protocolRoot, protocol);
            status.setText("Ungrouped module: " + module.getName());
        });

        Button removeFromModule = new Button("Remove from module");
        removeFromModule.setOnAction(event -> {
            List<TreeItem<ProtocolComponent>> selectedItems =
                    List.copyOf(protocolExercises.getSelectionModel().getSelectedItems());
            if (selectedItems.isEmpty()) {
                status.setText("Select one or more exercises inside a module");
                return;
            }
            TreeItem<ProtocolComponent> moduleItem = selectedItems.get(0).getParent();
            if (moduleItem == null || !(moduleItem.getValue() instanceof Organization.TherapyModule module)
                    || selectedItems.stream().anyMatch(item -> item.getParent() != moduleItem
                            || !(item.getValue() instanceof RehabilitationExercise))) {
                status.setText("Select exercises from the same module");
                return;
            }
            List<Integer> selectedPositions = selectedItems.stream()
                    .map(moduleItem.getChildren()::indexOf)
                    .sorted()
                    .toList();
            if (!recordModuleChange(protocol, executor, () -> {
                var result = controller.tryRemoveExercisesFromModule(protocol, module, selectedPositions);
                if (!result.isSuccess()) {
                    throw new IllegalArgumentException(result.errorMessage());
                }
            }, status)) {
                return;
            }
            protocolExercises.getSelectionModel().clearSelection();
            refreshProtocolTree(protocolRoot, protocol);
            status.setText("Removed selected exercises from module: " + module.getName());
        });

        Button moveModuleUp = new Button("↑");
        moveModuleUp.setAccessibleText("Move module up");
        moveModuleUp.setTooltip(new Tooltip("Move module up"));
        moveModuleUp.setOnAction(event -> moveSelectedModule(
                protocol, protocolExercises, -1, executor, status));
        Button moveModuleDown = new Button("↓");
        moveModuleDown.setAccessibleText("Move module down");
        moveModuleDown.setTooltip(new Tooltip("Move module down"));
        moveModuleDown.setOnAction(event -> moveSelectedModule(
                protocol, protocolExercises, 1, executor, status));

        Button addToModule = new Button("Add to group");
        addToModule.setOnAction(event -> {
            List<TreeItem<ProtocolComponent>> selectedItems =
                    List.copyOf(protocolExercises.getSelectionModel().getSelectedItems());
            var destination = selectedDestinationModule(selectedItems, protocolRoot);
            if (destination == null) {
                status.setText("Select one module and at least one standalone exercise");
                return;
            }
            var module = (Organization.TherapyModule) destination.getValue();
            var displayedRows = protocolRoot.getChildren();
            List<Integer> selectedPositions = selectedItems.stream()
                    .filter(item -> item != destination)
                    .map(displayedRows::indexOf)
                    .toList();
            List<ProtocolComponent> displayedOrder = displayedRows.stream().map(TreeItem::getValue).toList();
            if (!recordModuleChange(protocol, executor, () -> {
                var result = controller.tryMoveExercisesToModule(protocol, module, selectedPositions, displayedOrder);
                if (!result.isSuccess()) {
                    throw new IllegalArgumentException(result.errorMessage());
                }
            }, status)) {
                return;
            }
            status.setText("Added exercises to " + module.getName());
            protocolExercises.getSelectionModel().clearSelection();
            refreshProtocolTree(protocolRoot, protocol);
            protocolRoot.getChildren().stream()
                    .filter(item -> item.getValue() == module)
                    .findFirst()
                    .ifPresent(item -> item.setExpanded(true));
        });

        Button group = new Button("Group into module");
        group.setOnAction(event -> {
            List<TreeItem<ProtocolComponent>> selectedItems =
                    List.copyOf(protocolExercises.getSelectionModel().getSelectedItems());
            if (selectedItems.size() < 2) {
                status.setText("Select at least two exercises");
                return;
            }
            if (selectedItems.stream().anyMatch(item -> !(item.getValue() instanceof RehabilitationExercise))) {
                status.setText("Select individual exercises to create a module");
                return;
            }
            if (selectedItems.stream().anyMatch(item -> item.getParent() != protocolRoot)) {
                status.setText("Select exercises at the protocol level to create a module");
                return;
            }
            var displayedRows = protocolRoot.getChildren();
            List<Integer> selectedPositions = selectedItems.stream()
                    .map(displayedRows::indexOf)
                    .toList();
            List<ProtocolComponent> displayedOrder = displayedRows.stream().map(TreeItem::getValue).toList();
            TextField moduleNameField = new TextField();
            moduleNameField.setPromptText("Module name");
            Label moduleNameError = new Label();
            moduleNameError.setWrapText(true);
            Dialog<Void> nameDialog = new Dialog<>();
            nameDialog.initOwner(getScene().getWindow());
            nameDialog.setTitle("Create Therapy Module");
            nameDialog.setHeaderText("Group the selected exercises");
            nameDialog.getDialogPane().setPrefWidth(360);
            GridPane moduleNameFields = new GridPane();
            moduleNameFields.setHgap(10);
            moduleNameFields.setVgap(8);
            moduleNameFields.addRow(0, new Label("Module name:"), moduleNameField);
            moduleNameFields.add(moduleNameError, 0, 1, 2, 1);
            GridPane.setHgrow(moduleNameField, Priority.ALWAYS);
            moduleNameError.setStyle("-fx-text-fill: #b42318;");
            nameDialog.getDialogPane().setContent(moduleNameFields);
            ButtonType createModule = new ButtonType("Create", ButtonType.OK.getButtonData());
            nameDialog.getDialogPane().getButtonTypes().addAll(createModule, ButtonType.CANCEL);
            nameDialog.getDialogPane().lookupButton(createModule).addEventFilter(ActionEvent.ACTION, actionEvent -> {
                Organization.TherapyModule[] createdModule = new Organization.TherapyModule[1];
                try {
                    executor.execute(new moEditCommand(protocol, () -> {
                        var result = controller.tryGroupExercisesInModule(
                                protocol, moduleNameField.getText(), selectedPositions, displayedOrder);
                        if (!result.isSuccess()) {
                            throw new IllegalArgumentException(result.errorMessage());
                        }
                        createdModule[0] = result.module();
                    }));
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    moduleNameError.setText(exception.getMessage());
                    actionEvent.consume();
                    return;
                }
                status.setText("Created module: " + createdModule[0].getName());
                protocolExercises.getSelectionModel().clearSelection();
                refreshProtocolTree(protocolRoot, protocol);
            });
            nameDialog.showAndWait();
        });

        Button moveUp = new Button("↑");
        moveUp.setAccessibleText("Move exercise up");
        moveUp.setTooltip(new Tooltip("Move exercise up"));
        moveUp.setOnAction(event -> moveSelectedExercise(protocol, protocolExercises, -1, executor, status));
        Button moveDown = new Button("↓");
        moveDown.setAccessibleText("Move exercise down");
        moveDown.setTooltip(new Tooltip("Move exercise down"));
        moveDown.setOnAction(event -> moveSelectedExercise(protocol, protocolExercises, 1, executor, status));

        Button[] moduleActions = {moveModuleUp, moveModuleDown, duplicate, deleteModule, ungroupModule};
        Button[] exerciseActions = {group, remove};
        Button[] moveActions = {moveUp, moveDown};
        for (Button button : new Button[] {group, remove, moveUp, moveDown,
                duplicate, addToModule, deleteModule, ungroupModule, removeFromModule, moveModuleUp, moveModuleDown}) {
            button.getStyleClass().add("protocol-action-button");
            button.setVisible(false);
            button.setManaged(false);
        }
        HBox protocolActions = new HBox(8, group, remove, moveUp, moveDown,
                moveModuleUp, moveModuleDown, duplicate, addToModule, deleteModule, ungroupModule, removeFromModule);
        protocolActions.setAlignment(Pos.CENTER_LEFT);
        protocolActions.getStyleClass().add("protocol-actions-bar");
        VBox protocolActionArea = new VBox(6, protocolActions);
        protocolActionArea.getStyleClass().add("protocol-action-area");
        protocolActionArea.setVisible(false);
        protocolActionArea.setManaged(false);
        protocolExercises.getSelectionModel().getSelectedItems().addListener(
                (ListChangeListener<TreeItem<ProtocolComponent>>) change -> {
                    List<TreeItem<ProtocolComponent>> selected =
                            List.copyOf(protocolExercises.getSelectionModel().getSelectedItems());
                    boolean moduleSelected = selected.size() == 1
                            && selected.get(0).getValue() instanceof Organization.TherapyModule;
                    boolean nestedExercisesSelected = !selected.isEmpty()
                            && selected.get(0).getParent() != null
                            && selected.get(0).getParent().getValue() instanceof Organization.TherapyModule
                            && selected.stream().allMatch(item -> item.getParent() == selected.get(0).getParent()
                                    && item.getValue() instanceof RehabilitationExercise);
                    boolean standaloneSelected = !selected.isEmpty()
                            && selected.stream().allMatch(item -> item.getParent() == protocolRoot
                                    && item.getValue() instanceof RehabilitationExercise);
                    boolean canAddToModule = selectedDestinationModule(selected, protocolRoot) != null;
                    addToModule.setVisible(canAddToModule);
                    addToModule.setManaged(canAddToModule);
                    boolean singleExerciseInModule = selected.size() == 1
                            && selected.get(0).getParent() != protocolRoot
                            && selected.get(0).getParent() != null
                            && selected.get(0).getParent().getValue() instanceof Organization.TherapyModule
                            && selected.get(0).getValue() instanceof RehabilitationExercise;
                    setActionsVisible(moduleActions, moduleSelected);
                    setActionsVisible(new Button[] {removeFromModule}, nestedExercisesSelected);
                    if (moduleSelected) {
                        int index = protocolRoot.getChildren().indexOf(selected.get(0));
                        boolean sessionLocked = controller.isCurrentSessionProtocol(protocol);
                        moveModuleUp.setDisable(sessionLocked || index <= 0);
                        moveModuleDown.setDisable(sessionLocked
                                || index < 0 || index >= protocolRoot.getChildren().size() - 1);
                        String movementHelp = sessionLocked
                                ? "Choose New Session before moving this module"
                                : "Move module";
                        moveModuleUp.setTooltip(new Tooltip(movementHelp + " up"));
                        moveModuleDown.setTooltip(new Tooltip(movementHelp + " down"));
                    }
                    setActionsVisible(exerciseActions, standaloneSelected);
                    boolean singleExercise = standaloneSelected && selected.size() == 1;
                    setActionsVisible(moveActions, singleExercise || singleExerciseInModule);
                    if (singleExercise) {
                        int index = protocolRoot.getChildren().indexOf(selected.get(0));
                        moveUp.setDisable(index <= 0);
                        moveDown.setDisable(index < 0 || index >= protocolRoot.getChildren().size() - 1);
                    } else if (singleExerciseInModule) {
                        TreeItem<ProtocolComponent> selectedExercise = selected.get(0);
                        var moduleItem = selectedExercise.getParent();
                        var module = (Organization.TherapyModule) moduleItem.getValue();
                        int index = exerciseIndexWithinModule(moduleItem, selectedExercise);
                        boolean sessionLocked = controller.isCurrentSessionProtocol(protocol);
                        moveUp.setDisable(sessionLocked || !canMoveModuleExercise(module, index, -1));
                        moveDown.setDisable(sessionLocked || !canMoveModuleExercise(module, index, 1));
                        String movementHelp = sessionLocked
                                ? "Choose New Session before reordering exercises in this module"
                                : "Move exercise within module";
                        moveUp.setTooltip(new Tooltip(movementHelp + " up"));
                        moveDown.setTooltip(new Tooltip(movementHelp + " down"));
                    }
                    boolean showActions = moduleSelected || nestedExercisesSelected || standaloneSelected
                            || singleExerciseInModule || canAddToModule;
                    protocolActionArea.setVisible(showActions);
                    protocolActionArea.setManaged(showActions);
                    if (standaloneSelected) {
                        group.setVisible(selected.size() >= 2);
                        group.setManaged(selected.size() >= 2);
                    }
                });
        TitledPane protocolExercisePane = protocolItemsPane(protocolExercises, protocolActionArea);
        HBox lists = new HBox(12, exerciseList("Exercise Catalog", catalogExercises, add),
                protocolExercisePane);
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

        HBox historyControls = new HBox(8, undo, redo);
        historyControls.setAlignment(Pos.TOP_RIGHT);
        historyControls.getStylesheets().setAll(getScene().getStylesheets());
        HBox editorHeader = new HBox(12, fields, historyControls);
        HBox.setHgrow(fields, Priority.ALWAYS);

        dialog.getDialogPane().setContent(new VBox(8, editorHeader, lists, status));
        dialog.getDialogPane().setPrefWidth(800);
        dialog.getDialogPane().getButtonTypes().add(new ButtonType("Close", ButtonType.CLOSE.getButtonData()));
        dialog.showAndWait();
    }

    private TitledPane exerciseList(String title, ListView<?> exercises, javafx.scene.Node action) {
        exercises.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        exercises.setPrefSize(340, 220);
        action.visibleProperty().bind(exercises.getSelectionModel().selectedItemProperty().isNotNull());
        action.managedProperty().bind(action.visibleProperty());
        TitledPane section = new TitledPane(title, new VBox(6, exercises, action));
        section.setCollapsible(false);
        section.setPrefWidth(380);
        section.setMinWidth(360);
        HBox.setHgrow(section, Priority.ALWAYS);
        return section;
    }

    private static TreeItem<ProtocolComponent> selectedDestinationModule(
            List<TreeItem<ProtocolComponent>> selected, TreeItem<ProtocolComponent> protocolRoot) {
        if (selected.size() < 2) {
            return null;
        }
        TreeItem<ProtocolComponent> destination = null;
        for (var item : selected) {
            if (item.getParent() != protocolRoot) {
                return null;
            }
            if (item.getValue() instanceof Organization.TherapyModule) {
                if (destination != null) {
                    return null;
                }
                destination = item;
            } else if (!(item.getValue() instanceof RehabilitationExercise)) {
                return null;
            }
        }
        return destination;
    }

    private static void setActionsVisible(Button[] actions, boolean visible) {
        for (Button action : actions) {
            action.setVisible(visible);
            action.setManaged(visible);
        }
    }

    private TitledPane protocolItemsPane(TreeView<ProtocolComponent> items, javafx.scene.Node actions) {
        items.setPrefSize(340, 220);
        TitledPane section = new TitledPane("Protocol Items", new VBox(6, items, actions));
        section.setCollapsible(false);
        section.setPrefWidth(380);
        section.setMinWidth(360);
        HBox.setHgrow(section, Priority.ALWAYS);
        return section;
    }

    private TreeItem<ProtocolComponent> createProtocolTreeItem(ProtocolComponent component) {
        TreeItem<ProtocolComponent> item = new TreeItem<>(component);
        if (component instanceof Organization.TherapyModule module) {
            item.getChildren().setAll(module.getComponents().stream()
                    .map(this::createProtocolTreeItem)
                    .toList());
            item.setExpanded(false);
        }
        return item;
    }

    private void applyHistoryAction(TherapyProtocol protocol, prCommandExecutor executor, boolean undo,
                                    Runnable refresh,
                                    Label status, String successMessage) {
        var result = undo
                ? controller.tryUndoProtocolChange(protocol, executor)
                : controller.tryRedoProtocolChange(protocol, executor);
        if (!result.isSuccess()) {
            status.setText(result.errorMessage());
            return;
        }
        refresh.run();
        status.setText(successMessage);
    }

    private boolean recordModuleChange(TherapyProtocol protocol, prCommandExecutor executor,
                                       Runnable change, Label status) {
        try {
            executor.execute(new moEditCommand(protocol, change));
            return true;
        } catch (IllegalArgumentException | IllegalStateException exception) {
            status.setText(exception.getMessage());
            return false;
        }
    }

    private void refreshProtocolTree(
            TreeItem<ProtocolComponent> root,
            TherapyProtocol protocol) {
        root.getChildren().setAll(protocol.getComponents().stream()
                .map(this::createProtocolTreeItem)
                .toList());
    }

    private void moveSelectedExercise(TherapyProtocol protocol, TreeView<ProtocolComponent> tree, int direction,
                                      prCommandExecutor executor, Label status) {
        var selection = tree.getSelectionModel();
        var selected = selection.getSelectedItem();
        if (selection.getSelectedItems().size() != 1 || selected == null) {
            return;
        }
        if (selected.getParent() != tree.getRoot()) {
            if (!(selected.getValue() instanceof RehabilitationExercise)
                    || !(selected.getParent().getValue() instanceof Organization.TherapyModule module)) {
                return;
            }
            TreeItem<ProtocolComponent> moduleItem = selected.getParent();
            int from = exerciseIndexWithinModule(moduleItem, selected);
            int destination;
            try {
                destination = module.exerciseMoveDestinationIndex(from, direction);
            } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
                status.setText(exception.getMessage());
                return;
            }
            String error = controller.tryMoveExerciseWithinModule(protocol, module, from, direction, executor);
            if (error != null) {
                status.setText(error);
                return;
            }
            boolean expanded = moduleItem.isExpanded();
            moduleItem.getChildren().setAll(module.getComponents().stream()
                    .map(this::createProtocolTreeItem)
                    .toList());
            moduleItem.setExpanded(expanded);
            TreeItem<ProtocolComponent> moved = exerciseTreeItemAt(moduleItem, destination);
            selection.clearSelection();
            if (moved != null) {
                int row = tree.getRow(moved);
                if (row >= 0) {
                    selection.clearAndSelect(row);
                    tree.scrollTo(row);
                }
            }
            status.setText("Exercise reordered within module");
            return;
        }
        var siblings = tree.getRoot().getChildren();
        int from = siblings.indexOf(selected);
        int to = from + direction;
        if (from < 0 || to < 0 || to >= siblings.size()) {
            return;
        }
        var displayedOrder = siblings.stream().map(TreeItem::getValue).toList();
        String error = controller.tryMoveExerciseInProtocol(protocol, from, to, displayedOrder, executor);
        if (error != null) {
            status.setText(error);
            return;
        }
        var reordered = new ArrayList<>(siblings);
        reordered.add(to, reordered.remove(from));
        // Restore selection after reordering so the move buttons use the new position.
        selection.clearSelection();
        siblings.setAll(reordered);
        int row = tree.getRow(selected);
        selection.clearAndSelect(row);
        tree.scrollTo(row);
        status.setText("Exercise reordered");
    }

    private boolean canMoveModuleExercise(Organization.TherapyModule module, int index, int direction) {
        try {
            module.exerciseMoveDestinationIndex(index, direction);
            return true;
        } catch (IllegalArgumentException | IndexOutOfBoundsException exception) {
            return false;
        }
    }

    private int exerciseIndexWithinModule(
            TreeItem<ProtocolComponent> moduleItem, TreeItem<ProtocolComponent> selectedExercise) {
        int index = 0;
        for (TreeItem<ProtocolComponent> child : moduleItem.getChildren()) {
            if (child == selectedExercise) {
                return index;
            }
            index += child.getValue().getExercises().size();
        }
        return -1;
    }

    private TreeItem<ProtocolComponent> exerciseTreeItemAt(
            TreeItem<ProtocolComponent> parent, int exerciseIndex) {
        int offset = 0;
        for (TreeItem<ProtocolComponent> child : parent.getChildren()) {
            int childSize = child.getValue().getExercises().size();
            if (exerciseIndex < offset + childSize) {
                if (child.getValue() instanceof RehabilitationExercise) {
                    return child;
                }
                if (child.getValue() instanceof Organization.TherapyModule nested) {
                    return exerciseTreeItemAt(child, exerciseIndex - offset);
                }
            }
            offset += childSize;
        }
        return null;
    }

    private void moveSelectedModule(TherapyProtocol protocol, TreeView<ProtocolComponent> tree, int direction,
                                    prCommandExecutor executor, Label status) {
        var selection = tree.getSelectionModel();
        var selected = selection.getSelectedItem();
        if (selection.getSelectedItems().size() != 1 || selected == null
                || !(selected.getValue() instanceof Organization.TherapyModule module)) {
            return;
        }
        var siblings = tree.getRoot().getChildren();
        int from = siblings.indexOf(selected);
        int to = from + direction;
        if (from < 0 || to < 0 || to >= siblings.size()) {
            return;
        }
        if (!recordModuleChange(protocol, executor, () -> {
            String error = controller.tryMoveModuleInProtocol(protocol, module, to);
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
        }, status)) {
            return;
        }
        TreeItem<ProtocolComponent> root = tree.getRoot();
        selection.clearSelection();
        refreshProtocolTree(root, protocol);
        TreeItem<ProtocolComponent> movedModule = root.getChildren().stream()
                .filter(item -> item.getValue() == module)
                .findFirst()
                .orElse(null);
        if (movedModule != null) {
            int row = tree.getRow(movedModule);
            if (row >= 0) {
                selection.clearAndSelect(row);
                tree.scrollTo(row);
            }
        }
        status.setText("Module moved");
    }
}
