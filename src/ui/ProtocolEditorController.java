package ui;

import Organization.Protocols;
import Organization.TherapyProtocol;

import java.util.Objects;

public class ProtocolEditorController {
    private final Protocols protocols;

    public ProtocolEditorController() {
        this(new Protocols());
    }

    public ProtocolEditorController(Protocols protocols) {
        this.protocols = Objects.requireNonNull(protocols, "protocols");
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
            return new CreationResult(null, exception.getMessage());
        }
    }
}
