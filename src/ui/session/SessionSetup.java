package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyListProperty;
import javafx.beans.property.ReadOnlyListWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import medsim.ClinicalProfileType;

final class SessionSetup {
    enum Mode { SINGLE, PROTOCOL }

    enum AdaptiveResponse {
        REST_INTERVAL("Rest interval"),
        REDUCE_DURATION("Reduce duration"),
        REDUCE_INTENSITY("Reduce intensity");

        private final String label;

        AdaptiveResponse(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final ObjectProperty<Mode> mode = new SimpleObjectProperty<>();
    private final ObjectProperty<RehabilitationExercise> exercise = new SimpleObjectProperty<>();
    private final ObjectProperty<ClinicalProfileType> profile = new SimpleObjectProperty<>();
    private final ObjectProperty<TherapyProtocol> protocol = new SimpleObjectProperty<>();
    private final StringProperty modality = new SimpleStringProperty("Sequential");
    private final StringProperty adaptiveThreshold = new SimpleStringProperty("");
    private final ObjectProperty<AdaptiveResponse> adaptiveResponse = new SimpleObjectProperty<>();
    private final StringProperty adaptiveAmount = new SimpleStringProperty("");
    private final StringProperty circuitCycles = new SimpleStringProperty("");
    private final ObjectProperty<ClinicalProfileType> protocolProfile = new SimpleObjectProperty<>();
    private final ReadOnlyListWrapper<RehabilitationExercise> selectedExercises = new ReadOnlyListWrapper<>();
    private final BooleanBinding canStart = Bindings.createBooleanBinding(
            () -> !selectedExercises.isEmpty() && selectedProfile() != null,
            selectedExercises.emptyProperty(), mode, profile, protocolProfile
    );

    // Tracks the selected exercise list and the target profile of the selected protocol.
    SessionSetup() {
        selectedExercises.bind(Bindings.createObjectBinding(
                () -> exercisesForMode(), mode, exercise, protocol
        ));
        protocol.addListener((observable, old, selected) -> {
            protocolProfile.unbind();
            if (selected == null) {
                protocolProfile.set(null);
            } else {
                protocolProfile.bind(selected.targetProfileProperty());
            }
        });
    }

    // Holds the mode selected by the radio buttons.
    ObjectProperty<Mode> modeProperty() {
        return mode;
    }

    // Holds the exercise selected in Single mode.
    ObjectProperty<RehabilitationExercise> exerciseProperty() {
        return exercise;
    }

    // Holds the patient profile selected in Single mode.
    ObjectProperty<ClinicalProfileType> profileProperty() {
        return profile;
    }

    // Holds the therapy protocol selected in Protocol mode.
    ObjectProperty<TherapyProtocol> protocolProperty() {
        return protocol;
    }

    StringProperty modalityProperty() {
        return modality;
    }

    StringProperty adaptiveThresholdProperty() {
        return adaptiveThreshold;
    }

    ObjectProperty<AdaptiveResponse> adaptiveResponseProperty() {
        return adaptiveResponse;
    }

    StringProperty adaptiveAmountProperty() {
        return adaptiveAmount;
    }

    StringProperty circuitCyclesProperty() {
        return circuitCycles;
    }

    // Supplies the list for preview and the run, or null until an exercise or protocol is selected.
    ReadOnlyListProperty<RehabilitationExercise> selectedExercisesProperty() {
        return selectedExercises.getReadOnlyProperty();
    }

    // Reports whether the selected mode has exercises and a patient profile.
    BooleanBinding canStart() {
        return canStart;
    }

    // Returns the profile used for the selected mode.
    ClinicalProfileType selectedProfile() {
        return mode.get() == Mode.PROTOCOL ? protocolProfile.get() : profile.get();
    }

    // Supplies a one-item list for Single mode or the protocol's existing exercise list.
    private ObservableList<RehabilitationExercise> exercisesForMode() {
        if (mode.get() == Mode.SINGLE && exercise.get() != null) {
            return FXCollections.singletonObservableList(exercise.get());
        }
        if (mode.get() == Mode.PROTOCOL && protocol.get() != null) {
            return protocol.get().getExercises();
        }
        return null;
    }
}
