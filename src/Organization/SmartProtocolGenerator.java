package Organization;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseIntensityLimits;
import Exercise.ClinicalTag;
import Exercise.RehabilitationExercise;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import medsim.ClinicalProfileType;

/** Supplies catalog exercises as the candidate pool for smart-protocol generation. */
public class SmartProtocolGenerator {
    /** Uses up to the requested number of eligible exercises in catalog order. */
    public TherapyProtocol generateProtocol(
            Protocols protocols,
            String name,
            ClinicalProfileType targetProfile,
            List<RehabilitationExercise> filteredExercises,
            int requestedCount
    ) {
        Objects.requireNonNull(protocols, "Protocols collection is required");
        Objects.requireNonNull(targetProfile, "A target patient profile is required");
        Objects.requireNonNull(filteredExercises, "Filtered exercises are required");
        if (requestedCount < 1) {
            throw new IllegalArgumentException("Enter at least 1 exercise.");
        }
        if (filteredExercises.isEmpty()) {
            throw new IllegalArgumentException("No eligible exercises are available for protocol generation");
        }
        List<RehabilitationExercise> exercises = List.copyOf(filteredExercises);
        int exerciseCount = Math.min(requestedCount, exercises.size());

        TherapyProtocol protocol = protocols.createProtocol(name, targetProfile);
        exercises.subList(0, exerciseCount).forEach(protocol::addExercise);
        return protocol;
    }

    /**
     * Retrieves the exercises currently available in the catalog.
     *
     * <p>At this stage, eligibility means that an exercise is present in the catalog.
     * Patient-specific district, clinical tag, and difficulty filters are applied by
     * the subsequent generation steps.</p>
     *
     * @param catalog source of available exercises
     * @return an immutable snapshot in catalog order; empty when the catalog has no exercises
     * @throws NullPointerException if {@code catalog} is null
     */
    public List<RehabilitationExercise> getEligibleExercises(ExerciseCatalog catalog) {
        Objects.requireNonNull(catalog, "Exercise catalog is required");
        return List.copyOf(catalog.getExercises());
    }

    /**
     * Keeps only candidate exercises assigned to the selected anatomical district.
     * The relative catalog order is preserved and the returned list cannot be modified.
     *
     * @param candidates candidate exercises retrieved from the catalog
     * @param district selected anatomical district
     * @return matching candidates, or an empty list when none match
     * @throws NullPointerException if candidates or district is null
     */
    public List<RehabilitationExercise> filterByAnatomicalDistrict(
            List<RehabilitationExercise> candidates,
            AnatomicalDistrict district
    ) {
        Objects.requireNonNull(candidates, "Candidate exercises are required");
        Objects.requireNonNull(district, "An anatomical district is required");
        return candidates.stream()
                .filter(exercise -> exercise.getAnatomicalDistrict() == district)
                .toList();
    }

    /** Preserves catalog order while matching every required tag and no excluded tags. */
    public List<RehabilitationExercise> filterByClinicalTags(
            List<RehabilitationExercise> candidates,
            Set<ClinicalTag> requiredTags,
            Set<ClinicalTag> excludedTags
    ) {
        if (!java.util.Collections.disjoint(requiredTags, excludedTags)) {
            throw new IllegalArgumentException("A clinical tag cannot be both required and excluded.");
        }
        return candidates.stream()
                .filter(exercise -> exercise.getClinicalTags().containsAll(requiredTags))
                .filter(exercise -> java.util.Collections.disjoint(exercise.getClinicalTags(), excludedTags))
                .toList();
    }

    /** Keeps exercises whose existing target intensity is at or below the selected maximum. */
    public List<RehabilitationExercise> filterByMaximumDifficulty(
            List<RehabilitationExercise> candidates,
            int maximumDifficulty
    ) {
        Objects.requireNonNull(candidates, "Candidate exercises are required");
        ExerciseIntensityLimits.validate(maximumDifficulty);

        return candidates.stream()
                .filter(exercise -> exercise.getTargetIntensity() <= maximumDifficulty)
                .toList();
    }
}
