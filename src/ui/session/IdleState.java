package ui.session;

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

    // Validates the selected mode and creates a run from its profile and exercises.
    @Override
    RunningState start() {
        Mode mode = setup.modeProperty().get();
        if (!setup.canStart().get()) {
            if (mode == Mode.PROTOCOL) {
                throw new IllegalStateException("Select a protocol with a patient profile and at least one exercise.");
            }
            if (mode == Mode.SINGLE) {
                throw new IllegalStateException("Select an exercise and patient profile to start.");
            }
            throw new IllegalStateException("Choose Single or Protocol to start.");
        }
        var protocol = mode == Mode.PROTOCOL ? setup.protocolProperty().get() : null;
        return new RunningState(this, setup.selectedProfile(), protocol, setup.selectedExercisesProperty().get());
    }
}
