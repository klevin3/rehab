package Organization;

import Exercise.AnatomicalDistrict;
import Exercise.RehabilitationExercise;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import medsim.ClinicalProfileType;
import java.util.random.RandomGenerator;

/** Supplies catalog exercises as the candidate pool for smart-protocol generation. */
public class SmartProtocolGenerator {
    private final RandomGenerator random;

    public SmartProtocolGenerator() {
        this(RandomGenerator.getDefault());
    }

    SmartProtocolGenerator(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "Random generator is required");
    }

    /**
     * Creates and registers a protocol with a random number of eligible exercises.
     * The count is chosen inclusively from one through the candidate count, and selected
     * exercises retain candidate order. The returned protocol is ready to display/edit.
     */
    public TherapyProtocol generateProtocol(
            Protocols protocols,
            String name,
            ClinicalProfileType targetProfile,
            List<RehabilitationExercise> filteredExercises
    ) {
        Objects.requireNonNull(protocols, "Protocols collection is required");
        Objects.requireNonNull(targetProfile, "A target patient profile is required");
        Objects.requireNonNull(filteredExercises, "Filtered exercises are required");
        if (filteredExercises.isEmpty()) {
            throw new IllegalArgumentException("No eligible exercises are available for protocol generation");
        }
        List<RehabilitationExercise> exercises = List.copyOf(filteredExercises);
        int exerciseCount = random.nextInt(1, exercises.size() + 1);

        TherapyProtocol protocol = protocols.createProtocol(name, targetProfile);
        exercises.subList(0, exerciseCount).forEach(protocol::addExercise);
        return protocol;
    }

    /**
     * Retrieves the exercises currently available in the catalog.
     *
     * <p>At this stage, eligibility means that an exercise is present in the catalog.
     * Patient-specific district, contraindication, and difficulty filters are applied by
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

    /**
     * Excludes candidate exercises whose contraindication labels intersect the patient's
     * selected contraindications. An empty set for an exercise means that no contraindications
     * are recorded for it. Candidate order is preserved.
     *
     * @param candidates candidate exercises retrieved from the catalog
     * @param contraindicationsByExercise contraindication labels recorded for each candidate
     * @param selectedContraindications contraindications selected for the patient
     * @return candidates with no matching contraindication, in their original order
     * @throws NullPointerException if an input is null or a candidate has no map entry
     */
    public List<RehabilitationExercise> excludeContraindicatedExercises(
            List<RehabilitationExercise> candidates,
            Map<RehabilitationExercise, Set<String>> contraindicationsByExercise,
            Set<String> selectedContraindications
    ) {
        Objects.requireNonNull(candidates, "Candidate exercises are required");
        Objects.requireNonNull(contraindicationsByExercise, "Exercise contraindications are required");
        Objects.requireNonNull(selectedContraindications, "Selected contraindications are required");

        return candidates.stream()
                .filter(exercise -> {
                    Set<String> exerciseContraindications = Objects.requireNonNull(
                            contraindicationsByExercise.get(exercise),
                            "Contraindication data is missing for exercise " + exercise.name());
                    return exerciseContraindications.stream()
                            .noneMatch(selectedContraindications::contains);
                })
                .toList();
    }

    /**
     * Keeps only candidates whose difficulty is at or below the selected maximum.
     * Difficulty values are supplied separately until the exercise model's difficulty scale
     * is defined; target intensity is intentionally not used as a substitute.
     * Candidate order is preserved.
     *
     * @param candidates candidate exercises retrieved from the catalog
     * @param difficultyByExercise difficulty level assigned to each candidate
     * @param maximumDifficulty highest allowed difficulty level, inclusive
     * @return candidates within the selected difficulty cap
     * @throws NullPointerException if an input is null or a candidate has no difficulty value
     */
    public List<RehabilitationExercise> filterByMaximumDifficulty(
            List<RehabilitationExercise> candidates,
            Map<RehabilitationExercise, Integer> difficultyByExercise,
            int maximumDifficulty
    ) {
        Objects.requireNonNull(candidates, "Candidate exercises are required");
        Objects.requireNonNull(difficultyByExercise, "Exercise difficulty levels are required");

        return candidates.stream()
                .filter(exercise -> Objects.requireNonNull(
                        difficultyByExercise.get(exercise),
                        "Difficulty level is missing for exercise " + exercise.name()) <= maximumDifficulty)
                .toList();
    }
}
