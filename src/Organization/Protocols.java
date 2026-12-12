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
        requireUniqueName(protocol.name(), null);
        protocols.add(protocol);
        return protocol;
    }

    public void renameProtocol(TherapyProtocol protocol, String name) {
        if (!protocols.contains(protocol)) {
            throw new IllegalArgumentException("The protocol does not exist");
        }

        String normalized = TherapyProtocol.normalizeName(name);
        requireUniqueName(normalized, protocol);
        protocol.setName(normalized);
    }

    private void requireUniqueName(String name, TherapyProtocol renamedProtocol) {
        if (protocols.stream().anyMatch(existing ->
                existing != renamedProtocol && existing.name().equalsIgnoreCase(name))) {
            throw new IllegalArgumentException(
                    "A therapy protocol named \"" + name + "\" already exists"
            );
        }
    }

    public List<TherapyProtocol> getProtocols() {
        return Collections.unmodifiableList(protocols);
    }

    public boolean removeProtocol(TherapyProtocol protocol) {
        if (!protocols.remove(protocol)) {
            return false;
        }
        protocol.getExercises().forEach(RehabilitationExercise::removePrescriptionRecord);
        return true;
    }

    // E1-11: the protocols that contain this exact exercise, in creation order
    public List<TherapyProtocol> findProtocolsUsing(RehabilitationExercise exercise) {
        return protocols.stream()
                .filter(protocol -> protocol.getExercises().stream().anyMatch(existing -> existing == exercise))
                .toList();
    }
}
