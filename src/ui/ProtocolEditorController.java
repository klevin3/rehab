package ui;

import Organization.Protocols;
import Organization.TherapyProtocol;
import medsim.ClinicalProfileType;

import java.util.List;
import java.util.Objects;

public class ProtocolEditorController {
    private final Protocols protocols;
    private TherapyProtocol selectedProtocolForDeletion;

    public ProtocolEditorController() {
        this(new Protocols());
    }

    public ProtocolEditorController(Protocols protocols) {
        this.protocols = Objects.requireNonNull(protocols, "protocols");
    }

    public List<TherapyProtocol> getProtocols() {
        return protocols.getProtocols();
    }

    public void selectProtocolForDeletion(TherapyProtocol protocol) {
        if (protocol != null && !protocols.getProtocols().contains(protocol)) {
            throw new IllegalArgumentException("The selected protocol is not available");
        }
        selectedProtocolForDeletion = protocol;
    }

    public TherapyProtocol getSelectedProtocolForDeletion() {
        return selectedProtocolForDeletion;
    }

    public boolean deleteSelectedProtocol() {
        if (selectedProtocolForDeletion == null) {
            return false;
        }
        boolean removed = protocols.removeProtocol(selectedProtocolForDeletion);
        if (removed) {
            selectedProtocolForDeletion = null;
        }
        return removed;
    }

    public record CreationResult(TherapyProtocol protocol, String errorMessage) {
        public boolean isSuccess() {
            return protocol != null;
        }
    }

    public CreationResult tryCreateProtocol(String name) {
        try {
            return new CreationResult(protocols.createProtocol(name), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    public CreationResult tryCreateProtocol(String name, ClinicalProfileType targetProfile) {
        if (targetProfile == null) {
            return failure("Select a target patient profile");
        }

        try {
            return new CreationResult(protocols.createProtocol(name, targetProfile), null);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return failure(exception.getMessage());
        }
    }

    private CreationResult failure(String message) {
        return new CreationResult(null, message);
    }
}
