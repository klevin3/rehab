package Exercise;

import java.util.Objects;

public class RehabilitationExercise {
    private final String name;
    private AnatomicalDistrict anatomicalDistrict;

    public RehabilitationExercise(String name, AnatomicalDistrict anatomicalDistrict) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Exercise name must not be empty or blank");
        }
        this.name = name.strip();
        setAnatomicalDistrict(anatomicalDistrict);
    }

    public String name() {
        return name;
    }

    public AnatomicalDistrict getAnatomicalDistrict() {
        return anatomicalDistrict;
    }

    public void setAnatomicalDistrict(AnatomicalDistrict anatomicalDistrict) {
        this.anatomicalDistrict = Objects.requireNonNull(
                anatomicalDistrict,
                "An anatomical district is required"
        );
    }

    @Override
    public String toString() {
        return name;
    }
}
