package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;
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
        assertEquals("Squat", model.getValueAt(0, 0));
        assertEquals("Plank", model.getValueAt(1, 0));
    }

    @Test
    void cellsShowTheFormattedValues() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12), 130);

        assertEquals("Squat", model.getValueAt(0, 0));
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
        int[] notifications = {0};
        model.addTableModelListener(event -> notifications[0]++);
        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 120);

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
        assertEquals("Squat", model.getValueAt(0, 0));
        assertEquals("Curl", model.getValueAt(1, 0));
    }

    @Test
    void tableIsEmptyAgainWhenTheLastExerciseIsDeleted() {
        var squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 130);

        catalog.deleteExercise(squat);
        model.refresh();

        assertEquals(0, model.getRowCount());
    }

    @Test
    void rowOutsideTheCatalogIsRejected() {
        assertThrows(IndexOutOfBoundsException.class, () -> model.getValueAt(0, 0));
    }
}
