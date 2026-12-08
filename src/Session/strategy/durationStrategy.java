package Session.strategy;

import Exercise.ExerciseGoal;
import medsim.TelemetrySample;

public class durationStrategy implements interfaceStrategy {
    private static final double MAX_FATIGUE_INDEX = 10.0;

    private final double thresholdPercent;
    private final double reductionPercent;
    private final boolean heartRateTrigger;
    private final boolean fatigueTrigger;
    private int durationSeconds;
    private int intensity;
    private boolean trigger;

    public durationStrategy(double thresholdPercent, double reductionPercent,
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
        if (trigger && durationSeconds > 0) {
            double remainingFraction = 1.0 - reductionPercent / 100.0;
            long reducedDuration = Math.round(durationSeconds * remainingFraction);
            this.durationSeconds = (int) Math.max(ExerciseGoal.MIN_TARGET, reducedDuration);
        }
    }

    @Override
    public final int getDuration() {
        return durationSeconds;
    }

    @Override
    public String columnLabel() {
        return "Reduction";
    }
}
