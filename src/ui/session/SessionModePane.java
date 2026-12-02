package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.List;
import javafx.beans.InvalidationListener;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import medsim.ClinicalProfileType;
import ui.session.SessionSetup.Mode;

final class SessionModePane extends TitledPane {
    private final RadioButton singleMode = new RadioButton("Single");
    private final RadioButton protocolMode = new RadioButton("Protocol");
    private final ComboBox<RehabilitationExercise> exerciseChoices = new ComboBox<>();
    private final ComboBox<TherapyProtocol> protocolChoices = new ComboBox<>();
    private final ComboBox<ClinicalProfileType> profileChoices = new ComboBox<>(
            FXCollections.observableArrayList(ClinicalProfileType.values()));
    private final VBox modeSelection = new VBox(6);
    private final Button start = new Button("Start");
    private final Label startError = new Label();

    // Binds the selectors to the idle setup and forwards the Start button press.
    SessionModePane(SessionSetup setup, Runnable onStart) {
        setText("Mode");
        setCollapsible(false);
        setContent(createContent(setup));

        exerciseChoices.valueProperty().bindBidirectional(setup.exerciseProperty());
        profileChoices.valueProperty().bindBidirectional(setup.profileProperty());
        protocolChoices.valueProperty().bindBidirectional(setup.protocolProperty());
        start.visibleProperty().bind(modeSelection.disableProperty().not().and(setup.canStart()));
        start.disableProperty().bind(start.visibleProperty().not());

        singleMode.setOnAction(event -> showChoices(exerciseChoices));
        protocolMode.setOnAction(event -> showChoices(protocolChoices));
        InvalidationListener clearStartError = observable -> startError.setText("");
        setup.selectedExercisesProperty().addListener(clearStartError);
        setup.profileProperty().addListener(clearStartError);
        start.setOnAction(event -> {
            startError.setText("");
            try {
                onStart.run();
            } catch (IllegalStateException exception) {
                startError.setText(exception.getMessage());
            }
        });
    }

    // Refreshes the choices in Single mode.
    void refreshExercises(List<RehabilitationExercise> exercises) {
        refreshChoices(exerciseChoices, exercises);
    }

    // Enables or disables the mode and selection controls.
    void setSetupAllowed(boolean allowed) {
        modeSelection.setDisable(!allowed);
    }

    // Refreshes the choices in Protocol mode.
    void refreshProtocols(List<TherapyProtocol> protocols) {
        refreshChoices(protocolChoices, protocols);
    }

    // Lays out the mode selectors, Start button, and any error from a failed start.
    private VBox createContent(SessionSetup setup) {
        ToggleGroup modes = new ToggleGroup();
        singleMode.setToggleGroup(modes);
        protocolMode.setToggleGroup(modes);
        singleMode.setUserData(Mode.SINGLE);
        protocolMode.setUserData(Mode.PROTOCOL);
        selectMode(modes, setup.modeProperty().get());
        modes.selectedToggleProperty().addListener((observable, old, selected) ->
                setup.modeProperty().set(selected == null ? null : (Mode) selected.getUserData()));
        setup.modeProperty().addListener((observable, old, selected) -> selectMode(modes, selected));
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
        protocolChoices.setCellFactory(list -> protocolCell(null));
        protocolChoices.setButtonCell(protocolCell(protocolChoices.getPromptText()));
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
        startError.setWrapText(true);
        startError.visibleProperty().bind(startError.textProperty().isNotEmpty());
        startError.managedProperty().bind(startError.visibleProperty());
        return new VBox(6, modeContent, startError);
    }

    private ListCell<TherapyProtocol> protocolCell(String emptyText) {
        return new ListCell<>() {
            @Override
            protected void updateItem(TherapyProtocol protocol, boolean empty) {
                super.updateItem(protocol, empty);
                textProperty().unbind();
                if (empty || protocol == null) {
                    setText(emptyText);
                } else {
                    textProperty().bind(protocol.nameProperty());
                }
            }
        };
    }

    // Keeps the selected radio button in sync when the setup mode changes.
    private void selectMode(ToggleGroup modes, Mode mode) {
        if (mode == null) {
            modes.selectToggle(null);
            return;
        }
        modes.selectToggle(switch (mode) {
            case SINGLE -> singleMode;
            case PROTOCOL -> protocolMode;
        });
    }

    // Opens the dropdown when it has choices and its window is visible.
    private void showChoices(ComboBox<?> choices) {
        var scene = getScene();
        if (scene != null && scene.getWindow() != null && scene.getWindow().isShowing()
                && !choices.getItems().isEmpty()) {
            choices.show();
        }
    }

    // Replaces the options and preserves the previous selection if it is still available.
    private static <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }
}
