package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import medsim.ClinicalProfileType;
import medsim.PatientTelemetrySimulator;
import medsim.TelemetrySample;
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

    @Test
    void pausesTheActiveSessionAndStopsFurtherTelemetry() {
        var controller = new SessionMonitorController();
        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();
        controller.advanceTelemetry(3);

        assertTrue(controller.pauseSession());

        assertTrue(controller.isSessionPaused());
        assertFalse(controller.isSessionRunning());
        assertThrows(IllegalStateException.class, () -> controller.advanceTelemetry(1));
        assertEquals(3, controller.getActiveSession().getActiveExerciseElapsedSeconds());
    }

    @Test
    void forwardsEndRequestForPausedSession() {
        var controller = new SessionMonitorController();
        assertFalse(controller.endSession());

        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();
        controller.recordRepetition();
        assertTrue(controller.pauseSession());

        assertTrue(controller.endSession());

        assertTrue(controller.getActiveSession().isEnded());
        assertFalse(controller.isSessionActive());
        assertFalse(controller.endSession());
    }

    @Test
    void resetsCompletedSessionAndAllowsPreparingAnother() {
        var controller = new SessionMonitorController();
        assertFalse(controller.prepareForNewSession());

        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();
        for (int repetition = 0; repetition < 10; repetition++) {
            controller.recordRepetition();
        }

        assertTrue(controller.prepareForNewSession());
        assertTrue(controller.getActiveSession() == null);
        assertTrue(controller.getPreparedSession() == null);

        var nextExercise = exercise("Step-up", 4);
        controller.selectExercise(nextExercise);
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 2L);
        assertSame(nextExercise, controller.startSession().getActiveExercise());
        assertTrue(controller.isSessionRunning());
    }

    @Test
    void resetsEndedSession() {
        var controller = new SessionMonitorController();
        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();
        assertTrue(controller.endSession());

        assertTrue(controller.prepareForNewSession());
        assertTrue(controller.getActiveSession() == null);
        assertTrue(controller.getPreparedSession() == null);
    }

    @Test
    void resumesOnlyAPausedRepetitionSessionAndContinuesItsProgress() {
        var controller = new SessionMonitorController();
        assertFalse(controller.resumeSession());

        controller.selectExercise(exercise("Squat", 6));
        controller.prepareSession(ClinicalProfileType.ATHLETIC, 1L);
        controller.startSession();
        controller.recordRepetition();
        controller.recordRepetition();
        controller.recordRepetition();
        assertFalse(controller.resumeSession());
        assertTrue(controller.pauseSession());

        assertTrue(controller.resumeSession());

        assertTrue(controller.isSessionRunning());
        assertEquals(7, controller.getActiveSession().getActiveExerciseRemainingRepetitions().orElseThrow());
        controller.recordRepetition();
        assertEquals(6, controller.getActiveSession().getActiveExerciseRemainingRepetitions().orElseThrow());
    }

    @Test
    void forwardsSkipRequestsAndCompletesAfterSkippingTheLastExercise() {
        var controller = new SessionMonitorController();
        assertFalse(controller.skipActiveExercise());

        var first = exercise("Squat", 6);
        var second = exercise("Step-up", 4);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.ATHLETIC);
        protocol.addExercise(first);
        protocol.addExercise(second);
        controller.selectProtocol(protocol);
        controller.prepareProtocolSession(1L);
        controller.startSession();
        controller.recordRepetition();

        assertTrue(controller.skipActiveExercise());
        assertTrue(controller.isSessionRunning());
        assertSame(second, controller.getActiveSession().getActiveExercise());
        assertEquals(10, controller.getActiveSession().getActiveExerciseRemainingRepetitions().orElseThrow());

        assertTrue(controller.skipActiveExercise());
        assertFalse(controller.isSessionRunning());
        assertFalse(controller.skipActiveExercise());
    }

    @Test
    void rejectsProtocolsWithoutExercisesOrAssignedProfile() {
        var controller = new SessionMonitorController();
        var protocol = new TherapyProtocol("Empty protocol");
        controller.selectProtocol(protocol);

        assertTrue(!controller.canStartSelectedProtocol());
        assertThrows(IllegalStateException.class, () -> controller.prepareProtocolSession(12L));

        protocol.setTargetProfile(ClinicalProfileType.ATHLETIC);
        assertTrue(!controller.canStartSelectedProtocol());
        assertThrows(IllegalStateException.class, () -> controller.prepareProtocolSession(12L));
    }

    @Test
    void preparesAndStartsProtocolWithItsProfileAndFirstExercise() {
        var controller = new SessionMonitorController();
        var first = exercise("Squat", 6);
        var second = exercise("Step-up", 4);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(first);
        protocol.addExercise(second);
        controller.selectProtocol(protocol);

        assertTrue(controller.canStartSelectedProtocol());
        var prepared = controller.prepareProtocolSession(42L);
        assertSame(protocol, prepared.getPreparedProtocol());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, prepared.getProfileType());
        assertEquals(java.util.List.of(first, second), prepared.getPreparedExercises());
        assertTrue(!prepared.isRunning());

        var running = controller.startSession();
        assertSame(prepared, running);
        assertSame(first, running.getActiveExercise());
        assertTrue(controller.isSessionRunning());
    }

    @Test
    void allowsControllerToAddUpcomingExercisesOnlyToAnActiveProtocolSession() {
        var controller = new SessionMonitorController();
        var active = exercise("Squat", 6);
        var alreadyUpcoming = exercise("Step-up", 4);
        var addedWhileRunning = exercise("Lunge", 5);
        var addedWhilePaused = exercise("Stretch", 2);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.ATHLETIC);
        protocol.addExercise(active);
        protocol.addExercise(alreadyUpcoming);
        controller.selectProtocol(protocol);
        controller.prepareProtocolSession(42L);

        assertFalse(controller.canAddUpcomingExercise());
        assertFalse(controller.addUpcomingExercise(addedWhileRunning));

        controller.startSession();
        assertTrue(controller.canAddUpcomingExercise());
        assertTrue(controller.addUpcomingExercise(addedWhileRunning));
        assertTrue(controller.pauseSession());
        assertTrue(controller.canAddUpcomingExercise());
        assertTrue(controller.addUpcomingExercise(addedWhilePaused));
        assertEquals(java.util.List.of(active, alreadyUpcoming, addedWhileRunning, addedWhilePaused),
                controller.getActiveSession().getPreparedExercises());

        assertTrue(controller.endSession());
        assertFalse(controller.canAddUpcomingExercise());
        assertFalse(controller.addUpcomingExercise(exercise("Rejected", 1)));
    }

    @Test
    void protocolTelemetryUsesItsProfileAndActiveExerciseIntensity() {
        var controller = new SessionMonitorController();
        var first = exercise("Squat", 6);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(first);
        controller.selectProtocol(protocol);
        controller.prepareProtocolSession(42L);
        controller.startSession();

        var expectedSimulator = new PatientTelemetrySimulator(ClinicalProfileType.CARDIAC_REHAB, 42L);
        var expected = expectedSimulator.step(3, 6, false);
        var actual = controller.advanceTelemetry(3);
        assertSampleEquals(expected, actual);
    }

    @Test
    void cannotPrepareAnotherProtocolSessionWhileOneIsRunning() {
        var controller = new SessionMonitorController();
        var firstProtocol = protocolWithExercise("First", exercise("Squat", 6));
        controller.selectProtocol(firstProtocol);
        controller.prepareProtocolSession(1L);
        controller.startSession();

        controller.selectProtocol(protocolWithExercise("Second", exercise("Step-up", 4)));
        assertThrows(IllegalStateException.class, () -> controller.prepareProtocolSession(2L));
    }

    @Test
    void detectsProtocolsUsedByPreparedOrRunningSessions() {
        var controller = new SessionMonitorController();
        var protocol = protocolWithExercise("First", exercise("Squat", 6));
        controller.selectProtocol(protocol);
        controller.prepareProtocolSession(1L);

        assertTrue(controller.isProtocolInUse(protocol));
        controller.startSession();
        assertTrue(controller.isProtocolInUse(protocol));
        assertTrue(!controller.isProtocolInUse(
                protocolWithExercise("Other", exercise("Step-up", 4))));
    }

    private static TherapyProtocol protocolWithExercise(String name, RehabilitationExercise exercise) {
        var protocol = new TherapyProtocol(name, ClinicalProfileType.ATHLETIC);
        protocol.addExercise(exercise);
        return protocol;
    }

    private static void assertSampleEquals(TelemetrySample expected, TelemetrySample actual) {
        assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds());
        assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm());
        assertEquals(expected.getSpo2Percentage(), actual.getSpo2Percentage());
        assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex());
        assertEquals(expected.getPainScore(), actual.getPainScore());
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
