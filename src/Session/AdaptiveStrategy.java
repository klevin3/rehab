package Session;

import medsim.TelemetrySample;

public class AdaptiveStrategy implements ExecutionStrategy {
    private static final double MAX_FATIGUE_INDEX = 10.0;

    private final double thresholdPercent;
    private final String response;
    private final double responseAmount;
    private boolean thresholdReached;

    public AdaptiveStrategy(double thresholdPercent, String response, double responseAmount) {
        this.thresholdPercent = thresholdPercent;
        this.response = response;
        this.responseAmount = responseAmount;
    }

    @Override
    public void checkTreshold(TelemetrySample sample, int maxSafeHeartRateBpm) {
        double heartRateTrigger = maxSafeHeartRateBpm * thresholdPercent / 100.0;
        double fatigueTrigger = MAX_FATIGUE_INDEX * thresholdPercent / 100.0;
        thresholdReached = thresholdReached
                || sample.getHeartRateBpm() >= heartRateTrigger
                || sample.getFatigueIndex() >= fatigueTrigger;
    }

    @Override
    public void resetExerciseThreshold() {
        thresholdReached = false;
    }
}
