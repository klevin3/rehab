package Session.strategy;

import medsim.TelemetrySample;

public interface interfaceStrategy {
    default void setTrigger(TelemetrySample sample, int maxSafeHeartRateBpm) {
    }

    default void checkTrigger() {
        resetTrigger();
    }

    default void resetTrigger() {
    }

    default boolean supportsRest() {
        return false;
    }

    default int restSeconds() {
        return 0;
    }

    default void rest() {
    }
}
