package Session;

import Exercise.RehabilitationExercise;
import java.util.Objects;

public class RunningState implements SessionState {
    private final RehabilitationExercise activeExercise;

    public RunningState(RehabilitationExercise activeExercise) {
        this.activeExercise = Objects.requireNonNull(activeExercise, "activeExercise");
    }

    public RehabilitationExercise getActiveExercise() {
        return activeExercise;
    }
}
