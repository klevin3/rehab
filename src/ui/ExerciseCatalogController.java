package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;

public class ExerciseCatalogController {

    private final ExerciseCatalog catalog;

    public ExerciseCatalogController(ExerciseCatalog catalog) {
        this.catalog = catalog;
    }

    // Task 7: outcome of a creation request, with a message for the user when it fails
    public record CreationResult(RehabilitationExercise exercise, String errorMessage) {
        public boolean isSuccess() {
            return exercise != null;
        }
    }

    // Task 7: read the form values, create the exercise and report errors instead of throwing
    public CreationResult createExercise(String name, AnatomicalDistrict district,
                                         ExerciseGoal.Type goalType, String targetText) {
        if (district == null) {
            return failure("Select an anatomical district");
        }
        if (goalType == null) {
            return failure("Select a goal type (duration or repetitions)");
        }

        int target;
        try {
            target = Integer.parseInt(targetText == null ? "" : targetText.strip());
        } catch (NumberFormatException e) {
            return failure("The goal target must be a whole number");
        }

        try {
            ExerciseGoal goal = new ExerciseGoal(goalType, target);
            // Name, goal and duplicates are validated by the model and the catalog
            return new CreationResult(catalog.createExercise(name, district, goal), null);
        } catch (IllegalArgumentException | NullPointerException e) {
            return failure(e.getMessage());
        }
    }

    private CreationResult failure(String message) {
        return new CreationResult(null, message);
    }
}
