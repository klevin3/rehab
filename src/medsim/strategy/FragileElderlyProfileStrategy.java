package medsim.strategy;

import medsim.ClinicalProfileType;
import medsim.PatientProfileParameters;

/** Strategy parameters for the supplied fragile elderly profile. */
public final class FragileElderlyProfileStrategy implements PatientProfileStrategy {
    private static final PatientProfileParameters PARAMETERS = new PatientProfileParameters(
            68.0, 98.5, 6.5, 0.05, 0.03, 0.22, 0.06, 0.06, 0.024, -0.025, 0.6);

    @Override
    public ClinicalProfileType type() {
        return ClinicalProfileType.FRAGILE_ELDERLY;
    }

    @Override
    public PatientProfileParameters parameters() {
        return PARAMETERS;
    }
}
