package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;
import javafx.beans.InvalidationListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * E1-08 - Display catalog exercises: table model.
 */
class ExerciseCatalogTableModelTest {

    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    private ExerciseCatalog catalog;
    private ExerciseCatalogTableModel model;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
        model = new ExerciseCatalogTableModel(catalog, new ExerciseCatalogController(catalog));
    }

    @Test
    void hasFiveColumnsInDisplayOrder() {
        assertEquals(5, model.getColumnCount());
        assertEquals("Name", model.getColumnName(0));
        assertEquals("District", model.getColumnName(1));
        assertEquals("Goal", model.getColumnName(2));
        assertEquals("Intensity", model.getColumnName(3));
        assertEquals("Max heart rate", model.getColumnName(4));
    }

    @Test
    void emptyCatalogHasNoRows() {
        assertEquals(0, model.getRowCount());
    }

    @Test
    void hasOneRowPerExerciseInInsertionOrder() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 130);
        catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL, 120);

        assertEquals(2, model.getRowCount());
        assertEquals("Squat · Clinical tags / contraindications: None", model.getValueAt(0, 0));
        assertEquals("Plank · Clinical tags / contraindications: None", model.getValueAt(1, 0));
    }

    @Test
    void cellsShowTheFormattedValues() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), 130);

        assertEquals("Squat · Clinical tags / contraindications: None", model.getValueAt(0, 0));
        assertEquals("Lower limb", model.getValueAt(0, 1));
        assertEquals("12 reps", model.getValueAt(0, 2));
        assertEquals("0", model.getValueAt(0, 3));
        assertEquals("130 BPM", model.getValueAt(0, 4));
    }

    @Test
    void cellShowsNotSetWhenHeartRateIsMissing() {
        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        assertEquals("not set", model.getValueAt(0, 4));
    }

    @Test
    void refreshNotifiesListenersSoTheTableRedraws() {
        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 120);
        int[] notifications = {0};
        model.getRows().addListener((InvalidationListener) event -> notifications[0]++);

        model.refresh();

        assertEquals(1, notifications[0]);
        assertEquals(1, model.getRowCount());
    }

    @Test
    void exerciseAtReturnsTheExerciseOfThatRow() {
        var squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 130);
        var plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL, 120);

        assertSame(squat, model.getExerciseAt(0));
        assertSame(plank, model.getExerciseAt(1));
        assertThrows(IndexOutOfBoundsException.class, () -> model.getExerciseAt(2));
    }

    @Test
    void rowsShrinkAndShiftAfterAnExerciseIsDeleted() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 130);
        var plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL, 120);
        catalog.createExercise("Curl", AnatomicalDistrict.UPPER_LIMB, GOAL, 110);

        catalog.deleteExercise(plank);
        model.refresh();

        assertEquals(2, model.getRowCount());
        assertEquals("Squat · Clinical tags / contraindications: None", model.getValueAt(0, 0));
        assertEquals("Curl · Clinical tags / contraindications: None", model.getValueAt(1, 0));
    }

    @Test
    void tableIsEmptyAgainWhenTheLastExerciseIsDeleted() {
        var squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 130);

        catalog.deleteExercise(squat);
        model.refresh();

        assertEquals(0, model.getRowCount());
    }

    @Test
    void tableRedrawsByItselfWhenTheCatalogChanges() {
        int[] redraws = {0};
        model.getRows().addListener((InvalidationListener) event -> redraws[0]++);

        var squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 5, 130);
        assertEquals(1, redraws[0]);
        assertEquals(1, model.getRowCount());

        catalog.updateExercise(squat, "Deep squat", AnatomicalDistrict.CORE, GOAL, 6, 130);
        assertEquals(2, redraws[0]);
        assertEquals("Deep squat · Clinical tags / contraindications: None", model.getValueAt(0, 0));

        catalog.deleteExercise(squat);
        assertEquals(3, redraws[0]);
        assertEquals(0, model.getRowCount());
    }

    @Test
    void tableDoesNotRedrawWhenAnOperationFails() {
        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 5, 130);
        int[] redraws = {0};
        model.getRows().addListener((InvalidationListener) event -> redraws[0]++);

        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("squat", AnatomicalDistrict.CORE, GOAL));

        assertEquals(0, redraws[0]);
    }

    @Test
    void rowOutsideTheCatalogIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> model.getValueAt(0, 0));
    }
}
