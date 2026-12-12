package Session;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.Protocols;
import Organization.TherapyProtocol;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DashboardStatisticsTest {
    private final DashboardStatistics statistics = new DashboardStatistics();

    @Test
    void protocolAdditionsAndRemovalsUpdatePrescriptionCount() {
        RehabilitationExercise exercise = exercise("Squat");
        Protocols protocols = new Protocols();
        TherapyProtocol first = protocols.createProtocol("First protocol");
        TherapyProtocol second = protocols.createProtocol("Second protocol");

        first.addExercise(exercise);
        first.addExercise(exercise);
        second.addExercise(exercise);
        assertEquals(3, exercise.getPrescriptionCount());

        first.removeExerciseAt(0);
        assertEquals(2, exercise.getPrescriptionCount());
        protocols.removeProtocol(second);
        assertEquals(1, exercise.getPrescriptionCount());
    }

    @Test
    void calculatesFrequencyForPrescribedAndUnusedExercises() {
        RehabilitationExercise often = exercise("Often");
        RehabilitationExercise unused = exercise("Unused");
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        protocol.addExercise(often);
        protocol.addExercise(often);

        Map<RehabilitationExercise, Integer> frequencies =
                statistics.calculatePrescriptionFrequencies(List.of(often, unused));

        assertEquals(2, frequencies.get(often));
        assertEquals(0, frequencies.get(unused));
        assertThrows(UnsupportedOperationException.class, () -> frequencies.put(unused, 1));
    }

    @Test
    void ranksFromMostToLeastFrequentlyPrescribedAndKeepsInputOrderForTies() {
        RehabilitationExercise firstTie = exercise("First tie");
        RehabilitationExercise most = exercise("Most");
        RehabilitationExercise secondTie = exercise("Second tie");
        RehabilitationExercise unused = exercise("Unused");
        TherapyProtocol protocol = new TherapyProtocol("Protocol");
        protocol.addExercise(firstTie);
        protocol.addExercise(most);
        protocol.addExercise(most);
        protocol.addExercise(most);
        protocol.addExercise(secondTie);

        List<RehabilitationExercise> ranked = statistics.rankFrequentlyPrescribedExercises(
                List.of(firstTie, most, secondTie, unused));

        assertEquals(List.of(most, firstTie, secondTie, unused), ranked);
        assertThrows(UnsupportedOperationException.class, () -> ranked.add(exercise("Extra")));
    }

    @Test
    void rejectsNullInputsAndNullExercises() {
        assertThrows(NullPointerException.class, () -> statistics.calculatePrescriptionFrequencies(null));
        assertThrows(NullPointerException.class, () -> statistics.calculatePrescriptionFrequency(null));
        assertThrows(NullPointerException.class, () -> statistics.rankFrequentlyPrescribedExercises(null));
        assertThrows(NullPointerException.class,
                () -> statistics.rankFrequentlyPrescribedExercises(java.util.Arrays.asList(exercise("A"), null)));
    }

    @Test
    void emptyExerciseCollectionProducesNoFrequenciesOrRanking() {
        assertTrue(statistics.calculatePrescriptionFrequencies(List.of()).isEmpty());
        assertFalse(statistics.rankFrequentlyPrescribedExercises(List.of()).iterator().hasNext());
    }

    @Test
    void recordsCompletedProtocolsAndReturnsAnImmutableHistorySnapshot() {
        TherapyProtocol first = new TherapyProtocol("First");
        TherapyProtocol second = new TherapyProtocol("Second");

        statistics.recordCompletedProtocol(first);
        statistics.recordCompletedProtocol(second);
        List<TherapyProtocol> completed = statistics.getCompletedProtocols();

        assertEquals(List.of(first, second), completed);
        assertThrows(UnsupportedOperationException.class, () -> completed.add(new TherapyProtocol("Extra")));
        assertThrows(NullPointerException.class, () -> statistics.recordCompletedProtocol(null));
        assertEquals(List.of(first, second), statistics.getCompletedProtocols());
    }

    @Test
    void returnsAtMostFiveCompletedProtocolsNewestFirst() {
        List<TherapyProtocol> completed = java.util.stream.IntStream.rangeClosed(1, 7)
                .mapToObj(index -> {
                    TherapyProtocol protocol = new TherapyProtocol("Protocol " + index);
                    statistics.recordCompletedProtocol(protocol);
                    return protocol;
                })
                .toList();

        List<TherapyProtocol> recent = statistics.getRecentlyCompletedProtocols();

        assertEquals(List.of(completed.get(6), completed.get(5), completed.get(4),
                completed.get(3), completed.get(2)), recent);
        assertEquals(5, recent.size());
        assertThrows(UnsupportedOperationException.class,
                () -> recent.add(new TherapyProtocol("Extra")));
    }

    @Test
    void noCompletedProtocolsProducesAnEmptyRecentList() {
        assertTrue(statistics.getCompletedProtocols().isEmpty());
        assertTrue(statistics.getRecentlyCompletedProtocols().isEmpty());
    }

    private static RehabilitationExercise exercise(String name) {
        return new RehabilitationExercise(name, AnatomicalDistrict.LOWER_LIMB,
                new ExerciseGoal(ExerciseGoal.Type.REPETITIONS, 5));
    }
}
