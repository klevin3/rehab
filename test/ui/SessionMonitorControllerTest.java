package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;

class SessionMonitorControllerTest {

    @Test
    void preparesAndStartsTheSelectedExerciseForTheChosenProfile() {
        var controller = new SessionMonitorController();
        var exercise = exercise("Squat", 6);
        controller.selectExercise(exercise);

        var prepared = controller.prepareSession(ClinicalProfileType.CARDIAC_REHAB, 42L);
        assertSame(exercise, prepared.getPreparedExercise());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, prepared.getProfileType());
        assertTrue(controller.getActiveSession() == null);

        var running = controller.startSession();
        assertSame(prepared, running);
        assertSame(exercise, running.getActiveExercise());
        assertTrue(controller.isSessionRunning());
    }

    @Test
    void requiresExerciseAndPreparedSessionBeforeStart() {
        var controller = new SessionMonitorController();

        assertThrows(IllegalStateException.class,
                () -> controller.prepareSession(ClinicalProfileType.ATHLETIC, 7L));
        assertThrows(IllegalStateException.class, controller::startSession);
    }

    @Test
    void preventsPreparingAnotherSessionWhileOneIsRunning() {
        var controller = new SessionMonitorController();
        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();

        controller.selectExercise(exercise("Step-up", 4));
        assertThrows(IllegalStateException.class,
                () -> controller.prepareSession(ClinicalProfileType.ATHLETIC, 2L));
        assertThrows(IllegalStateException.class, controller::startSession);
    }

    @Test
    void advancesTelemetryOnlyAfterStartingAndUsesActiveExercise() {
        var controller = new SessionMonitorController();
        assertThrows(IllegalStateException.class, () -> controller.advanceTelemetry(1));

        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();

        var sample = controller.advanceTelemetry(1);
        assertEquals(1, sample.getElapsedSeconds());
        assertSame(sample, controller.getActiveSession().getLatestSample());
    }

    private static RehabilitationExercise exercise(String name, int intensity) {
        var exercise = new RehabilitationExercise(
                name,
                AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10)
        );
        exercise.setTargetIntensity(intensity);
        return exercise;
    }
}
