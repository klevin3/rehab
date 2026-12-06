package Session.strategy;

import medsim.TelemetrySample;

public class restStrategy implements interfaceStrategy {
    private static final double MAX_FATIGUE_INDEX = 10.0;

    private final double thresholdPercent;
    private final int restIntervalSeconds;
    private final boolean heartRateTrigger;
    private final boolean fatigueTrigger;
    private boolean trigger;
    private int restSeconds;

    public restStrategy(double thresholdPercent, int restIntervalSeconds,
                       boolean heartRateTrigger, boolean fatigueTrigger) {
        this.thresholdPercent = thresholdPercent;
        this.restIntervalSeconds = restIntervalSeconds;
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
    public void checkTrigger() {
        restSeconds = trigger ? restIntervalSeconds : 0;
        resetTrigger();
    }

    @Override
    public void resetTrigger() {
        trigger = false;
    }

    @Override
    public String columnLabel() {
        return "Rest";
    }

    @Override
    public int restSeconds() {
        return restSeconds;
    }

    @Override
    public void rest() {
        if (restSeconds > 0) {
            restSeconds--;
        }
    }
}
