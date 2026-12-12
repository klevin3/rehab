package Exercise;

import java.util.Collections;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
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
    private Set<ClinicalTag> clinicalTags = Set.of();
    private Set<ExerciseContraindication> contraindications = Set.of();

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

    /** Returns the immutable set of clinical tags assigned to this exercise. */
    public Set<ClinicalTag> getClinicalTags() {
        return clinicalTags;
    }

    /** A readable label for the clinical tags assigned to this exercise. */
    public String getClinicalTagsDisplayText() {
        return String.join(", ", clinicalTags.stream().map(ClinicalTag::displayName).toList());
    }

    /** A shared, explicit label used wherever clinical tags are displayed. */
    public String getClinicalTagsDescription() {
        String tags = getClinicalTagsDisplayText();
        return tags.isEmpty()
                ? "Clinical tags / contraindications: None"
                : "Clinical tags / contraindications: " + tags;
    }

    /** Exercise name with its clinical tags, suitable for exercise lists and selectors. */
    public String getNameWithClinicalTags() {
        String description = getClinicalTagsDescription();
        return name + " · " + description;
    }

    /** Replaces the assigned tags with a defensive immutable copy. */
    public void setClinicalTags(Collection<ClinicalTag> clinicalTags) {
        Objects.requireNonNull(clinicalTags, "Clinical tags are required");
        EnumSet<ClinicalTag> copy = EnumSet.noneOf(ClinicalTag.class);
        for (ClinicalTag tag : clinicalTags) {
            ClinicalTag validTag = Objects.requireNonNull(tag, "Clinical tag is required");
            if (!copy.add(validTag)) {
                throw new IllegalArgumentException("Clinical tag selected more than once: " + validTag);
            }
        }
        this.clinicalTags = Collections.unmodifiableSet(copy);
    }

    /** Returns the immutable set of patient conditions this exercise is incompatible with. */
    public Set<ExerciseContraindication> getContraindications() {
        return contraindications;
    }

    /** Replaces contraindication data with a validated, immutable copy. */
    public void setContraindications(Collection<ExerciseContraindication> contraindications) {
        Objects.requireNonNull(contraindications, "Exercise contraindications are required");
        EnumSet<ExerciseContraindication> copy = EnumSet.noneOf(ExerciseContraindication.class);
        for (ExerciseContraindication contraindication : contraindications) {
            ExerciseContraindication validContraindication = Objects.requireNonNull(
                    contraindication, "Exercise contraindication is required");
            if (!copy.add(validContraindication)) {
                throw new IllegalArgumentException(
                        "Exercise contraindication selected more than once: " + validContraindication);
            }
        }
        this.contraindications = Collections.unmodifiableSet(copy);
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
        String text = maxSafeHeartRateBpm == 0
                ? name + " — maximum safe heart rate not set"
                : name + " — maximum safe heart rate: " + maxSafeHeartRateBpm + " BPM";
        String description = getClinicalTagsDescription();
        return text + " · " + description;
    }

    @Override
    public String toString() {
        return getNameWithClinicalTags();
    }
}
