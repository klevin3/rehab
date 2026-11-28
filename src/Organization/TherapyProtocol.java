package Organization;

import medsim.ClinicalProfileType;

import java.util.Objects;

/** A named therapy protocol. */
public class TherapyProtocol {
    private final String name;
    private ClinicalProfileType targetProfile;

    public TherapyProtocol(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Protocol name must not be empty or blank");
        }
        this.name = name.strip();
    }

    public TherapyProtocol(String name, ClinicalProfileType targetProfile) {
        this(name);
        setTargetProfile(targetProfile);
    }

    public String name() {
        return name;
    }

    public ClinicalProfileType getTargetProfile() {
        return targetProfile;
    }

    public void setTargetProfile(ClinicalProfileType targetProfile) {
        this.targetProfile = Objects.requireNonNull(targetProfile, "targetProfile");
    }
}
