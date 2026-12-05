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

    @Test
    void pausePreservesTimedExerciseProgressAndPreventsFurtherTicks() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tick(7);
        int activeIndex = session.getActiveExerciseIndex();

        assertTrue(session.pause());

        assertTrue(session.isPaused());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(activeIndex, session.getActiveExerciseIndex());
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
        assertEquals(53, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertThrows(IllegalStateException.class, () -> session.tick(1));
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
    }

    @Test
    void pausePreservesRepetitionProgressAndPreventsFurtherRepetitions() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.recordRepetition();
        session.recordRepetition();

        assertTrue(session.pause());

        assertEquals(8, session.getActiveExerciseRemainingRepetitions().orElseThrow());
        assertThrows(IllegalStateException.class, session::recordRepetition);
        assertEquals(8, session.getActiveExerciseRemainingRepetitions().orElseThrow());
    }

    @Test
    void resumesTimedExerciseAndPreservesItsProgress() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tick(7);
        session.pause();

        assertTrue(session.resume());

        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(7, session.getActiveExerciseElapsedSeconds());
        assertEquals(53, session.getActiveExerciseRemainingSeconds().orElseThrow());
        session.tick(1);
        assertEquals(8, session.getActiveExerciseElapsedSeconds());
        assertEquals(52, session.getActiveExerciseRemainingSeconds().orElseThrow());
    }

    @Test
    void resumesRepetitionExerciseAndPreservesItsProgress() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.recordRepetition();
        session.recordRepetition();
        session.pause();

        assertTrue(session.resume());

        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(8, session.getActiveExerciseRemainingRepetitions().orElseThrow());
        session.recordRepetition();
        assertEquals(7, session.getActiveExerciseRemainingRepetitions().orElseThrow());
    }

    @Test
    void cannotResumeAnIdleRunningOrCompletedSession() {
        var idle = new SessionContext(PROFILE, SEED);
        assertFalse(idle.resume());
        assertTrue(idle.getState() instanceof IdleState);

        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 1, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        assertFalse(session.resume());
        session.tick(1);

        assertFalse(session.resume());
        assertTrue(session.getState() instanceof CompletedState);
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
        session.tick(7);

        assertTrue(session.skipActiveExercise());

        assertTrue(session.isRunning());
        assertSame(second, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
        assertEquals(10, session.getActiveExerciseRemainingRepetitions().orElseThrow());
    }

    @Test
    void allowsAddingUpcomingExercisesOnlyDuringAnActiveProtocolSession() {
        var first = exercise("Completed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var active = exercise("Active step-up", ExerciseGoal.Type.DURATION, 60, 6);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(active);

        var idle = new SessionContext(protocol, SEED);
        assertFalse(idle.canAddUpcomingExercise());

        idle.start();
        idle.tick(60);
        idle.tick(7);
        var planBeforeCheck = idle.getPreparedExercises();

        assertTrue(idle.canAddUpcomingExercise());
        assertSame(active, idle.getActiveExercise());
        assertEquals(1, idle.getActiveExerciseIndex());
        assertEquals(7, idle.getActiveExerciseElapsedSeconds());
        assertSame(first, idle.getPreparedExercises().get(0));
        assertSame(planBeforeCheck, idle.getPreparedExercises());

        assertTrue(idle.pause());
        assertTrue(idle.canAddUpcomingExercise());
        assertSame(active, idle.getActiveExercise());
        assertEquals(7, idle.getActiveExerciseElapsedSeconds());

        assertTrue(idle.resume());
        idle.tick(60);
        assertFalse(idle.canAddUpcomingExercise());
    }

    @Test
    void doesNotAllowAddingUpcomingExercisesToSingleExerciseSessions() {
        var session = new SessionContext(
                PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.DURATION, 60, 5));
        session.start();

        assertFalse(session.canAddUpcomingExercise());
        assertFalse(session.addUpcomingExercise(exercise("Step-up", ExerciseGoal.Type.DURATION, 60, 4)));
    }

    @Test
    void appendsExerciseAfterExistingUpcomingItemsWithoutChangingCompletedOrActiveExercises() {
        var completed = exercise("Completed squat", ExerciseGoal.Type.DURATION, 1, 5);
        var active = exercise("Active step-up", ExerciseGoal.Type.DURATION, 60, 6);
        var alreadyUpcoming = exercise("Planned lunge", ExerciseGoal.Type.REPETITIONS, 10, 4);
        var added = exercise("Added stretch", ExerciseGoal.Type.DURATION, 30, 2);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(completed);
        protocol.addExercise(active);
        protocol.addExercise(alreadyUpcoming);
        var session = new SessionContext(protocol, SEED);
        session.start();
        session.tick(1);
        session.tick(8);

        assertTrue(session.addUpcomingExercise(added));

        assertEquals(List.of(completed, active, alreadyUpcoming, added), session.getPreparedExercises());
        assertEquals(List.of(completed, active, alreadyUpcoming), protocol.getExercises());
        assertSame(active, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertEquals(8, session.getActiveExerciseElapsedSeconds());
        assertTrue(session.isRunning());

        assertTrue(session.skipActiveExercise());
        assertSame(alreadyUpcoming, session.getActiveExercise());
        assertTrue(session.skipActiveExercise());
        assertSame(added, session.getActiveExercise());
    }

    @Test
    void appendsUpcomingExerciseWhileNormallyPausedWithoutResumingOrResettingProgress() {
        var active = exercise("Active squat", ExerciseGoal.Type.DURATION, 60, 5);
        var alreadyUpcoming = exercise("Planned step-up", ExerciseGoal.Type.REPETITIONS, 10, 4);
        var added = exercise("Added lunge", ExerciseGoal.Type.DURATION, 30, 3);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(active);
        protocol.addExercise(alreadyUpcoming);
        var session = new SessionContext(protocol, SEED);
        session.start();
        session.tick(9);
        assertTrue(session.pause());

        assertTrue(session.addUpcomingExercise(added));

        assertTrue(session.isPaused());
        assertSame(active, session.getActiveExercise());
        assertEquals(0, session.getActiveExerciseIndex());
        assertEquals(9, session.getActiveExerciseElapsedSeconds());
        assertEquals(List.of(active, alreadyUpcoming, added), session.getPreparedExercises());
    }

    @Test
    void rejectsAddingUpcomingExercisesToIdleEndedAndCompletedProtocolSessions() {
        var idleProtocol = new TherapyProtocol("Idle", PROFILE);
        idleProtocol.addExercise(exercise("Idle exercise", ExerciseGoal.Type.DURATION, 60, 5));
        var idle = new SessionContext(idleProtocol, SEED);
        var added = exercise("Added stretch", ExerciseGoal.Type.DURATION, 30, 2);
        assertFalse(idle.addUpcomingExercise(added));

        var endedProtocol = new TherapyProtocol("Ended", PROFILE);
        endedProtocol.addExercise(exercise("Ended exercise", ExerciseGoal.Type.DURATION, 60, 5));
        var ended = new SessionContext(endedProtocol, SEED);
        ended.start();
        assertTrue(ended.end());
        assertFalse(ended.addUpcomingExercise(added));

        var completedProtocol = new TherapyProtocol("Completed", PROFILE);
        completedProtocol.addExercise(exercise("Short exercise", ExerciseGoal.Type.DURATION, 1, 5));
        var completed = new SessionContext(completedProtocol, SEED);
        completed.start();
        completed.tick(1);
        assertFalse(completed.addUpcomingExercise(added));
    }

    @Test
    void skippingTheLastExerciseCompletesTheSession() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.recordRepetition();

        assertTrue(session.skipActiveExercise());

        assertTrue(session.getState() instanceof CompletedState);
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertTrue(session.getActiveExerciseRemainingRepetitions().isEmpty());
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
        completed.tick(1);
        assertFalse(completed.skipActiveExercise());
        assertTrue(completed.getState() instanceof CompletedState);
    }

    @Test
    void endsRunningSessionAndDiscardsActiveExerciseProgress() {
        var session = new SessionContext(
                PROFILE, SEED, exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5));
        session.start();
        session.tick(7);

        assertTrue(session.end());

        assertTrue(session.isEnded());
        assertFalse(session.isRunning());
        assertFalse(session.isPaused());
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
        assertTrue(session.getActiveExerciseRemainingSeconds().isEmpty());
        assertThrows(IllegalStateException.class, () -> session.tick(1));
        assertFalse(session.resume());
        assertFalse(session.skipActiveExercise());
        assertFalse(session.end());
    }

    @Test
    void endsPausedSessionAndDiscardsRepetitionProgress() {
        var session = new SessionContext(
                PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5));
        session.start();
        session.recordRepetition();
        session.recordRepetition();
        assertTrue(session.pause());

        assertTrue(session.end());

        assertTrue(session.isEnded());
        assertNull(session.getActiveExercise());
        assertTrue(session.getActiveExerciseRemainingRepetitions().isEmpty());
        assertThrows(IllegalStateException.class, session::recordRepetition);
    }

    @Test
    void cannotEndIdleOrCompletedSession() {
        var idle = new SessionContext(PROFILE, SEED);
        assertFalse(idle.end());
        assertTrue(idle.getState() instanceof IdleState);

        var completed = new SessionContext(
                PROFILE, SEED, exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5));
        completed.start();
        completed.tick(1);

        assertFalse(completed.end());
        assertTrue(completed.getState() instanceof CompletedState);
    }

    @Test
    void resetsCompletedSessionToIdleAndCanStartItAgain() {
        var exercise = exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        session.tick(1);
        assertTrue(session.getState() instanceof CompletedState);

        assertTrue(session.reset());

        assertTrue(session.getState() instanceof IdleState);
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
        session.tick(7);
        session.end();

        assertTrue(session.reset());

        assertTrue(session.getState() instanceof IdleState);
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
        assertTrue(session.getState() instanceof IdleState);
    }

    @Test
    void completesSingleTimedExerciseExactlyAtItsTarget() {
        var exercise = exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();

        assertEquals(0, session.getActiveExerciseIndex());
        assertEquals(5, session.getActiveExerciseRemainingSeconds().orElseThrow());
        session.tick(4);
        assertTrue(session.isRunning());
        assertEquals(4, session.getActiveExerciseElapsedSeconds());
        assertEquals(1, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertSame(exercise, session.getActiveExercise());

        var finalSample = session.tick(1);
        assertTrue(session.getState() instanceof CompletedState);
        assertNull(session.getActiveExercise());
        assertEquals(-1, session.getActiveExerciseIndex());
        assertTrue(session.getActiveExerciseRemainingSeconds().isEmpty());
        assertEquals(5, session.getActiveExerciseElapsedSeconds());
        assertEquals(5, finalSample.getElapsedSeconds());
        assertThrows(IllegalStateException.class, () -> session.tick(1));
        assertSame(finalSample, session.getLatestSample());
    }

    @Test
    void limitsAnOversizedTickToTheRemainingDuration() {
        var session = new SessionContext(PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4));
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);
        session.start();

        assertSampleEquals(simulator.step(2, 4, false), session.tick(2));
        assertSampleEquals(simulator.step(3, 4, false), session.tick(10));
        assertTrue(session.getState() instanceof CompletedState);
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
        session.start();

        assertSampleEquals(simulator.step(5, 4, false), session.tick(7));
        assertTrue(session.isRunning());
        assertSame(second, session.getActiveExercise());
        assertSame(second, ((RunningState) session.getState()).getActiveExercise());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());

        assertSampleEquals(simulator.step(2, 6, false), session.tick(2));
        assertTrue(session.isRunning());
        assertEquals(2, session.getActiveExerciseElapsedSeconds());
        assertSampleEquals(simulator.step(1, 6, false), session.tick(1));
        assertTrue(session.getState() instanceof CompletedState);
        assertNull(session.getActiveExercise());
        assertEquals(8, session.getLatestSample().getElapsedSeconds());
    }

    @Test
    void resetsElapsedTimeForRepeatedOccurrencesOfTheSameExercise() {
        var exercise = exercise("Squat", ExerciseGoal.Type.DURATION, 2, 4);
        var protocol = new TherapyProtocol("Circuit", PROFILE);
        protocol.addExercise(exercise);
        protocol.addExercise(exercise);
        var session = new SessionContext(protocol, SEED);
        session.start();

        session.tick(2);
        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());

        session.tick(2);
        assertTrue(session.getState() instanceof CompletedState);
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

        session.tick(2);
        session.tick(10);

        assertTrue(session.isRunning());
        assertSame(counted, session.getActiveExercise());
        assertEquals(10, session.getActiveExerciseElapsedSeconds());
        assertTrue(session.getActiveExerciseRemainingSeconds().isEmpty());
        assertEquals(3, session.getActiveExerciseRemainingRepetitions().orElseThrow());
    }

    @Test
    void completesSingleRepetitionExerciseOnTheLastRecordedRep() {
        var exercise = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 3, 6);
        var session = new SessionContext(PROFILE, SEED, exercise);
        session.start();
        assertEquals(3, session.getActiveExerciseRemainingRepetitions().orElseThrow());

        var sample = session.tick(10);
        assertEquals(3, session.getActiveExerciseRemainingRepetitions().orElseThrow());
        session.recordRepetition();
        assertEquals(2, session.getActiveExerciseRemainingRepetitions().orElseThrow());
        session.recordRepetition();
        assertTrue(session.isRunning());
        assertSame(exercise, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseRemainingRepetitions().orElseThrow());

        session.recordRepetition();
        assertTrue(session.getState() instanceof CompletedState);
        assertNull(session.getActiveExercise());
        assertTrue(session.getActiveExerciseRemainingRepetitions().isEmpty());
        assertSame(sample, session.getLatestSample());
        assertThrows(IllegalStateException.class, session::recordRepetition);
    }

    @Test
    void resetsRepetitionsForTheNextOccurrenceAndCanAdvanceToATimedExercise() {
        var counted = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 2, 6);
        var timed = exercise("Cool-down", ExerciseGoal.Type.DURATION, 3, 2);
        var protocol = new TherapyProtocol("Mixed", PROFILE);
        protocol.addExercise(counted);
        protocol.addExercise(counted);
        protocol.addExercise(timed);
        var session = new SessionContext(protocol, SEED);
        session.start();

        session.recordRepetition();
        session.recordRepetition();
        assertSame(counted, session.getActiveExercise());
        assertEquals(1, session.getActiveExerciseIndex());
        assertEquals(2, session.getActiveExerciseRemainingRepetitions().orElseThrow());
        session.recordRepetition();
        assertEquals(1, session.getActiveExerciseRemainingRepetitions().orElseThrow());
        session.recordRepetition();
        assertSame(timed, session.getActiveExercise());
        assertEquals(0, session.getActiveExerciseElapsedSeconds());
        assertEquals(3, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertTrue(session.getActiveExerciseRemainingRepetitions().isEmpty());

        session.tick(3);
        assertTrue(session.getState() instanceof CompletedState);
    }

    @Test
    void rejectsRepetitionsOutsideAnActiveRepetitionExercise() {
        var session = new SessionContext(PROFILE, SEED, exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4));
        assertThrows(IllegalStateException.class, session::recordRepetition);
        session.start();
        session.tick(1);

        assertThrows(IllegalStateException.class, session::recordRepetition);
        assertEquals(4, session.getActiveExerciseRemainingSeconds().orElseThrow());
        assertTrue(session.getActiveExerciseRemainingRepetitions().isEmpty());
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
