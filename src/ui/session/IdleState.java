package ui.session;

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
        return new RunningState(this, setup.selectedProfile(), protocol, setup.selectedExercisesProperty().get());
    }
}
