package ui.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;
import org.junit.jupiter.api.Test;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionSetup.Mode;
import ui.session.SessionState.Action;

class SessionStateActionsTest {

    @Test
    void observesStateChangesAndUsesAFreshRunAfterReset() {
        var session = new SessionStateHarness();
        var observed = new ArrayList<Class<? extends SessionState>>();
        var state = session.sessionStateProperty();
        var idle = assertInstanceOf(IdleState.class, state.get());
        assertTrue(state.get().visibleActions().isEmpty());
        state.addListener((observable, old, current) -> observed.add(current.getClass()));

        var selectedExercise = exercise("Squat", 6);
        session.startExerciseSession(selectedExercise, ClinicalProfileType.ATHLETIC);
        var running = assertInstanceOf(RunningState.class, state.get());
        assertEquals(Set.of(Action.PAUSE, Action.SKIP, Action.END, Action.DONE), running.visibleActions());
        assertFalse(session.perform(Action.START));
        assertTrue(session.perform(Action.PAUSE));
        assertEquals(Set.of(Action.RESUME, Action.END, Action.DONE), state.get().visibleActions());
        assertFalse(state.get().isActionEnabled(Action.DONE));
        assertFalse(session.perform(Action.DONE));
        assertFalse(session.perform(Action.START));
        assertTrue(session.perform(Action.RESUME));
        assertSame(running, state.get());
        assertTrue(session.perform(Action.DONE));
        assertEquals(Set.of(Action.NEW_SESSION), state.get().visibleActions());
        assertFalse(session.perform(Action.START));
        assertTrue(session.perform(Action.NEW_SESSION));
        assertSame(idle, state.get());
        assertSame(selectedExercise, idle.setup().exerciseProperty().get());
        assertTrue(idle.setup().canStart().get());
        assertNull(state.get().run());
        session.startExerciseSession(exercise("Step-up", 6), ClinicalProfileType.ATHLETIC);
        assertFalse(running == state.get());
        assertTrue(session.perform(Action.END));

        assertEquals(List.of(RunningState.class, PausedState.class, RunningState.class,
                FinishedState.class, IdleState.class, RunningState.class, FinishedState.class), observed);
    }

