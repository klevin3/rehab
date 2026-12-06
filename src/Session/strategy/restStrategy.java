package Session.strategy;

import medsim.TelemetrySample;

public class restStrategy implements interfaceStrategy {
    private static final double MAX_FATIGUE_INDEX = 10.0;

    private final double thresholdPercent;
    private final int restIntervalSeconds;
    private final boolean heartRateTrigger;
    private final boolean fatigueTrigger;
    private int durationSeconds;
    private int intensity;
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
    public void setRecovery() {
        restSeconds = trigger ? restIntervalSeconds : 0;
    }

    @Override
    public void resetTrigger() {
        trigger = false;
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
        return "Rest";
    }

    @Override
    public int getRestSeconds() {
        return restSeconds;
    }

    @Override
    public void rest() {
        if (restSeconds > 0) {
            restSeconds--;
        }
    }
}
