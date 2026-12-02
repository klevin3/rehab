package ui.session;

import java.util.Set;
import java.util.function.Consumer;

final class PausedState extends SessionState {
    private final RunningState run;

    // Retains the same run so Resume can continue the current exercise.
    PausedState(RunningState run) {
        this.run = run;
    }

    // Labels the session as paused.
    @Override
    String statusText() {
        return "Paused";
    }

    // Shows that telemetry updates are paused.
    @Override
    String telemetryStatusText() {
        return "Paused";
    }

    // Shows Resume and End, and keeps Done visible for repetition exercises.
    @Override
    Set<Action> visibleActions() {
        return run.hasRepetitionGoal() ? Set.of(Action.RESUME, Action.END, Action.DONE)
                : Set.of(Action.RESUME, Action.END);
    }

    // While paused, enables Resume and End.
    @Override
    boolean isActionEnabled(Action action) {
        return action == Action.RESUME || action == Action.END;
    }

    // Keeps the exercise preview and current exercise visible while paused.
    @Override
    boolean isActive() {
        return true;
    }

    // Returns the run that can be resumed.
    @Override
    RunningState run() {
        return run;
    }

    // Pauses the timer so the run keeps its current progress.
    @Override
    void enter(Consumer<SessionState> transition) {
        run.pauseTimer();
    }

    // Resumes the same run or transitions to Ended.
    @Override
    boolean perform(Action action, Consumer<SessionState> transition) {
        switch (action) {
            case RESUME -> transition.accept(run);
            case END -> transition.accept(new FinishedState(run, FinishedState.Outcome.ENDED));
            default -> {
                return false;
            }
        }
        return true;
    }
}
