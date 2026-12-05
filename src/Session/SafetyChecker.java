package Session;

import Exercise.ExerciseSafetyLimits;
import medsim.TelemetrySample;

/** Validates the telemetry and exercise limits used by session safety checks. */
public final class SafetyChecker {
    public static final int CRITICAL_PAIN_SCORE_LIMIT = 7;

    private SafetyChecker() {
    }

    public static boolean isValidMaxSafeHeartRate(int heartRateBpm) {
        return heartRateBpm >= ExerciseSafetyLimits.MIN_HEART_RATE_BPM
                && heartRateBpm <= ExerciseSafetyLimits.MAX_HEART_RATE_BPM;
    }

    public static boolean isValidCriticalPainScoreLimit(int painScoreLimit) {
        return painScoreLimit >= 0 && painScoreLimit < 10;
    }

    public static boolean isValidSample(TelemetrySample sample) {
        if (sample == null || sample.getElapsedSeconds() < 0) {
            return false;
        }

        double heartRate = sample.getHeartRateBpm();
        double spo2 = sample.getSpo2Percentage();
        double fatigue = sample.getFatigueIndex();
        int pain = sample.getPainScore();
        return Double.isFinite(heartRate)
                && heartRate >= ExerciseSafetyLimits.MIN_HEART_RATE_BPM
                && Double.isFinite(spo2) && spo2 >= 0.0 && spo2 <= 100.0
                && Double.isFinite(fatigue) && fatigue >= 0.0 && fatigue <= 10.0
                && pain >= 0 && pain <= 10;
    }

    public static boolean exceedsMaxSafeHeartRate(TelemetrySample sample, int limitBpm) {
        return sample.getHeartRateBpm() > limitBpm;
    }

    public static boolean exceedsCriticalPainScore(TelemetrySample sample, int limit) {
        return sample.getPainScore() > limit;
    }
}
