package Organization;

import Exercise.RehabilitationExercise;
import medsim.ClinicalProfileType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Protocols {
    private final List<TherapyProtocol> protocols = new ArrayList<>();

    public TherapyProtocol createProtocol(String name) {
        return addProtocol(new TherapyProtocol(name));
    }

    public TherapyProtocol createProtocol(String name, ClinicalProfileType targetProfile) {
        return addProtocol(new TherapyProtocol(name, targetProfile));
    }

    private TherapyProtocol addProtocol(TherapyProtocol protocol) {
        if (containsName(protocol.name())) {
            throw new IllegalArgumentException(
                    "A therapy protocol named \"" + protocol.name() + "\" already exists"
            );
        }

        protocols.add(protocol);
        return protocol;
    }

    public List<TherapyProtocol> getProtocols() {
        return Collections.unmodifiableList(protocols);
    }

    public boolean removeProtocol(TherapyProtocol protocol) {
        return protocols.remove(protocol);
    }

    // E1-11: the protocols that contain this exact exercise, in creation order
    public List<TherapyProtocol> findProtocolsUsing(RehabilitationExercise exercise) {
        return protocols.stream()
                .filter(protocol -> protocol.getExercises().stream().anyMatch(existing -> existing == exercise))
                .toList();
    }

    private boolean containsName(String name) {
        return protocols.stream().anyMatch(existing -> existing.name().equalsIgnoreCase(name));
    }
}
