package Exercise;

import java.util.Objects;

public class RehabilitationExercise {
    private final ExerciseGoal goal;

    public RehabilitationExercise(ExerciseGoal goal) {
        this.goal = Objects.requireNonNull(goal, "goal");
    }

    public ExerciseGoal getGoal() {
        return goal;
    }
}
