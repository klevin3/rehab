package Organization;

import java.util.Objects;

/** A named therapy protocol. */
public record TherapyProtocol(String name) {
    public TherapyProtocol {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Protocol name must not be empty or blank");
        }
        name = name.strip();
    }
}
