package ui.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Organization.TherapyModule;
import Session.TelemetrySource;
import java.util.ArrayList;
import java.util.List;
import medsim.ClinicalProfileType;
import medsim.PatientTelemetrySimulator;
import medsim.TelemetrySample;
import org.junit.jupiter.api.Test;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

class SessionStateTest {
    private static final ClinicalProfileType PROFILE = ClinicalProfileType.PULMONARY_COPD;
    private static final long SEED = 42L;

    @Test
    void heartRateBelowLimitDoesNotTriggerSafetyPause() {
        var session = startWithHeartRateSample(99);

        session.tick();

        assertInstanceOf(RunningState.class, state(session));
        assertEquals(1, progress(session).elapsedSeconds());
    }

    @Test
    void heartRateEqualToLimitDoesNotTriggerSafetyPause() {
        var session = startWithHeartRateSample(100);

        session.tick();

        assertInstanceOf(RunningState.class, state(session));
        assertEquals(1, progress(session).elapsedSeconds());
    }

    @Test
    void heartRateAboveLimitTriggersSafetyPauseBeforeExerciseAdvances() {
        var session = startWithHeartRateSample(101);

        var sample = session.tick();

        var paused = assertInstanceOf(SafetyPausedState.class, state(session));
        assertEquals("Safety paused: heart rate exceeded the active exercise limit", paused.statusText());
        var alert = SafetyAlertPresentation.forState(paused);
        assertTrue(alert.visible());
        assertEquals("Safety pause", alert.title());
        assertEquals("Session paused because the heart rate exceeded the active exercise's safe limit. "
                        + "Clinician confirmation is required before resuming.",
                alert.message());
        assertEquals(0, progress(session).elapsedSeconds());
        assertSame(sample, session.telemetrySampleProperty().get());
    }

    @Test
    void painBelowCriticalLimitDoesNotTriggerSafetyPause() {
        var session = startWithPainScoreSample(6);

        session.tick();

        assertInstanceOf(RunningState.class, state(session));
        assertEquals(1, progress(session).elapsedSeconds());
    }

    @Test
    void painEqualToCriticalLimitDoesNotTriggerSafetyPause() {
        var session = startWithPainScoreSample(7);

        session.tick();

        assertInstanceOf(RunningState.class, state(session));
        assertEquals(1, progress(session).elapsedSeconds());
    }

    @Test
    void painAboveCriticalLimitTriggersSafetyPauseBeforeExerciseAdvances() {
        var session = startWithPainScoreSample(8);

        var sample = session.tick();

        var paused = assertInstanceOf(SafetyPausedState.class, state(session));
        assertEquals("Safety paused: pain score exceeded the critical limit", paused.statusText());
        var alert = SafetyAlertPresentation.forState(paused);
        assertTrue(alert.visible());
        assertEquals("Safety pause", alert.title());
        assertEquals("Session paused because the pain score exceeded the critical limit (7/10). "
                        + "Clinician confirmation is required before resuming.",
                alert.message());
        assertEquals(0, progress(session).elapsedSeconds());
        assertSame(sample, session.telemetrySampleProperty().get());
    }

    @Test
    void safetyResumeRequiresExplicitClinicianConfirmation() {
        var session = startWithPainScoreSample(8);
        session.tick();
        var paused = assertInstanceOf(SafetyPausedState.class, state(session));

        assertFalse(session.perform(Action.RESUME));
        assertSame(paused, state(session));
        assertSame(paused, paused.confirmSafetyResume(null));
        assertSame(paused, paused.confirmSafetyResume(Boolean.FALSE));
        assertTrue(paused.alertText().contains("Clinician confirmation is required before resuming."));
        assertInstanceOf(RunningState.class, paused.confirmSafetyResume(Boolean.TRUE));

        assertTrue(paused.visibleActions().contains(Action.CONFIRM_SAFETY_RESUME));
        assertTrue(paused.visibleActions().contains(Action.RESUME));
        assertTrue(paused.isActionEnabled(Action.CONFIRM_SAFETY_RESUME));
        assertFalse(paused.isActionEnabled(Action.RESUME));
        assertTrue(session.perform(Action.CONFIRM_SAFETY_RESUME));
        assertInstanceOf(RunningState.class, state(session));
    }

