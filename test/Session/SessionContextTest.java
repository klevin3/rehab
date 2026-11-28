package Session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import medsim.ClinicalProfileType;
import medsim.PatientTelemetrySimulator;
import medsim.TelemetrySample;
import org.junit.jupiter.api.Test;

class SessionContextTest {
    private static final ClinicalProfileType PROFILE = ClinicalProfileType.PULMONARY_COPD;
    private static final long SEED = 42L;

    @Test
    void exposesTheSimulatorsInitialSample() {
        var session = new SessionContext(PROFILE, SEED);
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);

        assertSampleEquals(simulator.getCurrentSample(), session.getLatestSample());
    }

    @Test
    void advancesAndRetainsTelemetryUsingTheActiveExerciseIntensity() {
        var session = new SessionContext(PROFILE, SEED);
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);
        var goal = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);
        var squat = new RehabilitationExercise("Squat", AnatomicalDistrict.LOWER_LIMB, goal);
        squat.setTargetIntensity(8);
        var stepUp = new RehabilitationExercise("Step-up", AnatomicalDistrict.LOWER_LIMB, goal);
        stepUp.setTargetIntensity(3);

        var firstSample = session.tick(2, squat);
        assertSampleEquals(simulator.step(2, 8, false), firstSample);
        assertSame(firstSample, session.getLatestSample());

        var secondSample = session.tick(3, stepUp);
        assertSampleEquals(simulator.step(3, 3, false), secondSample);
        assertSame(secondSample, session.getLatestSample());
    }

    @Test
    void startsInIdleAndMakesThePreparedExerciseActive() {
        var exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12));
        var session = new SessionContext(PROFILE, SEED, exercise);

        assertFalse(session.isRunning());
        assertNull(session.getActiveExercise());
        assertSame(exercise, session.getPreparedExercise());

        session.start();

        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertSame(exercise, ((RunningState) session.getState()).getActiveExercise());
    }

    @Test
    void cannotStartTheSameSessionTwice() {
        var exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12));
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();

        assertThrows(IllegalStateException.class, session::start);
    }

    private static void assertSampleEquals(TelemetrySample expected, TelemetrySample actual) {
        assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds());
        assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm());
        assertEquals(expected.getSpo2Percentage(), actual.getSpo2Percentage());
        assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex());
        assertEquals(expected.getPainScore(), actual.getPainScore());
    }
}
