package Session.strategy;

public class circuitStrategy implements interfaceStrategy {
    private final int cycleCount;

    public circuitStrategy(int cycleCount) {
        this.cycleCount = cycleCount;
    }

    @Override
    public String columnLabel() {
        return "Circuit";
    }
}