    @Test
    void startsTheSelectedExerciseForTheChosenProfile() {
        var session = new SessionStateHarness();
        var exercise = exercise("Squat", 6);

        session.startExerciseSession(exercise, ClinicalProfileType.CARDIAC_REHAB);
        var running = assertInstanceOf(RunningState.class, session.sessionStateProperty().get());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, running.profile());
        assertSame(exercise, progress(session).exercise());
    }

    @Test
    void requiresExerciseAndProfileBeforeStart() {
        var session = new SessionStateHarness();

        assertThrows(IllegalStateException.class,
                () -> session.startExerciseSession(null, ClinicalProfileType.ATHLETIC));
        assertThrows(IllegalStateException.class, () -> session.startExerciseSession(exercise("Squat", 6), null));
        assertNull(session.sessionStateProperty().get().run());
    }

    @Test
    void observesTelemetryFromTheCurrentSession() {
        var session = new SessionStateHarness();
        var observedSamples = new ArrayList<TelemetrySample>();
        session.telemetrySampleProperty().addListener((observable, old, sample) -> observedSamples.add(sample));
        assertNull(session.telemetrySampleProperty().get());

        session.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        var initialSample = session.telemetrySampleProperty().get();

        var sample = session.tick();
        assertEquals(1, sample.getElapsedSeconds());
        assertSame(sample, session.telemetrySampleProperty().get());
        var nextSample = session.tick();
        assertEquals(List.of(initialSample, sample, nextSample), observedSamples);
        assertTrue(session.perform(Action.END));
        assertTrue(session.perform(Action.NEW_SESSION));
        assertNull(session.telemetrySampleProperty().get());
        assertThrows(IllegalStateException.class, () -> session.tick());
        assertNull(session.telemetrySampleProperty().get());
    }

    @Test
    void pausesTheActiveSessionAndStopsFurtherTelemetry() {
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        session.advanceSeconds(3);

        assertTrue(session.perform(Action.PAUSE));

        assertInstanceOf(PausedState.class, session.sessionStateProperty().get());
        assertThrows(IllegalStateException.class, () -> session.tick());
        assertEquals(3, progress(session).elapsedSeconds());
    }

    @Test
    void forwardsEndRequestForPausedSession() {
        var session = new SessionStateHarness();
        assertFalse(session.perform(Action.END));

        session.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(session.perform(Action.PAUSE));

        assertTrue(session.perform(Action.END));

        assertEquals("Ended", assertInstanceOf(FinishedState.class, session.sessionStateProperty().get()).statusText());
        assertFalse(session.perform(Action.END));
    }

    @Test
    void resetsCompletedSessionAndAllowsStartingAnother() {
        var session = new SessionStateHarness();
        assertFalse(session.perform(Action.NEW_SESSION));

        session.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(session.perform(Action.SKIP));

        assertTrue(session.perform(Action.NEW_SESSION));
        assertNull(session.sessionStateProperty().get().run());

        var nextExercise = exercise("Step-up", 4);
        session.startExerciseSession(nextExercise, ClinicalProfileType.ATHLETIC);
        assertSame(nextExercise, progress(session).exercise());
        assertInstanceOf(RunningState.class, session.sessionStateProperty().get());
    }

    @Test
    void resetsEndedSession() {
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise("Squat", 6), ClinicalProfileType.ATHLETIC);
        assertTrue(session.perform(Action.END));

        assertTrue(session.perform(Action.NEW_SESSION));
        assertNull(session.sessionStateProperty().get().run());
    }

    @Test
    void resumesOnlyAPausedRepetitionSessionAndAllowsCompletion() {
        var session = new SessionStateHarness();
        assertFalse(session.perform(Action.RESUME));

        var exercise = exercise("Squat", 6);
        session.startExerciseSession(exercise, ClinicalProfileType.ATHLETIC);
        assertFalse(session.perform(Action.RESUME));
        assertTrue(session.perform(Action.PAUSE));

        assertTrue(session.perform(Action.RESUME));

        assertInstanceOf(RunningState.class, session.sessionStateProperty().get());
        assertSame(exercise, progress(session).exercise());
        assertTrue(progress(session).repetitionGoal());
        assertTrue(session.perform(Action.SKIP));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, session.sessionStateProperty().get()).statusText());
    }

    @Test
    void forwardsSkipRequestsAndCompletesAfterSkippingTheLastExercise() {
        var session = new SessionStateHarness();
        var observedIndices = new ArrayList<Integer>();
        session.exerciseProgressProperty().addListener((observable, old, current) -> {
            if (old.index() != current.index()) {
                observedIndices.add(current.index());
            }
        });
        assertFalse(session.perform(Action.SKIP));

        var first = exercise("Squat", 6);
        var second = exercise("Step-up", 4);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.ATHLETIC);
        protocol.addExercise(first);
        protocol.addExercise(second);
        session.startProtocolSession(protocol);
        var running = assertInstanceOf(RunningState.class, session.sessionStateProperty().get());

        assertTrue(session.perform(Action.SKIP));
        assertSame(running, session.sessionStateProperty().get());
        assertSame(second, progress(session).exercise());
        assertTrue(progress(session).repetitionGoal());

        assertTrue(session.perform(Action.SKIP));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, session.sessionStateProperty().get()).statusText());
        assertEquals(List.of(0, 1, -1), observedIndices);
        assertFalse(session.perform(Action.SKIP));
    }

    @Test
    void rejectsProtocolsWithoutExercisesOrAssignedProfile() {
        var session = new SessionStateHarness();
        var noProfile = new TherapyProtocol("Missing profile");
        noProfile.addExercise(exercise("Squat", 6));
        var empty = new TherapyProtocol("Empty protocol", ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> session.startProtocolSession(noProfile));
        assertThrows(IllegalStateException.class, () -> session.startProtocolSession(empty));
        assertNull(session.sessionStateProperty().get().run());
    }

    @Test
    void idleSetupTracksTheSelectedProtocolsExercisesAndProfile() {
        var session = new SessionStateHarness();
        var idle = assertInstanceOf(IdleState.class, session.sessionStateProperty().get());
        var setup = idle.setup();
        var protocol = new TherapyProtocol("Lower limb");
        setup.modeProperty().set(Mode.PROTOCOL);
        setup.protocolProperty().set(protocol);
        assertSame(protocol.getExercises(), setup.selectedExercisesProperty().get());
        assertFalse(setup.canStart().get());
        assertFalse(idle.isActionEnabled(Action.START));
        assertThrows(IllegalStateException.class, () -> session.perform(Action.START));
        assertSame(idle, session.sessionStateProperty().get());

        protocol.setTargetProfile(ClinicalProfileType.ATHLETIC);
        assertFalse(setup.canStart().get());
        var selectedExercise = exercise("Squat", 6);
        protocol.addExercise(selectedExercise);
        assertTrue(setup.canStart().get());
        assertEquals(Set.of(Action.START), idle.visibleActions());
        assertTrue(idle.isActionEnabled(Action.START));
        assertTrue(session.perform(Action.START));
        var run = assertInstanceOf(RunningState.class, session.sessionStateProperty().get());
        assertSame(protocol, run.protocol());
        assertNotSame(protocol.getExercises(), run.exercises());
        assertSame(selectedExercise, run.exerciseProgressProperty().get().exercise());
    }

    @Test
    void startsProtocolWithItsProfileAndFirstExercise() {
        var session = new SessionStateHarness();
        var first = exercise("Squat", 6);
        var second = exercise("Step-up", 4);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(first);
        protocol.addExercise(second);
        session.startProtocolSession(protocol);
        var running = assertInstanceOf(RunningState.class, session.sessionStateProperty().get());
        assertSame(protocol, running.protocol());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, running.profile());
        assertEquals(List.of(first, second), running.exercises());
        assertNotSame(protocol.getExercises(), running.exercises());
        assertSame(first, progress(session).exercise());
    }

    @Test
    void protocolTelemetryFollowsTheStartedSession() {
        var session = new SessionStateHarness();
        var first = exercise("Squat", 6);
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(first);
        session.startProtocolSession(protocol);

        assertEquals(0, session.telemetrySampleProperty().get().getElapsedSeconds());
        var sample = session.advanceSeconds(3);
        assertEquals(3, sample.getElapsedSeconds());
        assertSame(sample, session.telemetrySampleProperty().get());
    }

    private static ExerciseProgress progress(SessionStateHarness session) {
        return session.exerciseProgressProperty().get();
    }

    private static RehabilitationExercise exercise(String name, int intensity) {
        var exercise = new RehabilitationExercise(
                name,
                AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 10)
        );
        exercise.setTargetIntensity(intensity);
        exercise.setMaxSafeHeartRateBpm(220);
        return exercise;
    }
}
