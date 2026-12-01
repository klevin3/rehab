package ui;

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
import Session.SessionStatus;
import java.util.ArrayList;
import java.util.List;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;
import org.junit.jupiter.api.Test;

class SessionMonitorControllerTest {

    @Test
    void observesStateChangesAndStopsFollowingAResetSession() {
        var controller = new SessionMonitorController();
        var observed = new ArrayList<SessionStatus>();
        var state = controller.sessionStateProperty();
        assertEquals(SessionStatus.IDLE, state.get());
        state.addListener((observable, old, current) -> observed.add(current));

        var running = controller.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertSame(running.getState(), state.get());
        assertTrue(controller.pauseSession());
        assertTrue(controller.resumeSession());
        assertTrue(controller.skipActiveExercise());
        assertTrue(controller.newSession());
        running.start();
        controller.startExerciseSession(exercise("Step-up", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(controller.endSession());

        assertEquals(List.of(SessionStatus.RUNNING, SessionStatus.PAUSED, SessionStatus.RUNNING,
                SessionStatus.COMPLETED, SessionStatus.IDLE, SessionStatus.RUNNING, SessionStatus.ENDED), observed);
    }

    @Test
    void startsTheSelectedExerciseForTheChosenProfile() {
        var controller = new SessionMonitorController();
        var exercise = exercise("Squat", 6);

        var running = controller.startExerciseSession(exercise, ClinicalProfileType.CARDIAC_REHAB);
        assertSame(running, controller.getCurrentSession());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, running.getProfileType());
        assertSame(exercise, running.getActiveExercise());
        assertEquals(SessionStatus.RUNNING, controller.sessionStateProperty().get());
    }

    @Test
    void requiresExerciseAndProfileBeforeStart() {
        var controller = new SessionMonitorController();

        assertThrows(IllegalStateException.class,
                () -> controller.startExerciseSession(null, ClinicalProfileType.ATHLETIC));
        assertThrows(NullPointerException.class, () -> controller.startExerciseSession(exercise("Squat", 6), null));
        assertNull(controller.getCurrentSession());
    }

    @Test
    void observesTelemetryFromTheCurrentSession() {
        var controller = new SessionMonitorController();
        var observedSamples = new ArrayList<TelemetrySample>();
        controller.telemetrySampleProperty().addListener((observable, old, sample) -> observedSamples.add(sample));
        assertNull(controller.telemetrySampleProperty().get());

        var session = controller.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        var initialSample = session.getLatestSample();

        var sample = session.tickElapsed(1);
        assertEquals(1, sample.getElapsedSeconds());
        assertSame(sample, session.getLatestSample());
        var nextSample = session.tickElapsed(1);
        assertEquals(List.of(initialSample, sample, nextSample), observedSamples);

        assertTrue(controller.endSession());
        assertTrue(controller.newSession());
        assertNull(controller.telemetrySampleProperty().get());
        session.start();
        session.tickElapsed(1);
        assertNull(controller.telemetrySampleProperty().get());
    }

    @Test
    void pausesTheActiveSessionAndStopsFurtherTelemetry() {
        var controller = new SessionMonitorController();
        var session = controller.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        session.tickElapsed(3);

        assertTrue(controller.pauseSession());

        assertEquals(SessionStatus.PAUSED, controller.sessionStateProperty().get());
        assertThrows(IllegalStateException.class, () -> session.tickElapsed(1));
        assertEquals(3, session.getActiveExerciseElapsedSeconds());
    }

    @Test
    void forwardsEndRequestForPausedSession() {
        var controller = new SessionMonitorController();
        assertFalse(controller.endSession());

        controller.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(controller.pauseSession());

        assertTrue(controller.endSession());

        assertTrue(controller.getCurrentSession().isEnded());
        assertEquals(SessionStatus.ENDED, controller.sessionStateProperty().get());
        assertFalse(controller.endSession());
    }

    @Test
    void resetsCompletedSessionAndAllowsStartingAnother() {
        var controller = new SessionMonitorController();
        assertFalse(controller.newSession());

        controller.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(controller.skipActiveExercise());

        assertTrue(controller.newSession());
        assertTrue(controller.getCurrentSession() == null);

        var nextExercise = exercise("Step-up", 4);
        var next = controller.startExerciseSession(nextExercise, ClinicalProfileType.ATHLETIC);
        assertSame(nextExercise, next.getActiveExercise());
        assertEquals(SessionStatus.RUNNING, controller.sessionStateProperty().get());
    }

    @Test
    void resetsEndedSession() {
        var controller = new SessionMonitorController();
        controller.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(controller.endSession());

        assertTrue(controller.newSession());
        assertTrue(controller.getCurrentSession() == null);
    }

    @Test
    void resumesOnlyAPausedRepetitionSessionAndAllowsCompletion() {
        var controller = new SessionMonitorController();
        assertFalse(controller.resumeSession());

        var exercise = exercise("Squat", 6);
        var session = controller.startExerciseSession(exercise, ClinicalProfileType.ATHLETIC);
        assertFalse(controller.resumeSession());
        assertTrue(controller.pauseSession());

        assertTrue(controller.resumeSession());

        assertEquals(SessionStatus.RUNNING, controller.sessionStateProperty().get());
        assertSame(exercise, session.getActiveExercise());
        assertTrue(session.hasActiveRepetitionGoal());
        assertTrue(controller.skipActiveExercise());
        assertEquals(SessionStatus.COMPLETED, controller.sessionStateProperty().get());
    }

    @Test
    void forwardsSkipRequestsAndCompletesAfterSkippingTheLastExercise() {
        var controller = new SessionMonitorController();
        var observedIndices = new ArrayList<Integer>();
        controller.activeExerciseIndexProperty().addListener((observable, old, index) ->
                observedIndices.add(index.intValue()));
        assertFalse(controller.skipActiveExercise());

        var first = exercise("Squat", 6);
        var second = exercise("Step-up", 4);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.ATHLETIC);
        protocol.addExercise(first);
        protocol.addExercise(second);
        controller.startProtocolSession(protocol);

        assertTrue(controller.skipActiveExercise());
        assertEquals(SessionStatus.RUNNING, controller.sessionStateProperty().get());
        assertSame(second, controller.getCurrentSession().getActiveExercise());
        assertTrue(controller.getCurrentSession().hasActiveRepetitionGoal());

        assertTrue(controller.skipActiveExercise());
        assertEquals(SessionStatus.COMPLETED, controller.sessionStateProperty().get());
        assertEquals(List.of(0, 1, -1), observedIndices);
        assertFalse(controller.skipActiveExercise());
    }

