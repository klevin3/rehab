package ui.session;

import Exercise.RehabilitationExercise;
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

    // Shows Resume and End, and keeps Done visible for repetition exercises outside recovery.
    @Override
    Set<Action> visibleActions() {
        return run.hasRepetitionGoal() && !run.isResting() ? Set.of(Action.RESUME, Action.END, Action.DONE)
                : Set.of(Action.RESUME, Action.END);
    }

    // Keeps Done disabled even when it is visible for a repetition exercise.
    @Override
    boolean isActionEnabled(Action action) {
        return action != Action.DONE && super.isActionEnabled(action);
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

    // A normal pause keeps the run editable without changing its progress.
    @Override
    boolean canAddUpcomingExercise() {
        return run.canAddUpcomingExercise();
    }

    @Override
    boolean addUpcomingExercise(RehabilitationExercise exercise) {
        return run.addUpcomingExercise(exercise);
    }

    @Override
    boolean canRemoveUpcomingExercise(int index, RehabilitationExercise exercise) {
        return run.canRemoveUpcomingExercise(index, exercise);
    }

    @Override
    boolean removeUpcomingExercise(int index, RehabilitationExercise exercise) {
        return run.removeUpcomingExercise(index, exercise);
    }

    // Pauses the timer so the run keeps its current progress.
    @Override
    void enter(Consumer<SessionState> transition) {
        run.pauseTimer();
    }

    // Resumes the same run or transitions to Ended.
    @Override
    SessionState handleAction(Action action) {
        return switch (action) {
            case RESUME -> run;
            case END -> new FinishedState(run, FinishedState.Outcome.ENDED);
            default -> throw new IllegalStateException("Unexpected paused action: " + action);
        };
    }
}
