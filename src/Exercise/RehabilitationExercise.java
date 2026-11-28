package Exercise;

import java.util.Objects;

public class RehabilitationExercise {
    private final String name;
    private AnatomicalDistrict anatomicalDistrict;
    private final ExerciseGoal goal;

    public RehabilitationExercise(String name, AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be empty or blank");
        }
        this.name = name.strip();
        setAnatomicalDistrict(anatomicalDistrict);
        this.goal = Objects.requireNonNull(goal, "goal");
    }

    public String name() {
        return name;
    }

    public AnatomicalDistrict getAnatomicalDistrict() {
        return anatomicalDistrict;
    }

    public void setAnatomicalDistrict(AnatomicalDistrict anatomicalDistrict) {
        this.anatomicalDistrict = Objects.requireNonNull(
                anatomicalDistrict,
                "An anatomical district is required"
        );
    }

    public ExerciseGoal getGoal() {
        return goal;
    }

    @Override
    public String toString() {
        return name;
    }
}
