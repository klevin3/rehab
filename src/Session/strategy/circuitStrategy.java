package Session.strategy;

public class circuitStrategy implements interfaceStrategy {
    private int cycleCount;
    private int durationSeconds;
    private int intensity;

    public circuitStrategy(int cycleCount) {
        // The session starts the first cycle immediately.
        this.cycleCount = Math.max(1, cycleCount) - 1;
    }

    @Override
    public String columnLabel() {
        return "Circuit";
    }

    @Override
    public int getLoop() {
        return cycleCount;
    }

    @Override
    public void loop() {
        if (cycleCount > 0) {
            cycleCount--;
        }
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
}
