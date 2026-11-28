package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * E1-07 - Create a catalog exercise.
 */
class ExerciseCatalogTest {

    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    private ExerciseCatalog catalog;

    @BeforeEach
    void setUp() {
        catalog = new ExerciseCatalog();
    }

    @Test
    void newCatalogIsEmpty() {
        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void createdExerciseIsAddedAndReturned() {
        RehabilitationExercise created = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertEquals(1, catalog.getExercises().size());
        assertSame(created, catalog.getExercises().get(0));
        assertEquals("Squat", created.name());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, created.getAnatomicalDistrict());
        assertEquals(GOAL, created.getGoal());
    }

    @Test
    void exercisesKeepInsertionOrder() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        catalog.createExercise("Bicep curl", AnatomicalDistrict.UPPER_LIMB, GOAL);

        assertEquals("Squat", catalog.getExercises().get(0).name());
        assertEquals("Plank", catalog.getExercises().get(1).name());
        assertEquals("Bicep curl", catalog.getExercises().get(2).name());
    }

    @Test
    void blankNameIsRejectedAndCatalogUnchanged() {
        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("   ", AnatomicalDistrict.CORE, GOAL));

        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void nullFieldsAreRejectedAndCatalogUnchanged() {
        assertThrows(NullPointerException.class,
                () -> catalog.createExercise(null, AnatomicalDistrict.CORE, GOAL));
        assertThrows(NullPointerException.class,
                () -> catalog.createExercise("Plank", null, GOAL));
        assertThrows(NullPointerException.class,
                () -> catalog.createExercise("Plank", AnatomicalDistrict.CORE, null));

        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void invalidGoalIsRejectedAndCatalogUnchanged() {
        assertThrows(IllegalArgumentException.class, () -> catalog.createExercise(
                "Plank", AnatomicalDistrict.CORE, new ExerciseGoal(ExerciseGoal.Type.DURATION, 0)));

        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void duplicateNameIsRejectedAndCatalogUnchanged() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL));

        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void duplicateNameIgnoresCaseAndSurroundingWhitespace() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);

        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("SQUAT", AnatomicalDistrict.LOWER_LIMB, GOAL));
        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("  squat  ", AnatomicalDistrict.LOWER_LIMB, GOAL));

        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void exerciseCanBeCreatedWithMaxSafeHeartRate() {
        RehabilitationExercise created = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 130);

        assertEquals(130, created.getMaxSafeHeartRateBpm());
        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void invalidHeartRateIsRejectedAndCatalogUnchanged() {
        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 221));

        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void duplicateNameIsRejectedAlsoWithHeartRate() {
        catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 130);

        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("squat", AnatomicalDistrict.CORE, GOAL, 120));

        assertEquals(1, catalog.getExercises().size());
    }

    @Test
    void updateChangesEveryFieldAndKeepsPosition() {
        catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL, 3, 120);
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 5, 130);
        ExerciseGoal newGoal = new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12);

        catalog.updateExercise(squat, "Deep squat", AnatomicalDistrict.CARDIO, newGoal, 8, 150);

        assertSame(squat, catalog.getExercises().get(1));
        assertEquals("Deep squat", squat.name());
        assertEquals(AnatomicalDistrict.CARDIO, squat.getAnatomicalDistrict());
        assertEquals(newGoal, squat.getGoal());
        assertEquals(8, squat.getTargetIntensity());
        assertEquals(150, squat.getMaxSafeHeartRateBpm());
    }

    @Test
    void updateCanKeepTheSameNameOrChangeItsCase() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 5, 130);

        catalog.updateExercise(squat, "Squat", AnatomicalDistrict.CORE, GOAL, 6, 130);
        assertEquals(6, squat.getTargetIntensity());

        catalog.updateExercise(squat, "SQUAT", AnatomicalDistrict.CORE, GOAL, 6, 130);
        assertEquals("SQUAT", squat.name());
    }

    @Test
    void updateRejectsNameOfAnotherExerciseAndChangesNothing() {
        catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL, 3, 120);
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 5, 130);

        assertThrows(IllegalArgumentException.class, () -> catalog.updateExercise(
                squat, "plank", AnatomicalDistrict.CARDIO, GOAL, 9, 200));

        assertEquals("Squat", squat.name());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, squat.getAnatomicalDistrict());
        assertEquals(5, squat.getTargetIntensity());
        assertEquals(130, squat.getMaxSafeHeartRateBpm());
    }

    @Test
    void updateWithAnInvalidValueChangesNothing() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL, 5, 130);

        assertThrows(IllegalArgumentException.class, () -> catalog.updateExercise(
                squat, "Deep squat", AnatomicalDistrict.CARDIO, GOAL, 11, 130));
        assertThrows(IllegalArgumentException.class, () -> catalog.updateExercise(
                squat, "   ", AnatomicalDistrict.CARDIO, GOAL, 5, 130));
        assertThrows(IllegalArgumentException.class, () -> catalog.updateExercise(
                squat, "Deep squat", AnatomicalDistrict.CARDIO, GOAL, 5, 221));
        assertThrows(NullPointerException.class, () -> catalog.updateExercise(
                squat, "Deep squat", null, GOAL, 5, 130));

        assertEquals("Squat", squat.name());
        assertEquals(AnatomicalDistrict.LOWER_LIMB, squat.getAnatomicalDistrict());
        assertEquals(5, squat.getTargetIntensity());
        assertEquals(130, squat.getMaxSafeHeartRateBpm());
    }

    @Test
    void updateRejectsAnExerciseThatIsNotInTheCatalog() {
        RehabilitationExercise outsider = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        assertThrows(IllegalArgumentException.class, () -> catalog.updateExercise(
                outsider, "Squat", AnatomicalDistrict.CORE, GOAL, 5, 130));
        assertThrows(NullPointerException.class, () -> catalog.updateExercise(
                null, "Squat", AnatomicalDistrict.CORE, GOAL, 5, 130));
    }

    @Test
    void deleteRemovesOnlyThatExerciseAndKeepsTheOrderOfTheOthers() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        RehabilitationExercise plank = catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);
        RehabilitationExercise curl = catalog.createExercise("Curl", AnatomicalDistrict.UPPER_LIMB, GOAL);

        catalog.deleteExercise(plank);

        assertEquals(2, catalog.getExercises().size());
        assertSame(squat, catalog.getExercises().get(0));
        assertSame(curl, catalog.getExercises().get(1));
    }

    @Test
    void deleteCanEmptyTheCatalog() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        catalog.deleteExercise(squat);

        assertTrue(catalog.getExercises().isEmpty());
    }

    @Test
    void deletedNameCanBeUsedAgain() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);
        catalog.deleteExercise(squat);

        RehabilitationExercise again = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        assertSame(again, catalog.getExercises().get(0));
    }

    @Test
    void deleteRejectsAnExerciseThatIsNotInTheCatalog() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);
        RehabilitationExercise sameNameOutsider = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        assertThrows(IllegalArgumentException.class, () -> catalog.deleteExercise(sameNameOutsider));
        assertThrows(NullPointerException.class, () -> catalog.deleteExercise(null));

        assertEquals(1, catalog.getExercises().size());
        assertSame(squat, catalog.getExercises().get(0));
    }

    @Test
    void deletingTwiceIsRejected() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);
        catalog.deleteExercise(squat);

        assertThrows(IllegalArgumentException.class, () -> catalog.deleteExercise(squat));
    }

    @Test
    void listenerIsNotifiedAfterEachSuccessfulCreateUpdateAndDelete() {
        int[] notifications = {0};
        catalog.addChangeListener(() -> notifications[0]++);

        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 5, 130);
        assertEquals(1, notifications[0]);

        catalog.updateExercise(squat, "Deep squat", AnatomicalDistrict.CORE, GOAL, 6, 130);
        assertEquals(2, notifications[0]);

        catalog.deleteExercise(squat);
        assertEquals(3, notifications[0]);
    }

    @Test
    void listenerSeesTheNewStateWhenNotified() {
        int[] sizeSeen = {-1};
        catalog.addChangeListener(() -> sizeSeen[0] = catalog.getExercises().size());

        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);
        assertEquals(1, sizeSeen[0]);

        catalog.deleteExercise(catalog.getExercises().get(0));
        assertEquals(0, sizeSeen[0]);
    }

    @Test
    void listenerIsNotNotifiedWhenAnOperationFails() {
        RehabilitationExercise squat = catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL, 5, 130);
        int[] notifications = {0};
        catalog.addChangeListener(() -> notifications[0]++);

        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("squat", AnatomicalDistrict.CORE, GOAL));
        assertThrows(IllegalArgumentException.class,
                () -> catalog.createExercise("   ", AnatomicalDistrict.CORE, GOAL));
        assertThrows(IllegalArgumentException.class,
                () -> catalog.updateExercise(squat, "Squat", AnatomicalDistrict.CORE, GOAL, 11, 130));
        assertThrows(IllegalArgumentException.class, () -> catalog.deleteExercise(
                new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL)));

        assertEquals(0, notifications[0]);
    }

    @Test
    void removedListenerIsNoLongerNotified() {
        int[] notifications = {0};
        Runnable listener = () -> notifications[0]++;
        catalog.addChangeListener(listener);
        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        catalog.removeChangeListener(listener);
        catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);

        assertEquals(1, notifications[0]);
    }

    @Test
    void severalListenersAreAllNotifiedAndOneMayUnregisterItself() {
        int[] first = {0};
        int[] second = {0};
        Runnable[] selfRemoving = new Runnable[1];
        selfRemoving[0] = () -> {
            first[0]++;
            catalog.removeChangeListener(selfRemoving[0]);
        };
        catalog.addChangeListener(selfRemoving[0]);
        catalog.addChangeListener(() -> second[0]++);

        catalog.createExercise("Squat", AnatomicalDistrict.CORE, GOAL);
        catalog.createExercise("Plank", AnatomicalDistrict.CORE, GOAL);

        assertEquals(1, first[0]);
        assertEquals(2, second[0]);
    }

    @Test
    void nullListenerIsRejected() {
        assertThrows(NullPointerException.class, () -> catalog.addChangeListener(null));
    }

    @Test
    void returnedListCannotBeModified() {
        RehabilitationExercise exercise = new RehabilitationExercise("Squat", AnatomicalDistrict.CORE, GOAL);

        assertThrows(UnsupportedOperationException.class, () -> catalog.getExercises().add(exercise));
        assertTrue(catalog.getExercises().isEmpty());
    }
}
