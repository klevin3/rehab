package Funcions.prCommands;

import Organization.TherapyProtocol;
import java.util.Objects;

/** Records a module structure change as an atomic protocol snapshot operation. */
public final class prModuleOperationCommand implements prCommandInterface {
    private final TherapyProtocol protocol;
    private final Runnable change;
    private TherapyProtocol.StructureSnapshot before;
    private TherapyProtocol.StructureSnapshot after;
    private boolean noOp;

    public prModuleOperationCommand(TherapyProtocol protocol, Runnable change) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.change = Objects.requireNonNull(change, "change");
    }

    @Override
    public void execute() {
        before = protocol.captureStructure();
        try {
            change.run();
            after = protocol.captureStructure();
            noOp = protocol.hasStructure(before);
        } catch (RuntimeException exception) {
            if (!protocol.hasStructure(before)) {
                protocol.restoreStructure(before);
            }
            throw exception;
        }
    }

    @Override
    public void undo() {
        requireCurrentStructure(after);
        protocol.restoreStructure(before);
    }

    @Override
    public void redo() {
        requireCurrentStructure(before);
        protocol.restoreStructure(after);
    }

    @Override
    public boolean isNoOp() {
        return noOp;
    }

    @Override
    public int firstAffectedIndexOnUndo() {
        return 0;
    }

    @Override
    public int firstAffectedIndexOnRedo() {
        return 0;
    }

    private void requireCurrentStructure(TherapyProtocol.StructureSnapshot expected) {
        if (expected == null || !protocol.hasStructure(expected)) {
            throw new IllegalArgumentException("The protocol changed. Reopen the editor before using history.");
        }
    }
}
