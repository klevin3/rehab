package ui;

import static Exercise.AnatomicalDistrict.*;
import static Exercise.ClinicalTag.*;
import static Exercise.ExerciseGoal.Type.*;

import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import java.util.Set;
import medsim.ClinicalProfileType;

/** Illustrative simulator data for --demo only. */
final class DemoData {
    private DemoData() {}

    static void populate(ExerciseCatalog catalog, Protocols protocols) {
        var group = protocols.createProtocol("Group Demo", ClinicalProfileType.ATHLETIC);
        // Keep each pair adjacent and ungrouped for the live grouping demonstration.
        group.addExercise(catalog.createExercise("Shoulder Rolls", UPPER_LIMB, new ExerciseGoal(REPETITIONS, 10),
                1, 150, Set.of(LOW_IMPACT)));
        group.addExercise(catalog.createExercise("Seated Arm Raises", UPPER_LIMB, new ExerciseGoal(REPETITIONS, 8),
                2, 150, Set.of(SEATED_ONLY, LOW_IMPACT)));
        group.addExercise(catalog.createExercise("Seated March", LOWER_LIMB, new ExerciseGoal(REPETITIONS, 10),
                2, 150, Set.of(SEATED_ONLY, LOW_IMPACT)));
        group.addExercise(catalog.createExercise("Sit-to-Stand", LOWER_LIMB, new ExerciseGoal(REPETITIONS, 8),
                4, 150, Set.of(LOW_IMPACT)));
        group.addExercise(catalog.createExercise("Seated Trunk Rotation", CORE, new ExerciseGoal(REPETITIONS, 10),
                3, 150, Set.of(SEATED_ONLY)));
        group.addExercise(catalog.createExercise("Seated Abdominal Hold", CORE, new ExerciseGoal(DURATION, 15),
                2, 150, Set.of(SEATED_ONLY, LOW_IMPACT)));

        // Additional catalog options for smart protocol generation.
        catalog.createExercise("Seated Heel Raises", LOWER_LIMB, new ExerciseGoal(REPETITIONS, 12),
                1, 150, Set.of(SEATED_ONLY, LOW_IMPACT));
        catalog.createExercise("Ankle Pumps", LOWER_LIMB, new ExerciseGoal(REPETITIONS, 10),
                1, 150, Set.of(POST_OP, LOW_IMPACT));
        catalog.createExercise("Standing Balance", LOWER_LIMB, new ExerciseGoal(DURATION, 20),
                4, 150, Set.of(HIGH_FALL_RISK));
        catalog.createExercise("Step-Ups", LOWER_LIMB, new ExerciseGoal(REPETITIONS, 10),
                6, 150, Set.of(HIGH_FALL_RISK));
        catalog.createExercise("Single-Leg Squat", LOWER_LIMB, new ExerciseGoal(REPETITIONS, 6),
                8, 150, Set.of(HIGH_FALL_RISK));
        catalog.createExercise("Seated Wrist Circles", UPPER_LIMB, new ExerciseGoal(REPETITIONS, 12),
                1, 150, Set.of(SEATED_ONLY, LOW_IMPACT));
        catalog.createExercise("Wall Push-Ups", UPPER_LIMB, new ExerciseGoal(REPETITIONS, 10),
                5, 150, Set.of(LOW_IMPACT));
        catalog.createExercise("Resistance Band Rows", UPPER_LIMB, new ExerciseGoal(REPETITIONS, 12),
                6, 150, Set.of(LOW_IMPACT));
        catalog.createExercise("Pelvic Tilts", CORE, new ExerciseGoal(REPETITIONS, 10),
                2, 150, Set.of(LOW_IMPACT));
        catalog.createExercise("Forearm Plank", CORE, new ExerciseGoal(DURATION, 20),
                7, 150, Set.of(LOW_IMPACT));
        catalog.createExercise("Seated Cardio March", CARDIO, new ExerciseGoal(DURATION, 30),
                2, 150, Set.of(SEATED_ONLY, CARDIO_SAFE));
        catalog.createExercise("Stationary Cycling", CARDIO, new ExerciseGoal(DURATION, 45),
                4, 150, Set.of(SEATED_ONLY, LOW_IMPACT));
        catalog.createExercise("Brisk Walking", CARDIO, new ExerciseGoal(DURATION, 40),
                5, 150, Set.of(LOW_IMPACT));
        catalog.createExercise("High Knees", CARDIO, new ExerciseGoal(DURATION, 20),
                9, 150, Set.of(HIGH_FALL_RISK));
    }
}
