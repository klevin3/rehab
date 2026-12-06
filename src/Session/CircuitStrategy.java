package Session;

import medsim.TelemetrySample;

public class CircuitStrategy implements ExecutionStrategy {
    private final int cycleCount;

    public CircuitStrategy(int cycleCount) {
        this.cycleCount = cycleCount;
    }
}