    @Test
    void rejectsProtocolsWithoutExercisesOrAssignedProfile() {
        var controller = new SessionMonitorController();
        var noProfile = new TherapyProtocol("Missing profile");
        noProfile.addExercise(exercise("Squat", 6));
        var empty = new TherapyProtocol("Empty protocol", ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> controller.startProtocolSession(noProfile));
        assertThrows(IllegalStateException.class, () -> controller.startProtocolSession(empty));
        assertNull(controller.getCurrentSession());
    }

    @Test
    void startsProtocolWithItsProfileAndFirstExercise() {
        var controller = new SessionMonitorController();
        var first = exercise("Squat", 6);
        var second = exercise("Step-up", 4);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var running = controller.startProtocolSession(protocol);
        assertSame(running, controller.getCurrentSession());
        assertSame(protocol, running.getPreparedProtocol());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, running.getProfileType());
        assertEquals(List.of(first, second), running.getPreparedExercises());
        assertSame(protocol.getExercises(), running.getPreparedExercises());
        assertSame(first, running.getActiveExercise());
        assertEquals(SessionStatus.RUNNING, controller.sessionStateProperty().get());
    }

    @Test
    void protocolTelemetryFollowsTheStartedSession() {
        var controller = new SessionMonitorController();
        var first = exercise("Squat", 6);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(first);
        var session = controller.startProtocolSession(protocol);

        assertSame(session.getLatestSample(), controller.telemetrySampleProperty().get());
        var sample = session.tickElapsed(3);
        assertEquals(3, sample.getElapsedSeconds());
        assertSame(session.getLatestSample(), sample);
        assertSame(sample, controller.telemetrySampleProperty().get());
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
