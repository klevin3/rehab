package Exercise;

import java.util.Objects;

public class RehabilitationExercise {

    private final String name;

    public RehabilitationExercise(String name) {
        // Reject a null name by throwing NullPointerException with the message "name"
        Objects.requireNonNull(name, "name");
        // reject empty or whitespace-only names
        if (name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be empty or blank");
        }
        // store the name without leading/trailing whitespace
        this.name = name.strip();
    }

    public String name() {
        return name;
    }

    // show the exercise name when the object is printed or displayed in a list
    @Override
    public String toString() {
        return name;
    }
}
