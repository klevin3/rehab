package ui.session;

import Session.AdaptiveStrategy;
import Session.CircuitStrategy;
import Session.ExecutionStrategy;
import Session.SequentialStrategy;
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
        ExecutionStrategy strategy = protocol == null ? new SequentialStrategy() : createProtocolStrategy();//for single mode receive Sequential
        return new RunningState(this, setup.selectedProfile(), protocol, setup.selectedExercisesProperty().get(),
                strategy);
    }


    //Creates a ProcolStrategy to pass to runningState
    private ExecutionStrategy createProtocolStrategy() {
        String modality = setup.modalityProperty().get();
        try {
            if ("Adaptive".equals(modality)) {
                return new AdaptiveStrategy(
                        parseDecimal(setup.adaptiveThresholdProperty().get()),
                        setup.adaptiveResponseProperty().get(),
                        parseDecimal(setup.adaptiveAmountProperty().get()));
            }
            if ("Circuit".equals(modality)) {
                return new CircuitStrategy(Integer.parseInt(setup.circuitCyclesProperty().get()));
            }
            return new SequentialStrategy();
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Enter valid numbers for the selected protocol modality.", exception);
        }
    }

    private static double parseDecimal(String value) {
        return Double.parseDouble(value.replace(',', '.'));
    }
}
