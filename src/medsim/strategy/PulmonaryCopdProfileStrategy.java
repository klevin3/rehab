package medsim.strategy;

import medsim.ClinicalProfileType;
import medsim.PatientProfileParameters;

/** Strategy parameters for the supplied pulmonary COPD profile. */
public final class PulmonaryCopdProfileStrategy implements PatientProfileStrategy {
    private static final PatientProfileParameters PARAMETERS = new PatientProfileParameters(
            78.0, 95.0, 9.5, 0.09, 0.045, 0.75, 0.07, 0.04, 0.020, -0.03, 0.8);

    @Override
    public ClinicalProfileType type() {
        return ClinicalProfileType.PULMONARY_COPD;
    }

    @Override
    public PatientProfileParameters parameters() {
        return PARAMETERS;
    }
}
