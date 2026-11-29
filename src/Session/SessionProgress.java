package Session;

/** Progress through the active exercise, measured in seconds or repetitions. */
public record SessionProgress(int exerciseIndex, int completedUnits) {
    public SessionProgress {
        if (exerciseIndex < 0) {
            throw new IllegalArgumentException("Exercise index must not be negative");
        }
        if (completedUnits < 0) {
            throw new IllegalArgumentException("Completed units must not be negative");
        }
    }

    public static SessionProgress initial() {
        return new SessionProgress(0, 0);
    }
}
