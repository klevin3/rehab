package Session.strategy;

import medsim.TelemetrySample;

public class intensityStrategy implements interfaceStrategy {
    private static final double MAX_FATIGUE_INDEX = 10.0;

    private final double thresholdPercent;
    private final double reductionPercent;
    private final boolean heartRateTrigger;
    private final boolean fatigueTrigger;
    private boolean trigger;

    public intensityStrategy(double thresholdPercent, double reductionPercent,
                       boolean heartRateTrigger, boolean fatigueTrigger) {
        this.thresholdPercent = thresholdPercent;
        this.reductionPercent = reductionPercent;
        this.heartRateTrigger = heartRateTrigger;
        this.fatigueTrigger = fatigueTrigger;
    }

    @Override
    public void setTrigger(TelemetrySample sample, int maxSafeHeartRateBpm) {
        if (trigger) {
            return;
        }

        double triggerPercent = 100.0 - thresholdPercent;
        if (heartRateTrigger) {
            double heartRateThreshold = maxSafeHeartRateBpm * triggerPercent / 100.0;
            if (sample.getHeartRateBpm() >= heartRateThreshold) {
                trigger = true;
                return;
            }
        }

        if (fatigueTrigger) {
            double fatigueThreshold = MAX_FATIGUE_INDEX * triggerPercent / 100.0;
            if (sample.getFatigueIndex() >= fatigueThreshold) {
                trigger = true;
            }
        }
    }

    @Override
    public void resetTrigger() {
        trigger = false;
    }

    @Override
    public String columnLabel() {
        return "Intensity";
    }
}
