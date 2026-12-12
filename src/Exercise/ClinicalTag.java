package Exercise;

/** Clinical labels that can be associated with an exercise and displayed in the UI. */
public enum ClinicalTag {
    CARDIO_SAFE("Cardio-Safe"),
    SEATED_ONLY("Seated-Only"),
    POST_OP("Post-Op"),
    LOW_IMPACT("Low-Impact"),
    HIGH_FALL_RISK("High-Fall-Risk");

    private final String displayName;

    ClinicalTag(String displayName) {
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
