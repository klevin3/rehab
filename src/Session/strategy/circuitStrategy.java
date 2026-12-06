package Session.strategy;

public class circuitStrategy implements interfaceStrategy {
    private final int cycleCount;
    private int durationSeconds;
    private int intensity;

    public circuitStrategy(int cycleCount) {
        this.cycleCount = cycleCount;
    }

    @Override
    public final void setIntensity(int intensity) {
        this.intensity = intensity;
    }

    @Override
    public final int getIntensity() {
        return intensity;
    }

    @Override
    public final void setDuration(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    @Override
    public final int getDuration() {
        return durationSeconds;
    }

    @Override
    public String columnLabel() {
        return "Circuit";
    }
}
