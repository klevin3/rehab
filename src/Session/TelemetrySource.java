package Session;

import medsim.TelemetrySample;

public interface TelemetrySource {
    // Returns the current sample without advancing simulated time
    TelemetrySample getCurrentSample();

    //Advances simulated time and returns the updated sample.
    TelemetrySample step(int deltaSeconds, int exerciseIntensity, boolean isResting);
}
