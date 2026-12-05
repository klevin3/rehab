package medsim;

import java.util.Objects;

/** A named, immutable patient-profile strategy backed by validated parameters. */
public record PatientProfileDefinition(
        ClinicalProfileType type,
        PatientProfileParameters parameters
) implements PatientProfileStrategy {
    public PatientProfileDefinition {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(parameters, "parameters");
    }
}
