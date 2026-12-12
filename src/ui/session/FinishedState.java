package ui.session;

import java.util.Set;
import java.util.Optional;
import java.util.function.Consumer;
import Organization.TherapyProtocol;

final class FinishedState extends SessionState {
    enum Outcome {
        COMPLETED("Completed"),
        ENDED("Ended");

        private final String label;

        // Stores the status label for this outcome.
        Outcome(String label) {
            this.label = label;
        }
    }

    private final RunningState run;
    private final Outcome outcome;

    // Keeps the run and its outcome available for the session summary.
    FinishedState(RunningState run, Outcome outcome) {
        this.run = run;
        this.outcome = outcome;
    }

    // Labels the session according to how it finished.
    @Override
    String statusText() {
        return outcome.label;
    }

    // Shows New Session after either outcome.
    @Override
    Set<Action> visibleActions() {
        return Set.of(Action.NEW_SESSION);
    }

    // Returns the finished run for the summary.
    @Override
    RunningState run() {
        return run;
    }

    // Returns a protocol only when the run completed naturally; ended and single-exercise runs are ignored.
    Optional<TherapyProtocol> completedProtocol() {
        return outcome == Outcome.COMPLETED ? Optional.ofNullable(run.protocol()) : Optional.empty();
    }

    // Stops the timer as soon as the run finishes.
    @Override
    void enter(Consumer<SessionState> transition) {
        run.stopTimer();
    }

    // Handles New Session by restoring the setup used to start the run.
    @Override
    IdleState handleAction(Action action) {
        return run.idleState();
    }
}
