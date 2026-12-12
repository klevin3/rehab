package Exercise;

/** Patient conditions that can make a particular exercise unsuitable. */
public enum ExerciseContraindication {
    CARDIAC_CONDITION("Cardiac condition"),
    POST_OPERATIVE_RECOVERY("Post-operative recovery"),
    FALL_RISK("High fall risk"),
    BALANCE_IMPAIRMENT("Balance impairment"),
    WEIGHT_BEARING_RESTRICTION("Weight-bearing restriction");

    private final String displayName;

    ExerciseContraindication(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
