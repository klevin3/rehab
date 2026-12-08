package ui.session;

import Session.strategy.circuitStrategy;
import Session.strategy.durationStrategy;
import Session.strategy.interfaceStrategy;
import Session.strategy.intensityStrategy;
import Session.strategy.restStrategy;
import Session.strategy.sequentialStrategy;
import java.util.Set;
import ui.session.SessionSetup.Mode;

final class IdleState extends SessionState {
    private final SessionSetup setup = new SessionSetup();

    // Exposes the setup that will be used to create the next run.
    SessionSetup setup() {
        return setup;
    }

    // Labels the monitor before a session starts.
    @Override
    String statusText() {
        return "Idle";
    }

    // Allows exercise, profile, and protocol selection while idle.
    @Override
    boolean allowsSetup() {
        return true;
    }

    // Offers Start as soon as the selected mode has everything it needs.
    @Override
    Set<Action> visibleActions() {
        return setup.canStart().get() ? Set.of(Action.START) : Set.of();
    }

    // Reports which setup requirements are missing when Start is requested.
    @Override
    void rejectUnavailableAction(Action action) {
        if (action != Action.START) {
            return;
        }
        Mode mode = setup.modeProperty().get();
        if (mode == Mode.PROTOCOL) {
            throw new IllegalStateException("Select a protocol with a patient profile and at least one exercise.");
        }
        if (mode == Mode.SINGLE) {
            throw new IllegalStateException("Select an exercise and patient profile to start.");
        }
        throw new IllegalStateException("Choose Single or Protocol to start.");
    }

    // Creates the running state for a ready setup when Start is handled.
    @Override
    RunningState handleAction(Action action) {
        var protocol = setup.modeProperty().get() == Mode.PROTOCOL ? setup.protocolProperty().get() : null;
        interfaceStrategy strategy = protocol == null ? new sequentialStrategy() : createProtocolStrategy();//for single mode receive Sequential
        return new RunningState(this, setup.selectedProfile(), protocol, setup.selectedExercisesProperty().get(),
                strategy);
    }


    //Creates a ProcolStrategy to pass to runningState
    private interfaceStrategy createProtocolStrategy() {
        String modality = setup.modalityProperty().get();
        try {
            if ("Adaptive".equals(modality)) {
                var response = setup.adaptiveResponseProperty().get();
                if (response == null) {
                    throw new IllegalStateException("Select an Adaptive response.");
                }
                double threshold = parseDecimal(setup.adaptiveThresholdProperty().get());
                double amount = parseDecimal(setup.adaptiveAmountProperty().get());
                return switch (response) {
                    case REST_INTERVAL -> new restStrategy(threshold, (int) amount, true, true);
                    case REDUCE_DURATION -> new durationStrategy(threshold, amount, true, true);
                    case REDUCE_INTENSITY -> new intensityStrategy(threshold, amount, true, true);
                };
            }
            if ("Circuit".equals(modality)) {
                return new circuitStrategy(Integer.parseInt(setup.circuitCyclesProperty().get()));
            }
            return new sequentialStrategy();
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Enter valid numbers for the selected protocol modality.", exception);
        }
    }

    private static double parseDecimal(String value) {
        return Double.parseDouble(value.replace(',', '.'));
    }
}
