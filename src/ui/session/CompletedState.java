package ui.session;

import java.util.Set;
import java.util.function.Consumer;

final class CompletedState extends SessionState {
    private final RunningState run;

    CompletedState(RunningState run) {
        this.run = run;
    }

    @Override
    String statusText() {
        return "Completed";
    }

    @Override
    Set<Action> visibleActions() {
        return Set.of(Action.NEW_SESSION);
    }

    @Override
    RunningState run() {
        return run;
    }

    @Override
    void enter(Consumer<SessionState> transition) {
        run.stopTimer();
    }

    @Override
    boolean perform(Action action, Consumer<SessionState> transition) {
        if (action != Action.NEW_SESSION) {
            return false;
        }
        transition.accept(new IdleState());
        return true;
    }
}
