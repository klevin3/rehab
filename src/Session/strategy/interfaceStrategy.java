package Session.strategy;

import medsim.TelemetrySample;

public interface interfaceStrategy {
    default String columnLabel() {
        return "";
    }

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

    default int getRestSeconds() {
        return 0;
    }

    default void rest() {
    }

    default int getLoop() {
        return 0;
    }

    default void loop() {
    }
}
