package medsim.strategy;

import medsim.ClinicalProfileType;
import medsim.PatientProfileParameters;

/** Strategy parameters for the supplied athletic patient profile. */
public final class AthleticProfileStrategy implements PatientProfileStrategy {
    private static final PatientProfileParameters PARAMETERS = new PatientProfileParameters(
            58.0, 98.5, 8.5, 0.08, 0.10, 0.05, 0.15, 0.15, 0.008, -0.06, 0.4);

    @Override
    public ClinicalProfileType type() {
        return ClinicalProfileType.ATHLETIC;
    }

    @Override
    public PatientProfileParameters parameters() {
        return PARAMETERS;
    }
}