    @Test
    void safetyResumeConfirmationIsRejectedOutsideSafetyPauseAndAfterSessionEnds() {
        var normalPause = startSeededExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 60, 5));
        normalPause.perform(Action.PAUSE);
        SessionState pausedNormally = state(normalPause);
        assertSame(pausedNormally, pausedNormally.confirmSafetyResume(Boolean.TRUE));
        assertFalse(normalPause.perform(Action.CONFIRM_SAFETY_RESUME));

        var ended = startWithPainScoreSample(8);
        ended.tick();
        ended.end();
        SessionState endedState = state(ended);
        assertInstanceOf(FinishedState.class, endedState);
        assertSame(endedState, endedState.confirmSafetyResume(Boolean.TRUE));
        assertFalse(ended.perform(Action.CONFIRM_SAFETY_RESUME));

        var completed = startSeededExercise(exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5));
        completed.tick();
        SessionState completedState = state(completed);
        assertInstanceOf(FinishedState.class, completedState);
        assertSame(completedState, completedState.confirmSafetyResume(Boolean.TRUE));
        assertFalse(completed.perform(Action.CONFIRM_SAFETY_RESUME));
    }

    @Test
    void safetyAlertIsHiddenForNormalPauseAndAfterSafetyPauseIsEnded() {
        var normalPause = startSeededExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 60, 5));
        normalPause.perform(Action.PAUSE);
        var normalAlert = SafetyAlertPresentation.forState(state(normalPause));
        assertFalse(normalAlert.visible());
        assertEquals("", normalAlert.title());
        assertEquals("", normalAlert.message());

        var safetyPause = startWithPainScoreSample(8);
        safetyPause.tick();
        assertTrue(SafetyAlertPresentation.forState(state(safetyPause)).visible());
        assertTrue(safetyPause.end());

        var endedAlert = SafetyAlertPresentation.forState(state(safetyPause));
        assertFalse(endedAlert.visible());
        assertEquals("", endedAlert.title());
        assertEquals("", endedAlert.message());
    }

    @Test
    void invalidPainSampleTriggersSafetyPauseWithoutAdvancingExercise() {
        var session = startWithPainScoreSample(11);

        session.tick();

        var paused = assertInstanceOf(SafetyPausedState.class, state(session));
        assertEquals("Safety paused: the telemetry sample is invalid", paused.statusText());
        assertEquals(0, progress(session).elapsedSeconds());
    }

    @Test
    void exposesTheSimulatorsInitialSample() {
        var session = startSeededExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 60, 5));
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);

        assertSampleEquals(simulator.getCurrentSample(), session.telemetrySampleProperty().get());
    }

    @Test
    void advancesAndRetainsTelemetryUsingTheActiveExerciseIntensity() {
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 60, 8));
        protocol.addExercise(exercise("Step-up", ExerciseGoal.Type.DURATION, 60, 3));
        var session = startSeededProtocol(protocol);
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);

        var firstSample = session.tick();
        assertSampleEquals(simulator.step(1, 8, false), firstSample);
        assertSame(firstSample, session.telemetrySampleProperty().get());

        assertTrue(session.perform(Action.SKIP));
        var secondSample = session.tick();
        assertSampleEquals(simulator.step(1, 3, false), secondSample);
        assertSame(secondSample, session.telemetrySampleProperty().get());
    }

    @Test
    void startsInIdleAndMakesThePreparedExerciseActive() {
        var exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12));
        var session = new SessionStateHarness();

        assertFalse(state(session) instanceof RunningState);
        assertNull(progress(session).exercise());

        session.startExerciseSession(exercise, PROFILE);

        assertInstanceOf(RunningState.class, state(session));
        assertSame(exercise, progress(session).exercise());
    }

    @Test
    void cannotStartTheSameSessionTwice() {
        var exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 12));
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);

        assertThrows(IllegalStateException.class, () -> session.startExerciseSession(exercise, PROFILE));
    }

    @Test
    void pausePreservesTimedExerciseProgressAndPreventsFurtherTicks() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        session.advanceSeconds(7);
        int activeIndex = progress(session).index();

        assertTrue(session.perform(Action.PAUSE));

        assertInstanceOf(PausedState.class, state(session));
        assertSame(exercise, progress(session).exercise());
        assertEquals(activeIndex, progress(session).index());
        assertEquals(7, progress(session).elapsedSeconds());
        assertEquals(53, progress(session).remainingSeconds().orElseThrow());
        assertThrows(IllegalStateException.class, () -> session.tick());
        assertEquals(7, progress(session).elapsedSeconds());
    }

    @Test
    void pauseKeepsTheRepetitionExerciseAndPreventsAdvancing() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);

        assertTrue(session.perform(Action.PAUSE));

        assertTrue(progress(session).repetitionGoal());
        assertFalse(session.perform(Action.SKIP));
        assertSame(exercise, progress(session).exercise());
    }

    @Test
    void resumesTimedExerciseAndPreservesItsProgress() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        session.advanceSeconds(7);
        session.perform(Action.PAUSE);

        assertTrue(session.perform(Action.RESUME));

        assertInstanceOf(RunningState.class, state(session));
        assertSame(exercise, progress(session).exercise());
        assertEquals(7, progress(session).elapsedSeconds());
        assertEquals(53, progress(session).remainingSeconds().orElseThrow());
        session.tick();
        assertEquals(8, progress(session).elapsedSeconds());
        assertEquals(52, progress(session).remainingSeconds().orElseThrow());
    }

    @Test
    void resumesRepetitionExerciseAndAllowsCompletion() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        session.perform(Action.PAUSE);

        assertTrue(session.perform(Action.RESUME));

        assertInstanceOf(RunningState.class, state(session));
        assertSame(exercise, progress(session).exercise());
        assertTrue(progress(session).repetitionGoal());
        assertTrue(session.perform(Action.SKIP));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
    }

    @Test
    void cannotResumeAnIdleRunningOrCompletedSession() {
        var idle = new SessionStateHarness();
        assertFalse(idle.perform(Action.RESUME));
        assertInstanceOf(IdleState.class, state(idle));

        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 1, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        assertFalse(session.perform(Action.RESUME));
        session.tick();

        assertFalse(session.perform(Action.RESUME));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
    }

    @Test
    void skipsToTheNextExerciseAndResetsItsProgress() {
        var first = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10, 6);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        session.advanceSeconds(7);

        assertTrue(session.perform(Action.SKIP));

        assertInstanceOf(RunningState.class, state(session));
        assertSame(second, progress(session).exercise());
        assertEquals(1, progress(session).index());
        assertEquals(0, progress(session).elapsedSeconds());
        assertTrue(progress(session).repetitionGoal());
    }

    @Test
    void skipModuleAdvancesPastAllRemainingExercisesInActiveModule() {
        var completed = exercise("Completed warm-up", ExerciseGoal.Type.DURATION, 1, 5);
        var active = exercise("Active warm-up", ExerciseGoal.Type.DURATION, 60, 5);
        var remaining = exercise("Remaining warm-up", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var next = exercise("Next block", ExerciseGoal.Type.REPETITIONS, 8, 5);
        var protocol = new TherapyProtocol("Protocol", PROFILE);
        protocol.addExercise(completed);
        protocol.addExercise(active);
        protocol.addExercise(remaining);
        protocol.addExercise(next);
        protocol.groupExercises("Warm-up", List.of(active, remaining));
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        session.advanceSeconds(1);

        assertSame(active, progress(session).exercise());
        assertTrue(session.skipModule());

        assertInstanceOf(RunningState.class, state(session));
        assertSame(next, progress(session).exercise());
        assertEquals(3, progress(session).index());
        assertEquals(0, progress(session).elapsedSeconds());
        assertSame(completed, protocol.getExercises().get(0));
    }

    @Test
    void skipModuleActionIsUnavailableWhenActiveExerciseIsNotGrouped() {
        var first = exercise("Standalone", ExerciseGoal.Type.DURATION, 60, 5);
        var second = exercise("Second", ExerciseGoal.Type.REPETITIONS, 5, 5);
        var protocol = new TherapyProtocol("Protocol", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);

        assertFalse(session.skipModule());
        assertSame(first, progress(session).exercise());
        assertEquals(0, progress(session).index());
    }

    @Test
    void skippingLastModuleCompletesSequentialProtocol() {
        var first = exercise("Module first", ExerciseGoal.Type.DURATION, 60, 5);
        var second = exercise("Module second", ExerciseGoal.Type.REPETITIONS, 8, 5);
        var protocol = new TherapyProtocol("Protocol", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.groupExercises("Final module", List.of(first, second));
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);

        assertTrue(session.skipModule());

        var finished = assertInstanceOf(FinishedState.class, state(session));
        assertEquals("Completed", finished.statusText());
        assertEquals(-1, progress(session).index());
    }

    @Test
    void skipModuleIsRejectedWhenSessionIsPausedOrFinished() {
        var first = exercise("Module first", ExerciseGoal.Type.DURATION, 60, 5);
        var second = exercise("Module second", ExerciseGoal.Type.REPETITIONS, 8, 5);
        var protocol = new TherapyProtocol("Protocol", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.groupExercises("Module", List.of(first, second));
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        var originalProgress = progress(session);

        assertTrue(session.pause());
        var paused = assertInstanceOf(PausedState.class, state(session));
        assertFalse(paused.visibleActions().contains(Action.SKIP_MODULE));
        assertFalse(session.skipModule());
        assertSame(originalProgress, progress(session));

        assertTrue(session.end());
        var finished = assertInstanceOf(FinishedState.class, state(session));
        assertFalse(finished.visibleActions().contains(Action.SKIP_MODULE));
        assertFalse(session.skipModule());
        assertSame(originalProgress, progress(session));
    }

    @Test
    void skipModuleIsRejectedDuringSafetyPauseWithoutChangingProgress() {
        var first = new RehabilitationExercise("Module first", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 60), 5, 100);
        var second = new RehabilitationExercise("Module second", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 8), 5, 100);
        var protocol = new TherapyProtocol("Protocol", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.groupExercises("Module", List.of(first, second));
        var session = new SessionStateHarness();
        TelemetrySample initialSample = telemetrySample(0, 70);
        session.startRun(PROFILE, protocol, protocol.getExercises(), new TelemetrySource() {
            @Override
            public TelemetrySample getCurrentSample() {
                return initialSample;
            }

            @Override
            public TelemetrySample step(int deltaSeconds, int exerciseIntensity, boolean isResting) {
                return new TelemetrySample(deltaSeconds, 220, 98.0, 1.0, 0);
            }
        });
        session.tick();
        var safetyPaused = assertInstanceOf(SafetyPausedState.class, state(session));
        var originalProgress = progress(session);

        assertFalse(safetyPaused.visibleActions().contains(Action.SKIP_MODULE));
        assertFalse(session.skipModule());
        assertSame(safetyPaused, state(session));
        assertSame(originalProgress, progress(session));
        assertSame(first, progress(session).exercise());
    }

    @Test
    void addsExerciseAfterExistingUpcomingItemsWithoutChangingCompletedOrActiveExercises() {
        var completed = exercise("Completed squat", ExerciseGoal.Type.DURATION, 1, 5);
        var active = exercise("Active step-up", ExerciseGoal.Type.DURATION, 60, 6);
        var alreadyUpcoming = exercise("Planned lunge", ExerciseGoal.Type.REPETITIONS, 10, 4);
        var added = exercise("Added stretch", ExerciseGoal.Type.DURATION, 30, 2);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(completed);
        protocol.addExercise(active);
        protocol.addExercise(alreadyUpcoming);
        var session = startSeededProtocol(protocol);
        session.tick();
        session.advanceSeconds(8);
        var run = assertInstanceOf(RunningState.class, state(session));
        var activeProgress = progress(session);

        var controller = new SessionMonitorController(session.sessionStateProperty());
        assertTrue(controller.addUpcomingExercise(added).successful());

        assertEquals(List.of(completed, active, alreadyUpcoming, added), run.exercises());
        assertEquals(List.of(completed, active, alreadyUpcoming, added), protocol.getExercises());
        assertSame(activeProgress, progress(session));
        assertSame(active, progress(session).exercise());
        assertEquals(1, progress(session).index());
        assertEquals(8, progress(session).elapsedSeconds());

        assertTrue(session.perform(Action.SKIP));
        assertSame(alreadyUpcoming, progress(session).exercise());
        assertTrue(session.perform(Action.SKIP));
        assertSame(added, progress(session).exercise());
        assertTrue(session.perform(Action.END));
        assertEquals(List.of(completed, active, alreadyUpcoming, added), protocol.getExercises());
    }

    @Test
    void addsToTheProtocolWhilePausedOrFinishedAndRequiresAProtocol() {
        var active = exercise("Active squat", ExerciseGoal.Type.DURATION, 60, 5);
        var alreadyUpcoming = exercise("Planned step-up", ExerciseGoal.Type.REPETITIONS, 10, 4);
        var added = exercise("Added lunge", ExerciseGoal.Type.DURATION, 30, 3);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(active);
        protocol.addExercise(alreadyUpcoming);
        var session = startSeededProtocol(protocol);
        session.advanceSeconds(9);
        assertTrue(session.perform(Action.PAUSE));
        var paused = assertInstanceOf(PausedState.class, state(session));
        var activeProgress = progress(session);

        assertTrue(paused.canAddUpcomingExercise());
        var controller = new SessionMonitorController(session.sessionStateProperty());
        assertTrue(controller.addUpcomingExercise(added).successful());
        assertSame(activeProgress, progress(session));
        assertEquals(9, progress(session).elapsedSeconds());
        assertEquals(List.of(active, alreadyUpcoming, added), paused.run().exercises());

        assertFalse(new IdleState().canAddUpcomingExercise());
        var idle = new SessionStateHarness();
        assertFalse(new SessionMonitorController(idle.sessionStateProperty()).addUpcomingExercise(added).successful());

        var single = startSeededExercise(exercise("Single squat", ExerciseGoal.Type.DURATION, 60, 5));
        var singleRun = assertInstanceOf(RunningState.class, state(single));
        assertFalse(singleRun.canAddUpcomingExercise());
        assertFalse(new SessionMonitorController(single.sessionStateProperty()).addUpcomingExercise(added).successful());

        assertTrue(session.perform(Action.END));
        var finished = assertInstanceOf(FinishedState.class, state(session));
        assertFalse(finished.canAddUpcomingExercise());
        assertTrue(controller.addUpcomingExercise(added).successful());
        assertEquals(List.of(active, alreadyUpcoming, added, added), protocol.getExercises());
    }

    @Test
    void definesValidRemovalRequestsByZeroBasedFuturePositionAndExerciseIdentity() {
        var completed = exercise("Completed squat", ExerciseGoal.Type.DURATION, 1, 5);
        var active = exercise("Active step-up", ExerciseGoal.Type.DURATION, 60, 6);
        var upcoming = exercise("Planned lunge", ExerciseGoal.Type.REPETITIONS, 10, 4);
        var laterUpcoming = exercise("Planned stretch", ExerciseGoal.Type.DURATION, 30, 2);
        var wrongExercise = exercise("Different item", ExerciseGoal.Type.DURATION, 20, 3);
        var protocol = new TherapyProtocol("Lower limb", PROFILE);
        protocol.addExercise(completed);
        protocol.addExercise(active);
        protocol.addExercise(upcoming);
        protocol.addExercise(laterUpcoming);
        var session = startSeededProtocol(protocol);
        session.tick();
        session.advanceSeconds(7);
        var running = assertInstanceOf(RunningState.class, state(session));
        var originalPlan = List.copyOf(running.exercises());
        var originalProgress = progress(session);

        assertTrue(running.canRemoveUpcomingExercise(2, upcoming));
        assertFalse(running.canRemoveUpcomingExercise(0, completed));
        assertFalse(running.canRemoveUpcomingExercise(1, active));
        assertFalse(running.canRemoveUpcomingExercise(-1, upcoming));
        assertFalse(running.canRemoveUpcomingExercise(4, upcoming));
        assertFalse(running.canRemoveUpcomingExercise(2, null));
        assertFalse(running.canRemoveUpcomingExercise(2, wrongExercise));
        assertEquals(originalPlan, running.exercises());
        assertSame(originalProgress, progress(session));

        assertTrue(session.perform(Action.PAUSE));
        var paused = assertInstanceOf(PausedState.class, state(session));
        assertTrue(paused.canRemoveUpcomingExercise(2, upcoming));
        assertFalse(paused.canRemoveUpcomingExercise(1, active));
        assertSame(originalProgress, progress(session));
        assertTrue(session.perform(Action.END));
        var ended = assertInstanceOf(FinishedState.class, state(session));
        assertFalse(ended.canRemoveUpcomingExercise(2, upcoming));

        var idle = new IdleState();
        assertFalse(idle.canRemoveUpcomingExercise(0, upcoming));

        var single = startSeededExercise(exercise("Single squat", ExerciseGoal.Type.DURATION, 60, 5));
        var singleRun = assertInstanceOf(RunningState.class, state(single));
        assertFalse(singleRun.canRemoveUpcomingExercise(1, upcoming));

        var completedSession = startSeededExercise(
                exercise("Short squat", ExerciseGoal.Type.REPETITIONS, 1, 5));
        assertTrue(completedSession.perform(Action.SKIP));
        var completedState = assertInstanceOf(FinishedState.class, state(completedSession));
        assertFalse(completedState.canRemoveUpcomingExercise(1, upcoming));
    }

    @Test
    void skippingTheLastExerciseCompletesTheSession() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        assertTrue(session.perform(Action.SKIP));

        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertNull(progress(session).exercise());
        assertEquals(-1, progress(session).index());
        assertFalse(progress(session).repetitionGoal());
    }

    @Test
    void cannotSkipWhenSessionIsIdlePausedOrCompleted() {
        var idle = new SessionStateHarness();
        assertFalse(idle.perform(Action.SKIP));

        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var paused = new SessionStateHarness();
        paused.startExerciseSession(exercise, PROFILE);
        assertTrue(paused.perform(Action.PAUSE));
        assertFalse(paused.perform(Action.SKIP));

        var completed = new SessionStateHarness();
        completed.startExerciseSession(exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5), PROFILE);
        completed.tick();
        assertFalse(completed.perform(Action.SKIP));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(completed)).statusText());
    }

    @Test
    void endsRunningSessionAndKeepsProgressUntilReset() {
        var exercise = exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        session.advanceSeconds(7);

        assertTrue(session.perform(Action.END));

        assertEquals("Ended", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertFalse(state(session) instanceof RunningState);
        assertFalse(state(session) instanceof PausedState);
        assertSame(exercise, progress(session).exercise());
        assertEquals(0, progress(session).index());
        assertEquals(7, progress(session).elapsedSeconds());
        assertEquals(53, progress(session).remainingSeconds().orElseThrow());
        assertThrows(IllegalStateException.class, () -> session.tick());
        assertFalse(session.perform(Action.RESUME));
        assertFalse(session.perform(Action.SKIP));
        assertFalse(session.perform(Action.END));
    }

    @Test
    void endsPausedRepetitionSessionAndKeepsItsExerciseUntilReset() {
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        assertTrue(session.perform(Action.PAUSE));

        assertTrue(session.perform(Action.END));

        assertEquals("Ended", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertSame(exercise, progress(session).exercise());
        assertTrue(progress(session).repetitionGoal());
        assertFalse(session.perform(Action.SKIP));
    }

    @Test
    void cannotEndIdleOrCompletedSession() {
        var idle = new SessionStateHarness();
        assertFalse(idle.perform(Action.END));
        assertInstanceOf(IdleState.class, state(idle));

        var completed = new SessionStateHarness();
        completed.startExerciseSession(exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5), PROFILE);
        completed.tick();

        assertFalse(completed.perform(Action.END));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(completed)).statusText());
    }

    @Test
    void resetsCompletedSessionToIdleAndCanStartItAgain() {
        var exercise = exercise("Short squat", ExerciseGoal.Type.DURATION, 1, 5);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        session.tick();
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());

        assertTrue(session.perform(Action.NEW_SESSION));

        assertInstanceOf(IdleState.class, state(session));
        assertNull(progress(session).exercise());
        assertEquals(-1, progress(session).index());
        assertEquals(0, progress(session).elapsedSeconds());
        assertTrue(progress(session).remainingSeconds().isEmpty());
        session.startExerciseSession(exercise, PROFILE);
        assertInstanceOf(RunningState.class, state(session));
        assertSame(exercise, progress(session).exercise());
    }

    @Test
    void resetsEndedSessionToIdle() {
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise("Timed squat", ExerciseGoal.Type.DURATION, 60, 5), PROFILE);
        session.advanceSeconds(7);
        session.perform(Action.END);

        assertTrue(session.perform(Action.NEW_SESSION));

        assertInstanceOf(IdleState.class, state(session));
        assertNull(progress(session).exercise());
        assertEquals(-1, progress(session).index());
        assertEquals(0, progress(session).elapsedSeconds());
    }

    @Test
    void cannotResetIdleOrActiveSession() {
        var idle = new SessionStateHarness();
        assertFalse(idle.perform(Action.NEW_SESSION));

        var running = new SessionStateHarness();
        running.startExerciseSession(exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10, 5), PROFILE);
        assertFalse(running.perform(Action.NEW_SESSION));
        assertTrue(running.perform(Action.PAUSE));
        assertFalse(running.perform(Action.NEW_SESSION));
        assertInstanceOf(PausedState.class, state(running));
    }

    @Test
    void cannotPauseAnIdleSession() {
        var session = new SessionStateHarness();

        assertFalse(session.perform(Action.PAUSE));
        assertInstanceOf(IdleState.class, state(session));
    }

    @Test
    void completesSingleTimedExerciseExactlyAtItsTarget() {
        var exercise = exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);

        assertEquals(0, progress(session).index());
        assertEquals(5, progress(session).remainingSeconds().orElseThrow());
        session.advanceSeconds(4);
        assertInstanceOf(RunningState.class, state(session));
        assertEquals(4, progress(session).elapsedSeconds());
        assertEquals(1, progress(session).remainingSeconds().orElseThrow());
        assertSame(exercise, progress(session).exercise());

        var finalSample = session.tick();
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertNull(progress(session).exercise());
        assertEquals(-1, progress(session).index());
        assertTrue(progress(session).remainingSeconds().isEmpty());
        assertEquals(5, progress(session).elapsedSeconds());
        assertEquals(5, finalSample.getElapsedSeconds());
        assertThrows(IllegalStateException.class, () -> session.tick());
        assertSame(finalSample, session.telemetrySampleProperty().get());
    }

    @Test
    void advancesTelemetryOneSecondAtATimeUntilTheTimedGoal() {
        var session = startSeededExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4));
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);

        for (int second = 1; second <= 5; second++) {
            var sample = session.tick();
            assertSampleEquals(simulator.step(1, 4, false), sample);
            assertEquals(second, sample.getElapsedSeconds());
        }
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertEquals(5, progress(session).elapsedSeconds());
    }

    @Test
    void advancesToTheNextProtocolExerciseAndCompletesAfterTheLast() {
        var first = exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4);
        var second = exercise("Step-up", ExerciseGoal.Type.DURATION, 3, 6);
        var protocol = new TherapyProtocol("Warm-up", PROFILE);
        protocol.addExercise(first);
        protocol.addExercise(second);
        var session = startSeededProtocol(protocol);
        var simulator = new PatientTelemetrySimulator(PROFILE, SEED);
        var observedExerciseIndices = new ArrayList<Integer>();
        session.telemetrySampleProperty().addListener((observable, old, sample) ->
                observedExerciseIndices.add(progress(session).index()));

        for (int tick = 0; tick < 5; tick++) {
            assertSampleEquals(simulator.step(1, 4, false), session.tick());
        }
        assertInstanceOf(RunningState.class, state(session));
        assertSame(second, progress(session).exercise());
        assertEquals(0, progress(session).elapsedSeconds());

        for (int tick = 0; tick < 2; tick++) {
            assertSampleEquals(simulator.step(1, 6, false), session.tick());
        }
        assertInstanceOf(RunningState.class, state(session));
        assertEquals(2, progress(session).elapsedSeconds());
        assertSampleEquals(simulator.step(1, 6, false), session.tick());
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertNull(progress(session).exercise());
        assertEquals(8, session.telemetrySampleProperty().get().getElapsedSeconds());
        assertEquals(List.of(0, 0, 0, 0, 0, 1, 1, 1), observedExerciseIndices);
    }

    @Test
    void resetsElapsedTimeForRepeatedOccurrencesOfTheSameExercise() {
        var exercise = exercise("Squat", ExerciseGoal.Type.DURATION, 2, 4);
        var protocol = new TherapyProtocol("Circuit", PROFILE);
        protocol.addExercise(exercise);
        protocol.addExercise(exercise);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);

        session.advanceSeconds(2);
        assertInstanceOf(RunningState.class, state(session));
        assertSame(exercise, progress(session).exercise());
        assertEquals(1, progress(session).index());
        assertEquals(0, progress(session).elapsedSeconds());

        session.advanceSeconds(2);
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertEquals(4, session.telemetrySampleProperty().get().getElapsedSeconds());
    }

    @Test
    void elapsedTimeAloneDoesNotAdvanceARepetitionExercise() {
        var counted = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 3, 6);
        var protocol = new TherapyProtocol("Mixed", PROFILE);
        protocol.addExercise(exercise("Squat", ExerciseGoal.Type.DURATION, 2, 4));
        protocol.addExercise(counted);
        protocol.addExercise(exercise("Cool-down", ExerciseGoal.Type.DURATION, 2, 2));
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);

        session.advanceSeconds(2);
        session.advanceSeconds(10);

        assertInstanceOf(RunningState.class, state(session));
        assertSame(counted, progress(session).exercise());
        assertEquals(10, progress(session).elapsedSeconds());
        assertTrue(progress(session).remainingSeconds().isEmpty());
        assertTrue(progress(session).repetitionGoal());
    }

    @Test
    void completingARepetitionExerciseKeepsItsLatestSample() {
        var exercise = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 3, 6);
        var session = new SessionStateHarness();
        session.startExerciseSession(exercise, PROFILE);
        assertTrue(progress(session).repetitionGoal());

        var sample = session.advanceSeconds(10);
        assertInstanceOf(RunningState.class, state(session));
        assertSame(exercise, progress(session).exercise());

        assertTrue(session.perform(Action.DONE));
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
        assertNull(progress(session).exercise());
        assertFalse(progress(session).repetitionGoal());
        assertSame(sample, session.telemetrySampleProperty().get());
    }

    @Test
    void advancesThroughRepeatedOccurrencesToATimedExercise() {
        var counted = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 2, 6);
        var timed = exercise("Cool-down", ExerciseGoal.Type.DURATION, 3, 2);
        var protocol = new TherapyProtocol("Mixed", PROFILE);
        protocol.addExercise(counted);
        protocol.addExercise(counted);
        protocol.addExercise(timed);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);

        assertTrue(session.perform(Action.SKIP));
        assertSame(counted, progress(session).exercise());
        assertEquals(1, progress(session).index());
        assertTrue(progress(session).repetitionGoal());
        assertTrue(session.perform(Action.SKIP));
        assertSame(timed, progress(session).exercise());
        assertEquals(0, progress(session).elapsedSeconds());
        assertEquals(3, progress(session).remainingSeconds().orElseThrow());
        assertFalse(progress(session).repetitionGoal());
        assertFalse(session.perform(Action.DONE));

        session.advanceSeconds(3);
        assertEquals("Completed", assertInstanceOf(FinishedState.class, state(session)).statusText());
    }

    @Test
    void idleAndTimedExercisesHaveNoActiveRepetitionGoal() {
        var session = new SessionStateHarness();
        assertFalse(progress(session).repetitionGoal());
        session.startExerciseSession(exercise("Squat", ExerciseGoal.Type.DURATION, 5, 4), PROFILE);
        session.tick();

        assertEquals(4, progress(session).remainingSeconds().orElseThrow());
        assertFalse(progress(session).repetitionGoal());
    }

    private static SessionStateHarness startSeededExercise(RehabilitationExercise exercise) {
        var session = new SessionStateHarness();
        session.startSeededRun(PROFILE, null, List.of(exercise), SEED);
        return session;
    }

    private static SessionStateHarness startWithHeartRateSample(double heartRateBpm) {
        var exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 60), 100);
        TelemetrySample initialSample = telemetrySample(0, 70);
        TelemetrySource source = new TelemetrySource() {
            @Override
            public TelemetrySample getCurrentSample() {
                return initialSample;
            }

            @Override
            public TelemetrySample step(int deltaSeconds, int exerciseIntensity, boolean isResting) {
                return telemetrySample(deltaSeconds, heartRateBpm);
            }
        };
        var session = new SessionStateHarness();
        session.startRun(PROFILE, null, List.of(exercise), source);
        return session;
    }

    private static SessionStateHarness startWithPainScoreSample(int painScore) {
        var exercise = new RehabilitationExercise(
                "Squat", AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, 60), 100);
        TelemetrySample initialSample = telemetrySample(0, 70);
        TelemetrySource source = new TelemetrySource() {
            @Override
            public TelemetrySample getCurrentSample() {
                return initialSample;
            }

            @Override
            public TelemetrySample step(int deltaSeconds, int exerciseIntensity, boolean isResting) {
                return new TelemetrySample(deltaSeconds, 80, 98.0, 1.0, painScore);
            }
        };
        var session = new SessionStateHarness();
        session.startRun(PROFILE, null, List.of(exercise), source);
        return session;
    }

    private static TelemetrySample telemetrySample(int elapsedSeconds, double heartRateBpm) {
        return new TelemetrySample(elapsedSeconds, heartRateBpm, 98.0, 1.0, 0);
    }

    private static SessionStateHarness startSeededProtocol(TherapyProtocol protocol) {
        var session = new SessionStateHarness();
        session.startSeededRun(protocol.getTargetProfile(), protocol, protocol.getExercises(), SEED);
        return session;
    }

    private static SessionState state(SessionStateHarness controller) {
        return controller.sessionStateProperty().get();
    }

    private static ExerciseProgress progress(SessionStateHarness controller) {
        return controller.exerciseProgressProperty().get();
    }

    private static RehabilitationExercise exercise(String name, ExerciseGoal.Type type, int target, int intensity) {
        var exercise = new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB, new ExerciseGoal(type, target));
        exercise.setTargetIntensity(intensity);
        exercise.setMaxSafeHeartRateBpm(220);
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
