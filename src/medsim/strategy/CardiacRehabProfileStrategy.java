package medsim.strategy;

import medsim.ClinicalProfileType;
import medsim.PatientProfileParameters;

/** Strategy parameters for the supplied cardiac rehabilitation profile. */
public final class CardiacRehabProfileStrategy implements PatientProfileStrategy {
    private static final PatientProfileParameters PARAMETERS = new PatientProfileParameters(
            72.0, 98.5, 11.5, 0.12, 0.035, 0.18, 0.08, 0.08, 0.018, -0.03, 0.7);

    @Override
    public ClinicalProfileType type() {
        return ClinicalProfileType.CARDIAC_REHAB;
    }

    @Override
    public PatientProfileParameters parameters() {
        return PARAMETERS;
    }
}
