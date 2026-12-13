package ui.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Funcions.prCommands.protocolUndoManager;
import Funcions.prCommands.prRemoveCommand;
import Organization.TherapyProtocol;
import java.util.List;
import medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;
import ui.session.RunningState.ExerciseProgress;
import ui.session.SessionState.Action;

class SessionMonitorControllerTest {
    private static final ClinicalProfileType PROFILE = ClinicalProfileType.ATHLETIC;

    @Test
    void addsToAnEmptySelectedProtocolBeforeStartAndRecordsTheEdit() {
        var session = new SessionStateHarness();
        var idle = (IdleState) session.sessionStateProperty().get();
        var protocol = protocolWith();
        idle.setup().modeProperty().set(SessionSetup.Mode.PROTOCOL);
        idle.setup().protocolProperty().set(protocol);
        var history = new protocolUndoManager();
        var controller = new SessionMonitorController(session.sessionStateProperty(), history);
        var exercise = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10);

        assertFalse(idle.setup().canStart().get());
        assertTrue(controller.addUpcomingExercise(exercise).successful());

        assertEquals(List.of(exercise), protocol.getExercises());
        assertTrue(idle.setup().canStart().get());
        assertTrue(history.getExecutor(protocol).isUndoStackNotEmptyProperty().get());
        assertSame(idle, session.sessionStateProperty().get());
    }

    @Test
    void movesAndRemovesSelectedProtocolExercisesBeforeStart() {
        var first = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10);
        var protocol = protocolWith(first, second);
        var session = new SessionStateHarness();
        var controller = new SessionMonitorController(session.sessionStateProperty());
        var idle = (IdleState) session.sessionStateProperty().get();
        assertFalse(controller.canMoveUpcomingExercise(1, -1, second));
        assertFalse(controller.canRemoveUpcomingExercise(1, second));

        idle.setup().modeProperty().set(SessionSetup.Mode.PROTOCOL);
        idle.setup().protocolProperty().set(protocol);
        assertTrue(controller.canReorderUpcomingExercises());
        assertTrue(controller.canMoveUpcomingExercise(1, -1, second));
        assertEquals(0, controller.moveUpcomingExercise(1, -1, second).orElseThrow());
        assertEquals(List.of(second, first), protocol.getExercises());
        assertFalse(controller.canRemoveUpcomingExercise(1, second));
        assertTrue(controller.canRemoveUpcomingExercise(0, second));
        assertTrue(controller.removeUpcomingExercise(0, second).successful());
        assertEquals(List.of(first), protocol.getExercises());
        assertSame(idle, session.sessionStateProperty().get());

        assertTrue(controller.undo(protocol));
        assertEquals(List.of(second, first), protocol.getExercises());
        session.startProtocolSession(protocol);
        assertSame(second, session.getCurrentExercise());
    }

    @Test
    void historyAllowsUpcomingAdditionsAndProtectsTheCurrentExercise() {
        var session = new SessionStateHarness();
        var idle = (IdleState) session.sessionStateProperty().get();
        var protocol = protocolWith();
        idle.setup().modeProperty().set(SessionSetup.Mode.PROTOCOL);
        idle.setup().protocolProperty().set(protocol);
        var controller = new SessionMonitorController(session.sessionStateProperty());
        var first = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10);
        assertTrue(controller.addUpcomingExercise(first).successful());
        assertTrue(controller.addUpcomingExercise(second).successful());
        session.startProtocolSession(protocol);
        var executor = controller.executorFor(protocol);
        var previousUndo = executor.nextUndoCommandProperty().get();

        assertTrue(controller.canUndo(protocol));
        assertTrue(controller.undo(protocol));
        assertTrue(executor.isUndoStackNotEmptyProperty().get());
        assertSame(previousUndo, executor.nextRedoCommandProperty().get());
        assertFalse(previousUndo == executor.nextUndoCommandProperty().get());
        assertFalse(controller.undo(protocol));
        assertEquals(List.of(first), protocol.getExercises());

        assertTrue(controller.redo(protocol));
        assertTrue(session.perform(Action.SKIP));
        assertFalse(controller.canUndo(protocol));
        assertFalse(controller.undo(protocol));
        assertEquals(List.of(first, second), protocol.getExercises());
    }

    @Test
    void reordersUpcomingExercisesAndDisablesHistoryWhenExecutionReachesTheMove() {
        var first = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10);
        var third = exercise("Stretch", ExerciseGoal.Type.REPETITIONS, 10);
        var protocol = protocolWith(first, second, third);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        var controller = new SessionMonitorController(session.sessionStateProperty());
        var activeProgress = session.exerciseProgressProperty().get();

        assertTrue(controller.moveUpcomingExercise(1, -1, second).isEmpty());
        assertEquals(1, controller.moveUpcomingExercise(2, -1, third).orElseThrow());
        assertEquals(List.of(first, third, second), protocol.getExercises());
        assertSame(activeProgress, session.exerciseProgressProperty().get());
        assertTrue(controller.undo(protocol));
        assertEquals(List.of(first, second, third), protocol.getExercises());
        assertTrue(controller.redo(protocol));

        assertTrue(session.skip());
        assertSame(third, session.getCurrentExercise());
        assertFalse(controller.undo(protocol));
        assertTrue(controller.moveUpcomingExercise(2, -1, second).isEmpty());
        assertEquals(List.of(first, third, second), protocol.getExercises());
    }

    @Test
    void usesTheRecordedRemovalIndexToProtectTheCurrentExerciseOnRedo() {
        var first = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10);
        var protocol = protocolWith(first, second);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        var controller = new SessionMonitorController(session.sessionStateProperty());
        assertTrue(controller.removeUpcomingExercise(1, second).successful());
        var removal = (prRemoveCommand) controller.executorFor(protocol).nextUndoCommandProperty().get();

        assertEquals(1, removal.exerciseIndex());
        assertTrue(controller.undo(protocol));
        assertTrue(controller.canRedo(protocol));
        assertTrue(session.perform(Action.SKIP));
        assertFalse(controller.canRedo(protocol));
        assertFalse(controller.redo(protocol));
        assertEquals(List.of(first, second), protocol.getExercises());
    }

    @Test
    void undoesSessionRemovalInItsOriginalModuleBeforeUndoingTheEarlierAddition() {
        var first = exercise("Squat", ExerciseGoal.Type.REPETITIONS, 10);
        var second = exercise("Step-up", ExerciseGoal.Type.REPETITIONS, 10);
        var third = exercise("Stretch", ExerciseGoal.Type.REPETITIONS, 10);
        var added = exercise("Lunge", ExerciseGoal.Type.REPETITIONS, 10);
        var protocol = protocolWith(first, second, third);
        var module = protocol.groupExercises("Warm up", List.of(second, third));
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        var controller = new SessionMonitorController(session.sessionStateProperty());

        assertTrue(controller.addUpcomingExercise(added).successful());
        assertTrue(controller.removeUpcomingExercise(1, second).successful());
        assertEquals(List.of(third), module.getExercises());
        assertTrue(controller.undo(protocol));
        assertEquals(List.of(second, third), module.getExercises());
        assertTrue(controller.undo(protocol));
        assertEquals(List.of(first, second, third), protocol.getExercises());
        assertTrue(controller.redo(protocol));
        assertTrue(controller.redo(protocol));
        assertEquals(List.of(first, third, added), protocol.getExercises());
    }

    @Test
    void removesOnlyTheSelectedFutureOccurrenceAndPreservesCurrentProgressAndOrder() {
        var completed = exercise("Completed squat", ExerciseGoal.Type.DURATION, 1);
        var active = exercise("Active step-up", ExerciseGoal.Type.DURATION, 60);
        var selectedFuture = exercise("Planned lunge", ExerciseGoal.Type.REPETITIONS, 10);
        var laterFuture = exercise("Planned stretch", ExerciseGoal.Type.DURATION, 30);
        var protocol = protocolWith(completed, active, selectedFuture, laterFuture);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        session.advanceSeconds(1);
        session.advanceSeconds(7);
        var running = (RunningState) session.sessionStateProperty().get();
        ExerciseProgress activeProgress = running.exerciseProgressProperty().get();
        var controller = new SessionMonitorController(session.sessionStateProperty());

        var result = controller.removeUpcomingExercise(2, selectedFuture);

        assertTrue(result.successful());
        assertEquals("Removed Planned lunge from the upcoming session plan.", result.message());
        assertEquals(List.of(completed, active, laterFuture), running.exercises());
        assertEquals(List.of(completed, active, laterFuture), protocol.getExercises());
        assertSame(activeProgress, running.exerciseProgressProperty().get());
        assertSame(active, activeProgress.exercise());
        assertEquals(1, activeProgress.index());
        assertEquals(7, activeProgress.elapsedSeconds());

        assertTrue(session.perform(Action.SKIP));
        assertSame(laterFuture, session.sessionStateProperty().get().run()
                .exerciseProgressProperty().get().exercise());
    }

    @Test
    void rejectsNullInvalidActiveCompletedAndStaleSelectionsWithoutChangingThePlan() {
        var completed = exercise("Completed squat", ExerciseGoal.Type.DURATION, 1);
        var active = exercise("Active step-up", ExerciseGoal.Type.DURATION, 60);
        var selectedFuture = exercise("Planned lunge", ExerciseGoal.Type.REPETITIONS, 10);
        var laterFuture = exercise("Planned stretch", ExerciseGoal.Type.DURATION, 30);
        var protocol = protocolWith(completed, active, selectedFuture, laterFuture);
        var session = new SessionStateHarness();
        session.startProtocolSession(protocol);
        session.advanceSeconds(1);
        var running = (RunningState) session.sessionStateProperty().get();
        var controller = new SessionMonitorController(session.sessionStateProperty());
        var originalPlan = List.copyOf(running.exercises());
        ExerciseProgress originalProgress = running.exerciseProgressProperty().get();

        assertFailure(controller.removeUpcomingExercise(2, null));
        assertFailure(controller.removeUpcomingExercise(-1, selectedFuture));
        assertFailure(controller.removeUpcomingExercise(4, selectedFuture));
        assertFailure(controller.removeUpcomingExercise(0, completed));
        assertFailure(controller.removeUpcomingExercise(1, active));
        assertFailure(controller.removeUpcomingExercise(2, laterFuture));

        assertEquals(originalPlan, running.exercises());
        assertEquals(originalPlan, protocol.getExercises());
        assertSame(originalProgress, running.exerciseProgressProperty().get());

        assertTrue(running.removeUpcomingExercise(2, selectedFuture));
        var staleSelectionResult = controller.removeUpcomingExercise(2, selectedFuture);
        assertFailure(staleSelectionResult);
        assertTrue(staleSelectionResult.message().contains("changed"));
        assertEquals(List.of(completed, active, laterFuture), running.exercises());
        assertEquals(List.of(completed, active, laterFuture), protocol.getExercises());
    }

    @Test
    void removesDuringNormalPauseAndRejectsSingleEndedCompletedAndUnconfiguredSessions() {
        var active = exercise("Active squat", ExerciseGoal.Type.DURATION, 60);
        var future = exercise("Planned step-up", ExerciseGoal.Type.REPETITIONS, 10);
        var protocol = protocolWith(active, future);
        var pausedSession = new SessionStateHarness();
        pausedSession.startProtocolSession(protocol);
        pausedSession.advanceSeconds(5);
        assertTrue(pausedSession.perform(Action.PAUSE));
        var pausedState = (PausedState) pausedSession.sessionStateProperty().get();
        ExerciseProgress pausedProgress = pausedState.run().exerciseProgressProperty().get();
        var pausedController = new SessionMonitorController(pausedSession.sessionStateProperty());

        assertTrue(pausedController.removeUpcomingExercise(1, future).successful());
        assertSame(pausedState, pausedSession.sessionStateProperty().get());
        assertSame(pausedProgress, pausedState.run().exerciseProgressProperty().get());
        assertEquals(5, pausedProgress.elapsedSeconds());
        assertTrue(protocol.getExercises().contains(active));
        assertFalse(protocol.getExercises().contains(future));

        var idle = new SessionStateHarness();
        var idleController = new SessionMonitorController(idle.sessionStateProperty());
        assertFailure(idleController.removeUpcomingExercise(0, future));

        var single = new SessionStateHarness();
        single.startExerciseSession(active, PROFILE);
        assertFailure(new SessionMonitorController(single.sessionStateProperty())
                .removeUpcomingExercise(1, future));

        var endedProtocol = protocolWith(active, future);
        var ended = new SessionStateHarness();
        ended.startProtocolSession(endedProtocol);
        assertTrue(ended.end());
        assertFailure(new SessionMonitorController(ended.sessionStateProperty())
                .removeUpcomingExercise(1, future));

        var completedProtocol = protocolWith(exercise("Short exercise", ExerciseGoal.Type.REPETITIONS, 1));
        var completed = new SessionStateHarness();
        completed.startProtocolSession(completedProtocol);
        assertTrue(completed.perform(Action.SKIP));
        assertFailure(new SessionMonitorController(completed.sessionStateProperty())
                .removeUpcomingExercise(1, future));
    }

    private static void assertFailure(SessionMonitorController.RemovalResult result) {
        assertFalse(result.successful());
        assertTrue(result.message() != null && !result.message().isBlank());
    }

    private static TherapyProtocol protocolWith(RehabilitationExercise... exercises) {
        var protocol = new TherapyProtocol("Test protocol", PROFILE);
        for (RehabilitationExercise exercise : exercises) {
            protocol.addExercise(exercise);
        }
        return protocol;
    }

    private static RehabilitationExercise exercise(String name, ExerciseGoal.Type type, int target) {
        return new RehabilitationExercise(
                name, AnatomicalDistrict.LOWER_LIMB, new ExerciseGoal(type, target), 2, 220);
    }
}
