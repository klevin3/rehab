package Session.strategy;

import medsim.TelemetrySample;

public interface interfaceStrategy {
    String columnLabel();

    void setIntensity(int intensity);

    int getIntensity();

    void setDuration(int durationSeconds);

    int getDuration();

    default void setTrigger(TelemetrySample sample, int maxSafeHeartRateBpm) {
    }

    default void setRecovery() {
    }

    default void resetTrigger() {
    }

    default int restSeconds() {
        return 0;
    }

    default void rest() {
    }
}
