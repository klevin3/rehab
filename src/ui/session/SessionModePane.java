package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.List;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import medsim.ClinicalProfileType;
import ui.session.SessionSetup.AdaptiveResponse;
import ui.session.SessionSetup.Mode;

final class SessionModePane extends TitledPane {
    private static final String ADAPTIVE = "Adaptive";
    private static final String CIRCUIT = "Circuit";
    private static final String WHOLE_NUMBER_INPUT = "[0-9]*";
    private static final String PERCENT_INPUT = "[0-9]*(?:[.,][0-9]*)?";
    private static final double NUMBER_FIELD_WIDTH = 120;

    private final RadioButton singleMode = new RadioButton("Single");
    private final RadioButton protocolMode = new RadioButton("Protocol");
    private final ComboBox<RehabilitationExercise> exerciseChoices = new ComboBox<>();
    private final ComboBox<TherapyProtocol> protocolChoices = new ComboBox<>();
    private final ComboBox<String> modalityChoices = new ComboBox<>(
            FXCollections.observableArrayList("Sequential", ADAPTIVE, CIRCUIT));
    private final ComboBox<ClinicalProfileType> profileChoices = new ComboBox<>(
            FXCollections.observableArrayList(ClinicalProfileType.values()));
    private final TextField threshold = new TextField();
    private final ComboBox<AdaptiveResponse> response = new ComboBox<>(
            FXCollections.observableArrayList(AdaptiveResponse.values()));
    private final TextField amount = new TextField();
    private final TextField cycles = new TextField();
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
        modalityChoices.valueProperty().bindBidirectional(setup.modalityProperty());
        threshold.textProperty().bindBidirectional(setup.adaptiveThresholdProperty());
        response.valueProperty().bindBidirectional(setup.adaptiveResponseProperty());
        amount.textProperty().bindBidirectional(setup.adaptiveAmountProperty());
        cycles.textProperty().bindBidirectional(setup.circuitCyclesProperty());
        start.visibleProperty().bind(modeSelection.disableProperty().not()
                .and(setup.canStart()).and(hasRequiredModalityInputs()));
        start.disableProperty().bind(start.visibleProperty().not());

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

        exerciseChoices.setPrefWidth(240);
        exerciseChoices.setAccessibleText("Single exercise");
        exerciseChoices.setPromptText("Select an exercise");
        exerciseChoices.setPlaceholder(new Label("No exercises in the catalog"));
        exerciseChoices.setCellFactory(list -> exerciseCell());
        exerciseChoices.setButtonCell(exerciseCell());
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

        Label modalityLabel = new Label("Modality");
        modalityLabel.setLabelFor(modalityChoices);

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

        StackPane modalityDetails = new StackPane(createAdaptiveOptions(), createCircuitOptions());
        HBox modalityRow = new HBox(8, modalityLabel, modalityChoices, modalityDetails);
        modalityRow.setAlignment(Pos.CENTER_LEFT);
        modalityRow.setMinHeight(28);
        modalityRow.visibleProperty().bind(protocolMode.selectedProperty());

        start.getStyleClass().add("session-button");
        start.managedProperty().bind(start.visibleProperty());
        modeSelection.getChildren().setAll(singleRow, protocolRow, modalityRow);
        BorderPane modeContent = new BorderPane(modeSelection);
        modeContent.setRight(start);
        BorderPane.setAlignment(start, Pos.CENTER_RIGHT);
        BorderPane.setMargin(start, new Insets(0, 0, 0, 12));
        startError.setWrapText(true);
        startError.visibleProperty().bind(startError.textProperty().isNotEmpty());
        startError.managedProperty().bind(startError.visibleProperty());
        return new VBox(6, modeContent, startError);
    }

    private HBox createAdaptiveOptions() {
        threshold.setPrefWidth(NUMBER_FIELD_WIDTH);
        threshold.setPromptText("Threshold %");
        threshold.setAccessibleText(threshold.getPromptText());
        threshold.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches(PERCENT_INPUT) ? change : null));

        response.setPromptText("Select a response");
        response.setAccessibleText("Adaptive response");

        amount.setPrefWidth(NUMBER_FIELD_WIDTH);
        amount.setTextFormatter(new TextFormatter<>(change -> {
            String pattern = response.getValue() == AdaptiveResponse.REST_INTERVAL ? WHOLE_NUMBER_INPUT : PERCENT_INPUT;
            return change.getControlNewText().matches(pattern) ? change : null;
        }));
        amount.visibleProperty().bind(response.valueProperty().isNotNull());
        amount.managedProperty().bind(amount.visibleProperty());
        amount.accessibleTextProperty().bind(amount.promptTextProperty());
        response.valueProperty().addListener((observable, old, selected) -> {
            amount.clear();
            amount.setPromptText(selected == AdaptiveResponse.REST_INTERVAL ? "Seconds" : "Reduction %");
        });

        HBox options = new HBox(8, threshold, response, amount);
        options.setAlignment(Pos.CENTER_LEFT);
        options.visibleProperty().bind(protocolMode.selectedProperty()
                .and(modalityChoices.valueProperty().isEqualTo(ADAPTIVE)));
        return options;
    }

    private HBox createCircuitOptions() {
        cycles.setPrefWidth(NUMBER_FIELD_WIDTH);
        cycles.setPromptText("Number of cycles");
        cycles.setAccessibleText(cycles.getPromptText());
        cycles.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches(WHOLE_NUMBER_INPUT) ? change : null));

        HBox options = new HBox(8, cycles);
        options.setAlignment(Pos.CENTER_LEFT);
        options.visibleProperty().bind(protocolMode.selectedProperty()
                .and(modalityChoices.valueProperty().isEqualTo(CIRCUIT)));
        return options;
    }

    private BooleanBinding hasRequiredModalityInputs() {
        BooleanBinding adaptiveReady = response.valueProperty().isNotNull()
                .and(hasNumber(threshold)).and(hasNumber(amount));
        BooleanBinding circuitReady = cycles.textProperty().isNotEmpty();
        return protocolMode.selectedProperty().not().or(
                modalityChoices.valueProperty().isNotEqualTo(ADAPTIVE).or(adaptiveReady)
                        .and(modalityChoices.valueProperty().isNotEqualTo(CIRCUIT).or(circuitReady)));
    }

    private static BooleanBinding hasNumber(TextField field) {
        return Bindings.createBooleanBinding(
                () -> field.getText().chars().anyMatch(Character::isDigit), field.textProperty());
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

    private ListCell<RehabilitationExercise> exerciseCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(RehabilitationExercise exercise, boolean empty) {
                super.updateItem(exercise, empty);
                if (empty || exercise == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label name = new Label(exercise.name());
                    VBox details = new VBox(1, name, new ui.ClinicalTagsView(exercise));
                    setText(null);
                    setGraphic(details);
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

    // Replaces the options and preserves the previous selection if it is still available.
    private static <T> void refreshChoices(ComboBox<T> choices, List<T> options) {
        T selected = choices.getValue();
        choices.getItems().setAll(options);
        choices.setValue(selected != null && options.contains(selected) ? selected : null);
    }
}
