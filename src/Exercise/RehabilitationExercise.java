package Exercise;

import java.util.Objects;
import java.util.List;
import Protocol.ProtocolComponent;

public class RehabilitationExercise implements ProtocolComponent {
    public static final int MIN_TARGET_INTENSITY = ExerciseIntensityLimits.MIN_INTENSITY;
    public static final int MAX_TARGET_INTENSITY = ExerciseIntensityLimits.MAX_INTENSITY;

    private String name;
    private AnatomicalDistrict anatomicalDistrict;
    private ExerciseGoal goal;
    private int targetIntensity;
    private int maxSafeHeartRateBpm;
    private int prescriptionCount;

    public RehabilitationExercise(String name, AnatomicalDistrict anatomicalDistrict, ExerciseGoal goal) {
        setName(name);
        setAnatomicalDistrict(anatomicalDistrict);
        setGoal(goal);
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

    public RehabilitationExercise(
            String name,
            AnatomicalDistrict anatomicalDistrict,
            ExerciseGoal goal,
            int targetIntensity,
            int maxSafeHeartRateBpm
    ) {
        this(name, anatomicalDistrict, goal);
        setTargetIntensity(targetIntensity);
        setMaxSafeHeartRateBpm(maxSafeHeartRateBpm);
    }

    public String name() {
        return name;
    }

    /** The exercise is a leaf: its component name is its configured exercise name. */
    @Override
    public String getName() {
        return name;
    }

    /** A leaf represents only itself in the flattened protocol execution sequence. */
    @Override
    public List<RehabilitationExercise> getExercises() {
        return List.of(this);
    }

    // E1-09: the name can be edited, with the same rules as at creation
    public void setName(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be empty or blank");
        }
        String normalizedName = name.strip();
        if (normalizedName.codePoints().noneMatch(Character::isLetterOrDigit)) {
            throw new IllegalArgumentException("Exercise name must contain at least one letter or number");
        }
        this.name = normalizedName;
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

    // E1-09: the goal can be edited, with the same rules as at creation
    public void setGoal(ExerciseGoal goal) {
        this.goal = Objects.requireNonNull(goal, "goal");
    }

    public int getTargetIntensity() {
        return targetIntensity;
    }

    public void setTargetIntensity(int targetIntensity) {
        ExerciseIntensityLimits.validate(targetIntensity);
        this.targetIntensity = targetIntensity;
    }

    public int getMaxSafeHeartRateBpm() {
        return maxSafeHeartRateBpm;
    }

    /** Number of times this exercise currently appears in saved therapy protocols. */
    public int getPrescriptionCount() {
        return prescriptionCount;
    }

    /** Records one protocol occurrence; called by {@link Organization.TherapyProtocol}. */
    public void recordPrescription() {
        prescriptionCount++;
    }

    /** Removes one recorded protocol occurrence. */
    public void removePrescriptionRecord() {
        if (prescriptionCount == 0) {
            throw new IllegalStateException("No prescription occurrence is recorded");
        }
        prescriptionCount--;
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
}
