package Session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.Collection;
import java.util.Collections;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Calculates dashboard usage figures from the recorded exercise prescription counts. */
public class DashboardStatistics {
    public static final int RECENT_COMPLETED_PROTOCOL_LIMIT = 5;
    private final List<TherapyProtocol> completedProtocols = new ArrayList<>();

    /** Records one successfully completed protocol run in completion order. */
    public void recordCompletedProtocol(TherapyProtocol protocol) {
        completedProtocols.add(Objects.requireNonNull(protocol, "protocol"));
    }

    /** Returns a defensive snapshot of recorded completions in the order they were recorded. */
    public List<TherapyProtocol> getCompletedProtocols() {
        return List.copyOf(completedProtocols);
    }

    /** Returns up to five most recent completions, newest first. */
    public List<TherapyProtocol> getRecentlyCompletedProtocols() {
        List<TherapyProtocol> recent = new ArrayList<>(
                Math.min(completedProtocols.size(), RECENT_COMPLETED_PROTOCOL_LIMIT));
        for (int index = completedProtocols.size() - 1;
                index >= 0 && recent.size() < RECENT_COMPLETED_PROTOCOL_LIMIT; index--) {
            recent.add(completedProtocols.get(index));
        }
        return List.copyOf(recent);
    }

    /**
     * Returns a snapshot of the prescription frequency for each exercise in the supplied set.
     * Exercises with no prescriptions are included with a frequency of zero.
     */
    public Map<RehabilitationExercise, Integer> calculatePrescriptionFrequencies(
            Collection<RehabilitationExercise> exercises) {
        Objects.requireNonNull(exercises, "exercises");
        Map<RehabilitationExercise, Integer> frequencies = new IdentityHashMap<>();
        for (RehabilitationExercise exercise : exercises) {
            RehabilitationExercise validExercise = Objects.requireNonNull(exercise, "exercise");
            frequencies.put(validExercise, validExercise.getPrescriptionCount());
        }
        return Collections.unmodifiableMap(frequencies);
    }

    /** Returns the current frequency for one exercise. */
    public int calculatePrescriptionFrequency(RehabilitationExercise exercise) {
        return Objects.requireNonNull(exercise, "exercise").getPrescriptionCount();
    }

    /**
     * Returns exercises ordered from most to least frequently prescribed.
     * Exercises with equal counts retain their original input order.
     */
    public List<RehabilitationExercise> rankFrequentlyPrescribedExercises(
            Collection<RehabilitationExercise> exercises) {
        Objects.requireNonNull(exercises, "exercises");
        List<RehabilitationExercise> ranked = new ArrayList<>(exercises.size());
        for (RehabilitationExercise exercise : exercises) {
            ranked.add(Objects.requireNonNull(exercise, "exercise"));
        }
        ranked.sort(Comparator.comparingInt(RehabilitationExercise::getPrescriptionCount).reversed());
        return List.copyOf(ranked);
    }
}
