package Organization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.collections.ListChangeListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * E1-12 - Remove an exercise from a protocol.
 */
class TherapyProtocolTest {
    private static final ExerciseGoal GOAL = new ExerciseGoal(ExerciseGoal.Type.DURATION, 60);

    private TherapyProtocol protocol;
    private RehabilitationExercise squat;
    private RehabilitationExercise plank;

    @BeforeEach
    void setUp() {
        protocol = new TherapyProtocol("Warm-up");
        squat = new RehabilitationExercise("Squat", AnatomicalDistrict.LOWER_LIMB, GOAL);
        plank = new RehabilitationExercise("Plank", AnatomicalDistrict.CORE, GOAL);
    }

    @Test
    void exerciseViewNotifiesListenersAndRejectsDirectEdits() {
        var view = protocol.getExercises();
        var changes = new AtomicInteger();
        view.addListener((ListChangeListener<RehabilitationExercise>) change -> changes.incrementAndGet());

        protocol.addExercise(squat);
        assertSame(squat, view.get(0));
        assertThrows(UnsupportedOperationException.class, () -> view.add(plank));
        protocol.removeExerciseAt(0);

        assertEquals(2, changes.get());
        assertEquals(0, view.size());
    }

    @Test
    void removeTakesOutOnlyTheExerciseAtThatPositionAndKeepsTheOrder() {
        RehabilitationExercise curl = new RehabilitationExercise("Curl", AnatomicalDistrict.UPPER_LIMB, GOAL);
        protocol.addExercise(squat);
        protocol.addExercise(plank);
        protocol.addExercise(curl);

        RehabilitationExercise removed = protocol.removeExerciseAt(1);

        assertSame(plank, removed);
        assertEquals(2, protocol.getExercises().size());
        assertSame(squat, protocol.getExercises().get(0));
        assertSame(curl, protocol.getExercises().get(1));
    }

    @Test
    void removeTakesOutOnlyOneOccurrenceOfARepeatedExercise() {
        protocol.addExercise(squat);
        protocol.addExercise(plank);
        protocol.addExercise(squat);

        protocol.removeExerciseAt(2);

        assertEquals(2, protocol.getExercises().size());
        assertSame(squat, protocol.getExercises().get(0));
        assertSame(plank, protocol.getExercises().get(1));
    }

    @Test
    void protocolCanBecomeEmpty() {
        protocol.addExercise(squat);

        protocol.removeExerciseAt(0);

        assertFalse(protocol.hasExercises());
    }

    @Test
    void removeRejectsAPositionOutsideTheProtocol() {
        protocol.addExercise(squat);

        assertThrows(IndexOutOfBoundsException.class, () -> protocol.removeExerciseAt(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> protocol.removeExerciseAt(1));

        assertEquals(1, protocol.getExercises().size());
    }
}
