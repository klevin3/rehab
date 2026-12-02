package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.beans.property.ListProperty;
import javafx.beans.property.ObjectProperty;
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
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import medsim.ClinicalProfileType;

final class SessionSetupPane extends TitledPane {
    private final RadioButton singleMode = new RadioButton("Single");
    private final RadioButton protocolMode = new RadioButton("Protocol");
    private final ComboBox<RehabilitationExercise> exerciseChoices = new ComboBox<>();
    private final ComboBox<TherapyProtocol> protocolChoices = new ComboBox<>();
    private final ComboBox<ClinicalProfileType> profileChoices = new ComboBox<>(
            FXCollections.observableArrayList(ClinicalProfileType.values()));
    private final ObjectProperty<ClinicalProfileType> selectedProtocolProfile = new SimpleObjectProperty<>();
    private final ListProperty<RehabilitationExercise> selectedProtocolExercises =
            new SimpleListProperty<>(FXCollections.emptyObservableList());
    private final ObservableList<RehabilitationExercise> singleExercisePreview = FXCollections.observableArrayList();
    private final VBox modeSelection = new VBox(6);
    private final Button start = new Button("Start");
    private final Label message = new Label();
    private final Runnable onSelectionChanged;

    SessionSetupPane(Runnable onSelectionChanged,
                     BiConsumer<RehabilitationExercise, ClinicalProfileType> onStartExercise,
                     Consumer<TherapyProtocol> onStartProtocol) {
        this.onSelectionChanged = onSelectionChanged;
        setText("Mode");
        setCollapsible(false);
        setContent(createContent());
        bindStartVisibility();

        singleMode.setOnAction(event -> selectMode(exerciseChoices));
        protocolMode.setOnAction(event -> selectMode(protocolChoices));
        exerciseChoices.valueProperty().addListener((observable, old, current) -> onSelectionChanged.run());
        profileChoices.valueProperty().addListener((observable, old, current) -> onSelectionChanged.run());
        protocolChoices.valueProperty().addListener((observable, old, current) -> {
            selectedProtocolExercises.set(current == null ? FXCollections.emptyObservableList() : current.getExercises());
            if (current == null) {
                selectedProtocolProfile.unbind();
                selectedProtocolProfile.set(null);
            } else {
                selectedProtocolProfile.bind(current.targetProfileProperty());
            }
            onSelectionChanged.run();
        });
        selectedProtocolExercises.addListener(
                (ListChangeListener<RehabilitationExercise>) change -> onSelectionChanged.run());
        selectedProtocolProfile.addListener((observable, old, current) -> onSelectionChanged.run());
        start.setOnAction(event -> {
            try {
                if (singleMode.isSelected()) {
                    onStartExercise.accept(exerciseChoices.getValue(), profileChoices.getValue());
                } else {
                    onStartProtocol.accept(protocolChoices.getValue());
                }
            } catch (IllegalStateException exception) {
                message.setText(exception.getMessage());
            }
        });
    }

    void refreshExercises(List<RehabilitationExercise> exercises) {
        refreshChoices(exerciseChoices, exercises);
        onSelectionChanged.run();
    }

    void setSetupAllowed(boolean allowed) {
        modeSelection.setDisable(!allowed);
    }

    void refreshProtocols(List<TherapyProtocol> protocols) {
        refreshChoices(protocolChoices, protocols);
        onSelectionChanged.run();
    }

    ObservableList<RehabilitationExercise> selectedExercises() {
        if (singleMode.isSelected()) {
            RehabilitationExercise exercise = exerciseChoices.getValue();
            if (exercise != null) {
                if (singleExercisePreview.isEmpty() || singleExercisePreview.get(0) != exercise) {
                    singleExercisePreview.setAll(exercise);
                }
                return singleExercisePreview;
            }
            singleExercisePreview.clear();
        } else if (protocolMode.isSelected() && protocolChoices.getValue() != null) {
            return selectedProtocolExercises.get();
        }
        return null;
    }

    void refreshMessage(boolean sessionActive) {
        message.setText(sessionActive ? "" : selectionMessage());
    }

    private String selectionMessage() {
        if (singleMode.isSelected()) {
            if (exerciseChoices.getItems().isEmpty()) {
                return "No exercises in the catalog.";
            }
            if (exerciseChoices.getValue() != null && profileChoices.getValue() == null) {
                return "Select a patient profile to start.";
            }
        } else if (protocolMode.isSelected()) {
            TherapyProtocol protocol = protocolChoices.getValue();
            if (protocolChoices.getItems().isEmpty()) {
                return "No therapy protocols available.";
            }
            if (protocol != null && protocol.getTargetProfile() == null) {
                return "Assign a target patient profile to the protocol first";
            }
            if (protocol != null && !protocol.hasExercises()) {
                return "Add at least one exercise to the protocol before starting it";
            }
        }
        return "";
    }

    private VBox createContent() {
        ToggleGroup modes = new ToggleGroup();
        singleMode.setToggleGroup(modes);
        protocolMode.setToggleGroup(modes);
        singleMode.setMinWidth(68);
        protocolMode.setMinWidth(68);

        exerciseChoices.setPrefWidth(150);
        exerciseChoices.setAccessibleText("Single exercise");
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

        start.getStyleClass().add("session-button");
        start.managedProperty().bind(start.visibleProperty());
        modeSelection.getChildren().setAll(singleRow, protocolRow);
        BorderPane modeContent = new BorderPane(modeSelection);
        modeContent.setRight(start);
        BorderPane.setAlignment(start, Pos.CENTER_RIGHT);
        BorderPane.setMargin(start, new Insets(0, 0, 0, 12));
        message.setWrapText(true);
        message.visibleProperty().bind(message.textProperty().isNotEmpty());
        message.managedProperty().bind(message.visibleProperty());
        return new VBox(6, modeContent, message);
    }

    private void bindStartVisibility() {
        var singleReady = singleMode.selectedProperty()
                .and(exerciseChoices.valueProperty().isNotNull())
                .and(profileChoices.valueProperty().isNotNull());
        var protocolReady = protocolMode.selectedProperty()
                .and(protocolChoices.valueProperty().isNotNull())
                .and(selectedProtocolExercises.emptyProperty().not())
                .and(selectedProtocolProfile.isNotNull());
        start.visibleProperty().bind(modeSelection.disableProperty().not().and(singleReady.or(protocolReady)));
        start.disableProperty().bind(start.visibleProperty().not());
    }

    private void selectMode(ComboBox<?> choices) {
        onSelectionChanged.run();
        var scene = getScene();
        if (scene != null && scene.getWindow() != null && scene.getWindow().isShowing()
                && !choices.getItems().isEmpty()) {
            choices.show();
        }
    }

    private static <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }
}
