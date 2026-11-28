package Exercise;

public class RehabilitationExercise {
    public static final int MIN_TARGET_INTENSITY = 0;
    public static final int MAX_TARGET_INTENSITY = 10;

    /** Target intensity, expressed as an integer on the 0..10 scale. */
    private int targetIntensity;

    public int getTargetIntensity() {
        return targetIntensity;
    }

    public void setTargetIntensity(int targetIntensity) {
        this.targetIntensity = targetIntensity;
    }
}
