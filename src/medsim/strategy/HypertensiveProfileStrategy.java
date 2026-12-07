package medsim.strategy;

import medsim.ClinicalProfileType;
import medsim.PatientProfileParameters;

/** Illustrative simulation parameters for the hypertensive profile; blood pressure is not modeled. */
public final class HypertensiveProfileStrategy implements PatientProfileStrategy {
    private static final PatientProfileParameters PARAMETERS = new PatientProfileParameters(
            76.0, 98.5, 10.0, 0.10, 0.045, 0.10, 0.08, 0.07, 0.016, -0.025, 0.7);

    @Override
    public ClinicalProfileType type() {
        return ClinicalProfileType.HYPERTENSIVE;
    }

    @Override
    public PatientProfileParameters parameters() {
        return PARAMETERS;
    }
}
