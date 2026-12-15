package Funcions.prCommands;

import Organization.TherapyModule;
import Organization.TherapyProtocol;
import java.util.Objects;

/** Removes one whole therapy module and supports undo and redo. */
public final class prRemoveModuleCommand implements prCommandInterface {
    private final TherapyProtocol protocol;
    private final TherapyModule module;
    private TherapyProtocol.ModuleRemoval removal;

    public prRemoveModuleCommand(TherapyProtocol protocol, TherapyModule module) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.module = Objects.requireNonNull(module, "module");
    }

    @Override
    public void execute() {
        removal = protocol.removeModuleForUndo(module);
    }

    @Override
    public void undo() {
        if (removal == null) {
            throw new IllegalStateException("The module has not been removed.");
        }
        removal.restore().run();
        removal = null;
    }

    @Override
    public void redo() {
        execute();
    }

    @Override
    public int firstAffectedIndexOnUndo() {
        return removal == null ? -1 : removal.exerciseIndex();
    }

    @Override
    public int firstAffectedIndexOnRedo() {
        if (removal == null) {
            return -1;
        }
        int exerciseIndex = 0;
        for (var component : protocol.getComponents()) {
            if (component == module) {
                return exerciseIndex;
            }
            exerciseIndex += component.getExercises().size();
        }
        return -1;
    }
}
