package Funcions.prCommands;

import Organization.TherapyProtocol;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;

/** Keeps a separate undo and redo history for each protocol. */
public class protocolUndoManager {//initialized in HomeDashboard
    private final Map<TherapyProtocol, prCommandExecutor> histories = new IdentityHashMap<>();

    public prCommandExecutor getExecutor(TherapyProtocol protocol) {
        return histories.computeIfAbsent(Objects.requireNonNull(protocol, "protocol"), ignored -> new prCommandExecutor());
    }
}
