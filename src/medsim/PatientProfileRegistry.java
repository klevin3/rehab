package medsim;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;

/** Registry mapping profile identifiers to their independent response strategies. */
public final class PatientProfileRegistry {
    private final EnumMap<ClinicalProfileType, PatientProfileStrategy> profiles =
            new EnumMap<>(ClinicalProfileType.class);

    /** Creates an empty registry for custom profile sets. */
    public PatientProfileRegistry() {
    }

    /** Creates a registry containing the supplied profiles and the illustrative hypertensive profile. */
    public static PatientProfileRegistry withBuiltInProfiles() {
        var registry = new PatientProfileRegistry();
        registry.register(definition(ClinicalProfileType.ATHLETIC,
                new PatientProfileParameters(58.0, 98.5, 8.5, 0.08, 0.10,
                        0.05, 0.15, 0.15, 0.008, -0.06, 0.4)));
        registry.register(definition(ClinicalProfileType.CARDIAC_REHAB,
                new PatientProfileParameters(72.0, 98.5, 11.5, 0.12, 0.035,
                        0.18, 0.08, 0.08, 0.018, -0.03, 0.7)));
        registry.register(definition(ClinicalProfileType.FRAGILE_ELDERLY,
                new PatientProfileParameters(68.0, 98.5, 6.5, 0.05, 0.03,
                        0.22, 0.06, 0.06, 0.024, -0.025, 0.6)));
        registry.register(definition(ClinicalProfileType.PULMONARY_COPD,
                new PatientProfileParameters(78.0, 95.0, 9.5, 0.09, 0.045,
                        0.75, 0.07, 0.04, 0.020, -0.03, 0.8)));
        // Simulation-only values; hypertension is a blood-pressure condition and this
        // telemetry model does not measure blood pressure.
        registry.register(definition(ClinicalProfileType.HYPERTENSIVE,
                new PatientProfileParameters(76.0, 98.5, 10.0, 0.10, 0.045,
                        0.10, 0.08, 0.07, 0.016, -0.025, 0.7)));
        return registry;
    }

    /** Registers a profile strategy, rejecting duplicate identifiers. */
    public void register(PatientProfileStrategy profile) {
        Objects.requireNonNull(profile, "profile");
        ClinicalProfileType type = Objects.requireNonNull(profile.type(), "profile type");
        Objects.requireNonNull(profile.parameters(), "profile parameters");
        if (profiles.putIfAbsent(type, profile) != null) {
            throw new IllegalArgumentException("A patient profile is already registered for " + type);
        }
    }

    /** Returns the strategy registered for the requested profile identifier. */
    public PatientProfileStrategy get(ClinicalProfileType type) {
        Objects.requireNonNull(type, "profile type");
        PatientProfileStrategy profile = profiles.get(type);
        if (profile == null) {
            throw new IllegalArgumentException("No patient profile is registered for " + type);
        }
        return profile;
    }

    /** Returns the identifiers currently registered, in enum order. */
    public List<ClinicalProfileType> registeredTypes() {
        var types = new ArrayList<>(profiles.keySet());
        types.sort(Enum::compareTo);
        return List.copyOf(types);
    }

    private static PatientProfileDefinition definition(
            ClinicalProfileType type, PatientProfileParameters parameters
    ) {
        return new PatientProfileDefinition(type, parameters);
    }
}
