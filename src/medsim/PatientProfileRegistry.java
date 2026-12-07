package medsim;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;
import medsim.strategy.AthleticProfileStrategy;
import medsim.strategy.CardiacRehabProfileStrategy;
import medsim.strategy.FragileElderlyProfileStrategy;
import medsim.strategy.HypertensiveProfileStrategy;
import medsim.strategy.PatientProfileStrategy;
import medsim.strategy.PulmonaryCopdProfileStrategy;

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
        registry.register(new AthleticProfileStrategy());
        registry.register(new CardiacRehabProfileStrategy());
        registry.register(new FragileElderlyProfileStrategy());
        registry.register(new PulmonaryCopdProfileStrategy());
        registry.register(new HypertensiveProfileStrategy());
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

}
