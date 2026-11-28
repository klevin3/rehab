package Session;

import medsim.ClinicalProfileType;
import medsim.PatientTelemetrySimulator;
import medsim.TelemetrySample;

public class PatientTelemetryAdapter implements TelemetrySource {
    private final PatientTelemetrySimulator simulator;

    public PatientTelemetryAdapter(ClinicalProfileType profileType, long seed) {
        this.simulator = new PatientTelemetrySimulator(profileType, seed);
    }

    @Override
    public TelemetrySample getCurrentSample() {
        return simulator.getCurrentSample();
    }

    @Override
    public TelemetrySample step(int deltaSeconds, int exerciseIntensity, boolean isResting) {
        return simulator.step(deltaSeconds, exerciseIntensity, isResting);
    }
}
