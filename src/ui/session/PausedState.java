package ui.session;

import java.util.Set;
import java.util.function.Consumer;

final class PausedState extends SessionState {
    private final RunningState run;

    PausedState(RunningState run) {
        this.run = run;
    }

    @Override
    String statusText() {
        return "Paused";
    }

    @Override
    String telemetryStatusText() {
        return "Paused";
    }

    @Override
    Set<Action> visibleActions() {
        return run.hasRepetitionGoal() ? Set.of(Action.RESUME, Action.END, Action.DONE)
                : Set.of(Action.RESUME, Action.END);
    }

    @Override
    boolean isActionEnabled(Action action) {
        return action == Action.RESUME || action == Action.END;
    }

    @Override
    boolean isActive() {
        return true;
    }

    @Override
    RunningState run() {
        return run;
    }

    @Override
    void enter(Consumer<SessionState> transition) {
        run.pauseTimer();
    }

    @Override
    boolean perform(Action action, Consumer<SessionState> transition) {
        switch (action) {
            case RESUME -> transition.accept(run);
            case END -> transition.accept(new EndedState(run));
            default -> {
                return false;
            }
        }
        return true;
    }
}
