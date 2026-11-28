package Organization;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Protocols {
    private final List<TherapyProtocol> protocols = new ArrayList<>();

    public TherapyProtocol createProtocol(String name) {
        TherapyProtocol protocol = new TherapyProtocol(name);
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

    private boolean containsName(String name) {
        return protocols.stream().anyMatch(existing -> existing.name().equalsIgnoreCase(name));
    }
}
