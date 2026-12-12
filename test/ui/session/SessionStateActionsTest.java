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
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javafx.collections.ListChangeListener;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;
import org.junit.jupiter.api.Test;
import ui.ProtocolEditorController;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionSetup.AdaptiveResponse;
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
    void sequentialModeRunsThePrescribedOrderOnce() {
        var session = new SessionStateHarness();
        var idle = assertInstanceOf(IdleState.class, session.sessionStateProperty().get());
        assertEquals("Sequential", idle.setup().modalityProperty().get());

        var expectedOrder = List.of(
                new RehabilitationExercise("Step-up", AnatomicalDistrict.LOWER_LIMB,
                        new ExerciseGoal(ExerciseGoal.Type.DURATION, 2)),
                new RehabilitationExercise("Squat", AnatomicalDistrict.LOWER_LIMB,
                        new ExerciseGoal(ExerciseGoal.Type.DURATION, 3)),
                new RehabilitationExercise("Heel raise", AnatomicalDistrict.LOWER_LIMB,
                        new ExerciseGoal(ExerciseGoal.Type.DURATION, 4)));
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.ATHLETIC);
        for (var exercise : expectedOrder) {
            exercise.setTargetIntensity(0);
            exercise.setMaxSafeHeartRateBpm(220);
            protocol.addExercise(exercise);
        }

        session.startProtocolSession(protocol);

        for (var exercise : expectedOrder) {
            for (int remaining = exercise.getGoal().target(); remaining > 0; remaining--) {
                assertSame(exercise, progress(session).exercise());
                assertEquals(remaining, progress(session).remainingSeconds().orElseThrow());
                assertEquals(0, progress(session).restSeconds());
                session.tick();
            }
        }
        var finished = assertInstanceOf(FinishedState.class, session.sessionStateProperty().get());
        assertEquals("Completed", finished.statusText());
        assertNull(progress(session).exercise());
        assertEquals(9, session.telemetrySampleProperty().get().getElapsedSeconds());
    }

    @Test
    void circuitModeRunsThePrescribedOrderForThreeCycles() {
        var session = new SessionStateHarness();
        var setup = assertInstanceOf(IdleState.class, session.sessionStateProperty().get()).setup();
        setup.modalityProperty().set("Circuit");
        setup.circuitCyclesProperty().set("3");
        var first = timedExercise("Step-up", 2, 0);
        var second = timedExercise("Squat", 3, 0);

        session.startProtocolSession(protocolWith(first, second));

        assertEquals(3, progress(session).totalCycles());
        for (int cycle = 0; cycle < 3; cycle++) {
            assertSame(first, progress(session).exercise());
            assertEquals(0, progress(session).elapsedSeconds());
            assertEquals(cycle, progress(session).completedCycles());
            session.advanceSeconds(2);
            assertSame(second, progress(session).exercise());
            assertEquals(0, progress(session).elapsedSeconds());
            assertEquals(cycle, progress(session).completedCycles());
            session.advanceSeconds(3);
        }
        assertCompleted(session);
        assertEquals(3, progress(session).completedCycles());
        assertEquals(15, session.telemetrySampleProperty().get().getElapsedSeconds());
    }

    @Test
    void adaptiveDurationReducesTheNextExerciseAndItsCountdown() {
        var first = timedExercise("Step-up", 2, 0);
        var second = timedExercise("Squat", 8, 0);
        var session = startAdaptiveSession(AdaptiveResponse.REDUCE_DURATION, "50", first, second);

        session.tick();
        assertSame(first, progress(session).exercise());
        assertEquals(1, progress(session).remainingSeconds().orElseThrow());
        assertTrue(progress(session).adjustedDuration().isEmpty());

        session.tick();
        assertSame(second, progress(session).exercise());
        assertEquals(4, progress(session).adjustedDuration().orElseThrow());
        assertEquals(4, progress(session).remainingSeconds().orElseThrow());
        assertEquals(8, second.getGoal().target());
        session.advanceSeconds(3);
        assertSame(second, progress(session).exercise());
        assertEquals(1, progress(session).remainingSeconds().orElseThrow());
        session.tick();
        assertCompleted(session);
    }

    @Test
    void adaptiveIntensityReducesTheNextExerciseIntensity() {
        var first = timedExercise("Step-up", 2, 0);
        var second = timedExercise("Squat", 8, 8);
        var session = startAdaptiveSession(AdaptiveResponse.REDUCE_INTENSITY, "50", first, second);

        session.tick();
        assertSame(first, progress(session).exercise());
        assertTrue(progress(session).adjustedIntensity().isEmpty());

        session.tick();
        assertSame(second, progress(session).exercise());
        assertEquals(4, progress(session).adjustedIntensity().orElseThrow());
        assertEquals(8, progress(session).remainingSeconds().orElseThrow());
        assertEquals(8, second.getTargetIntensity());
        session.advanceSeconds(8);
        assertCompleted(session);
    }

    @Test
    void adaptiveRestCountsDownBetweenExercises() {
        var first = timedExercise("Step-up", 2, 0);
        var second = timedExercise("Squat", 4, 0);
        var session = startAdaptiveSession(AdaptiveResponse.REST_INTERVAL, "3", first, second);

        session.tick();
        assertSame(first, progress(session).exercise());
        assertEquals(0, progress(session).restSeconds());

        session.tick();
        for (int rest = 3; rest > 0; rest--) {
            assertSame(second, progress(session).exercise());
            assertEquals(rest, progress(session).restSeconds());
            assertEquals(0, progress(session).elapsedSeconds());
            assertEquals(4, progress(session).remainingSeconds().orElseThrow());
            assertFalse(session.perform(Action.SKIP));
            session.tick();
        }
        assertEquals(0, progress(session).restSeconds());
        assertEquals(0, progress(session).elapsedSeconds());
        assertEquals(5, session.telemetrySampleProperty().get().getElapsedSeconds());

        session.tick();
        assertEquals(1, progress(session).elapsedSeconds());
        assertTrue(session.sessionStateProperty().get().isActionEnabled(Action.SKIP));
        session.advanceSeconds(3);
        assertCompleted(session);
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
        assertSame(protocol.getExercises(), run.exercises());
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
        assertSame(protocol.getExercises(), running.exercises());
        assertSame(first, progress(session).exercise());
    }

    @Test
    void protocolEditorAdditionNotifiesTheRunningSessionList() {
        var catalog = new ExerciseCatalog();
        var protocols = new Protocols();
        var editor = new ProtocolEditorController(protocols, catalog);
        var protocol = protocols.createProtocol("Lower limb", ClinicalProfileType.CARDIAC_REHAB);
        var first = exercise("Squat", 6);
        protocol.addExercise(first);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        var running = assertInstanceOf(RunningState.class, session.sessionStateProperty().get());
        var added = catalog.createExercise("Step-up", first.getAnatomicalDistrict(), first.getGoal());
        var observed = new ArrayList<RehabilitationExercise>();
        running.exercises().addListener((ListChangeListener<RehabilitationExercise>) change -> {
            while (change.next()) {
                observed.addAll(change.getAddedSubList());
            }
        });

        assertTrue(editor.tryAddExerciseToProtocol(protocol, added).isSuccess());

        assertEquals(List.of(first, added), running.exercises());
        assertTrue(observed.contains(added));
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

    private static SessionStateHarness startAdaptiveSession(AdaptiveResponse response, String amount,
                                                            RehabilitationExercise... exercises) {
        var session = new SessionStateHarness();
        var setup = assertInstanceOf(IdleState.class, session.sessionStateProperty().get()).setup();
        setup.modalityProperty().set("Adaptive");
        // A 100% margin triggers on any valid exercise sample, regardless of simulator noise.
        setup.adaptiveThresholdProperty().set("100");
        setup.adaptiveResponseProperty().set(response);
        setup.adaptiveAmountProperty().set(amount);
        session.startProtocolSession(protocolWith(exercises));
        return session;
    }

    private static TherapyProtocol protocolWith(RehabilitationExercise... exercises) {
        var protocol = new TherapyProtocol("Lower limb", ClinicalProfileType.ATHLETIC);
        for (var exercise : exercises) {
            protocol.addExercise(exercise);
        }
        return protocol;
    }

    private static RehabilitationExercise timedExercise(String name, int seconds, int intensity) {
        var exercise = new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.DURATION, seconds));
        exercise.setTargetIntensity(intensity);
        exercise.setMaxSafeHeartRateBpm(220);
        return exercise;
    }

    private static void assertCompleted(SessionStateHarness session) {
        var finished = assertInstanceOf(FinishedState.class, session.sessionStateProperty().get());
        assertEquals("Completed", finished.statusText());
        assertNull(progress(session).exercise());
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
