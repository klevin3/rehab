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
import Organization.TherapyProtocol;
import java.util.ArrayList;
import java.util.List;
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
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 60, 8));
        protocol.addExercise(exercise("Step-up", ExerciseGoal.Type.DURATION, 60, 3));
        var session = new SessionContext(protocol, SEED);
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);
        session.start();

        var firstSample = session.tickElapsed(2);
        assertSampleEquals(simulator.step(2, 8, false), firstSample);
        assertSame(firstSample, session.getLatestSample());

        assertTrue(session.skipActiveExercise());
        var secondSample = session.tickElapsed(3);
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

    @Test
    void pausePreservesTimedExerciseProgressAndPreventsFurtherTicks() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tickElapsed(7);
        int activeIndex = session.getActiveExerciseIndex();

        assertTrue(session.pause());

        assertTrue(session.isPaused());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(activeIndex, session.getActiveExerciseIndex());
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
        assertEquals(53, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertThrows(IllegalStateException.class, () -> session.tickElapsed(1));
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
    }

    @Test
    void pauseKeepsTheRepetitionExerciseAndPreventsAdvancing() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();

        assertTrue(session.pause());

        assertTrue(session.hasActiveRepetitionGoal());
        assertFalse(session.skipActiveExercise());
        assertSame(exercise, session.getActiveExercise());
    }

    @Test
    void resumesTimedExerciseAndPreservesItsProgress() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tickElapsed(7);
        session.pause();

        assertTrue(session.resume());

        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
        assertEquals(53, session.getActiveExerciseRemainingSeconds().orElseThrow());
        session.tickElapsed(1);
        assertEquals(8, session.getActiveExerciseElapsedSeconds());
        assertEquals(52, session.getActiveExerciseRemainingSeconds().orElseThrow());
    }

    @Test
    void resumesRepetitionExerciseAndAllowsCompletion() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.pause();

        assertTrue(session.resume());

        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertTrue(session.hasActiveRepetitionGoal());
        assertTrue(session.skipActiveExercise());
        assertEquals(SessionStatus.COMPLETED, session.getState());
    }

    @Test
    void cannotResumeAnIdleRunningOrCompletedSession() {
        var idle = new SessionContext(PROFILE, SEED);
        assertFalse(idle.resume());
        assertEquals(SessionStatus.IDLE, idle.getState());

        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 1, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        assertFalse(session.resume());
        session.tickElapsed(1);

        assertFalse(session.resume());
        assertEquals(SessionStatus.COMPLETED, session.getState());
    }

    @Test
    void skipsToTheNextExerciseAndResetsItsProgress() {
        var first = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10, 6);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var session = new SessionContext(protocol, SEED);
        session.start();
        session.tickElapsed(7);

        assertTrue(session.skipActiveExercise());

        assertTrue(session.isRunning());
        assertSame(second, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
        assertTrue(session.hasActiveRepetitionGoal());
    }

    @Test
    void skippingTheLastExerciseCompletesTheSession() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        assertTrue(session.skipActiveExercise());

        assertEquals(SessionStatus.COMPLETED, session.getState());
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertFalse(session.hasActiveRepetitionGoal());
    }

    @Test
    void cannotSkipWhenSessionIsIdlePausedOrCompleted() {
        var idle = new SessionContext(PROFILE, SEED);
        assertFalse(idle.skipActiveExercise());

        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var paused = new SessionContext(PROFILE, SEED, exercise);
        paused.start();
        assertTrue(paused.pause());
        assertFalse(paused.skipActiveExercise());

        var completed = new SessionContext(
                PROFILE, SEED, exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5));
        completed.start();
        completed.tickElapsed(1);
        assertFalse(completed.skipActiveExercise());
        assertEquals(SessionStatus.COMPLETED, completed.getState());
    }

    @Test
    void endsRunningSessionAndKeepsProgressUntilReset() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tickElapsed(7);

        assertTrue(session.end());

        assertTrue(session.isEnded());
        assertFalse(session.isRunning());
        assertFalse(session.isPaused());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(0, session.getActiveExerciseIndex());
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
        assertEquals(53, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertThrows(IllegalStateException.class, () -> session.tickElapsed(1));
        assertFalse(session.resume());
        assertFalse(session.skipActiveExercise());
        assertFalse(session.end());
    }

    @Test
    void endsPausedRepetitionSessionAndKeepsItsExerciseUntilReset() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        assertTrue(session.pause());

        assertTrue(session.end());

        assertTrue(session.isEnded());
        assertSame(exercise, session.getActiveExercise());
        assertTrue(session.hasActiveRepetitionGoal());
        assertFalse(session.skipActiveExercise());
    }

    @Test
    void cannotEndIdleOrCompletedSession() {
        var idle = new SessionContext(PROFILE, SEED);
        assertFalse(idle.end());
        assertEquals(SessionStatus.IDLE, idle.getState());

        var completed = new SessionContext(
                PROFILE, SEED, exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5));
        completed.start();
        completed.tickElapsed(1);

        assertFalse(completed.end());
        assertEquals(SessionStatus.COMPLETED, completed.getState());
    }

    @Test
    void resetsCompletedSessionToIdleAndCanStartItAgain() {
        var exercise = exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tickElapsed(1);
        assertEquals(SessionStatus.COMPLETED, session.getState());

        assertTrue(session.reset());

        assertEquals(SessionStatus.IDLE, session.getState());
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
        assertTrue(session.getActiveExerciseRemainingSeconds().isEmpty());
        session.start();
        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
    }

    @Test
    void resetsEndedSessionToIdle() {
        var session = new SessionContext(
                PROFILE, SEED, exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5));
        session.start();
        session.tickElapsed(7);
        session.end();

        assertTrue(session.reset());

        assertEquals(SessionStatus.IDLE, session.getState());
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
    }

    @Test
    void cannotResetIdleOrActiveSession() {
        var idle = new SessionContext(PROFILE, SEED);
        assertFalse(idle.reset());

        var running = new SessionContext(
                PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5));
        running.start();
        assertFalse(running.reset());
        assertTrue(running.pause());
        assertFalse(running.reset());
        assertTrue(running.isPaused());
    }

    @Test
    void cannotPauseAnIdleSession() {
        var session = new SessionContext(PROFILE, SEED);

        assertFalse(session.pause());
        assertEquals(SessionStatus.IDLE, session.getState());
    }

    @Test
    void completesSingleTimedExerciseExactlyAtItsTarget() {
        var exercise = exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();

        assertEquals(0, session.getActiveExerciseIndex());
        assertEquals(5, session.getActiveExerciseRemainingSeconds().orElseThrow());
        session.tickElapsed(4);
        assertTrue(session.isRunning());
        assertEquals(4, session.getActiveExerciseElapsedSeconds());
        assertEquals(1, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertSame(exercise, session.getActiveExercise());

        var finalSample = session.tickElapsed(1);
        assertEquals(SessionStatus.COMPLETED, session.getState());
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertTrue(session.getActiveExerciseRemainingSeconds().isEmpty());
        assertEquals(5, session.getActiveExerciseElapsedSeconds());
        assertEquals(5, finalSample.getElapsedSeconds());
        assertThrows(IllegalStateException.class, () -> session.tickElapsed(1));
        assertSame(finalSample, session.getLatestSample());
    }

    @Test
    void limitsAnOversizedTickToTheRemainingDuration() {
        var session = new SessionContext(PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4));
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);
        session.start();

        assertSampleEquals(simulator.step(2, 4, false), session.tickElapsed(2));
        assertSampleEquals(simulator.step(3, 4, false), session.tickElapsed(10));
        assertEquals(SessionStatus.COMPLETED, session.getState());
        assertEquals(5, session.getActiveExerciseElapsedSeconds());
    }

    @Test
    void advancesToTheNextProtocolExerciseAndCompletesAfterTheLast() {
        var first = exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4);
        var second = exercise("Step-up", ExerciseGoal.Type.DURATION, 3, 6);
        var protocol = new TherapyProtocol("Warm-up", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var session = new SessionContext(protocol, SEED);
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);
        var observedExerciseIndices = new ArrayList<Integer>();
        session.latestSampleProperty().addListener((observable, old, sample) ->
                observedExerciseIndices.add(session.getActiveExerciseIndex()));
        session.start();

        assertSampleEquals(simulator.step(5, 4, false), session.tickElapsed(7));
        assertTrue(session.isRunning());
        assertSame(second, session.getActiveExercise());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());

        assertSampleEquals(simulator.step(2, 6, false), session.tickElapsed(2));
        assertTrue(session.isRunning());
        assertEquals(2, session.getActiveExerciseElapsedSeconds());
        assertSampleEquals(simulator.step(1, 6, false), session.tickElapsed(1));
        assertEquals(SessionStatus.COMPLETED, session.getState());
        assertNull(session.getActiveExercise());
        assertEquals(8, session.getLatestSample().getElapsedSeconds());
        assertEquals(List.of(1, 1, -1), observedExerciseIndices);
    }

    @Test
    void resetsElapsedTimeForRepeatedOccurrencesOfTheSameExercise() {
        var exercise = exercise("Squat", ExerciseGoal.Type.DURATION, 2, 4);
        var protocol = new TherapyProtocol("Circuit", PROFILE);
        protocol.addExercise(exercise);
        protocol.addExercise(exercise);
        var session = new SessionContext(protocol, SEED);
        session.start();

        session.tickElapsed(2);
        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());

        session.tickElapsed(2);
        assertEquals(SessionStatus.COMPLETED, session.getState());
        assertEquals(4, session.getLatestSample().getElapsedSeconds());
    }

    @Test
    void elapsedTimeAloneDoesNotAdvanceARepetitionExercise() {
        var counted = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 3, 6);
        var protocol = new TherapyProtocol("Mixed", PROFILE);
        protocol.addExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 2, 4));
        protocol.addExercise(counted);
        protocol.addExercise(exercise("Cool-down", ExerciseGoal.Type.DURATION, 2, 2));
        var session = new SessionContext(protocol, SEED);
        session.start();

        session.tickElapsed(2);
        session.tickElapsed(10);

        assertTrue(session.isRunning());
        assertSame(counted, session.getActiveExercise());
        assertEquals(10, session.getActiveExerciseElapsedSeconds());
        assertTrue(session.getActiveExerciseRemainingSeconds().isEmpty());
        assertTrue(session.hasActiveRepetitionGoal());
    }

    @Test
    void completingARepetitionExerciseKeepsItsLatestSample() {
        var exercise = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 3, 6);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        assertTrue(session.hasActiveRepetitionGoal());

        var sample = session.tickElapsed(10);
        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());

        assertTrue(session.skipActiveExercise());
        assertEquals(SessionStatus.COMPLETED, session.getState());
        assertNull(session.getActiveExercise());
        assertFalse(session.hasActiveRepetitionGoal());
        assertSame(sample, session.getLatestSample());
    }

    @Test
    void advancesThroughRepeatedOccurrencesToATimedExercise() {
        var counted = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 2, 6);
        var timed = exercise("Cool-down", ExerciseGoal.Type.DURATION, 3, 2);
        var protocol = new TherapyProtocol("Mixed", PROFILE);
        protocol.addExercise(counted);
        protocol.addExercise(counted);
        protocol.addExercise(timed);
        var session = new SessionContext(protocol, SEED);
        session.start();

        assertTrue(session.skipActiveExercise());
        assertSame(counted, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertTrue(session.hasActiveRepetitionGoal());
        assertTrue(session.skipActiveExercise());
        assertSame(timed, session.getActiveExercise());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
        assertEquals(3, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertFalse(session.hasActiveRepetitionGoal());

        session.tickElapsed(3);
        assertEquals(SessionStatus.COMPLETED, session.getState());
    }

    @Test
    void idleAndTimedExercisesHaveNoActiveRepetitionGoal() {
        var session = new SessionContext(PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4));
        assertFalse(session.hasActiveRepetitionGoal());
        session.start();
        session.tickElapsed(1);

        assertEquals(4, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertFalse(session.hasActiveRepetitionGoal());
    }

    private static RehabilitationExercise exercise(String name, ExerciseGoal.Type type, int target, int intensity) {
        var exercise = new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB, new ExerciseGoal(type, target));
        exercise.setTargetIntensity(intensity);
        return exercise;
    }

    private static void assertSampleEquals(TelemetrySample expected, TelemetrySample actual) {
        assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds());
        assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm());
        assertEquals(expected.getSpo2Percentage(), actual.getSpo2Percentage());
        assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex());
        assertEquals(expected.getPainScore(), actual.getPainScore());
    }
}
