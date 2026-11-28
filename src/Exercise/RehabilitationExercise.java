package Exercise;

import java.util.Objects;

public class RehabilitationExercise {
    public static final int MIN_TARGET_INTENSITY = 0;
    public static final int MAX_TARGET_INTENSITY = 10;

    /** Target intensity, expressed as an integer on the 0..10 scale. */
    private int targetIntensity;
    private final String name;
    private AnatomicalDistrict anatomicalDistrict;
    private final ExerciseGoal goal;
    private int maxSafeHeartRateBpm;

    public RehabilitationExercise(String name, AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be empty or blank");
        }
        this.name = name.strip();
        setAnatomicalDistrict(anatomicalDistrict);
        this.goal = Objects.requireNonNull(goal, "goal");
    }

    public RehabilitationExercise(
            String name,
            AnatomicalDistrict anatomicalDistrict,
            ExerciseGoal goal,
            int maxSafeHeartRateBpm
    ) {
        this(name, anatomicalDistrict, goal);
        setMaxSafeHeartRateBpm(maxSafeHeartRateBpm);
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

    public int getMaxSafeHeartRateBpm() {
        return maxSafeHeartRateBpm;
    }

    public void setMaxSafeHeartRateBpm(int maxSafeHeartRateBpm) {
        ExerciseSafetyLimits.validateMaxSafeHeartRateBpm(maxSafeHeartRateBpm);
        this.maxSafeHeartRateBpm = maxSafeHeartRateBpm;
    }

    public String getDisplayText() {
        if (maxSafeHeartRateBpm == 0) {
            return name + " — maximum safe heart rate not set";
        }
        return name + " — maximum safe heart rate: " + maxSafeHeartRateBpm + " BPM";
    }

    @Override
    public String toString() {
        return name;
    }

    public int getTargetIntensity() {
        return targetIntensity;
    }

    public void setTargetIntensity(int targetIntensity) {
        this.targetIntensity = targetIntensity;
    }
}






