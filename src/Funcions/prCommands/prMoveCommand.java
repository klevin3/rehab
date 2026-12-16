package Funcions.prCommands;

import Exercise.RehabilitationExercise;
import Organization.TherapyModule;
import Organization.TherapyProtocol;
import Protocol.ProtocolComponent;
import java.util.List;
import java.util.Objects;

/** Moves a standalone exercise occurrence or a complete module in a protocol. */
public final class prMoveCommand implements prCommandInterface {
    private final TherapyProtocol protocol;
    private final int fromIndex;
    private final int toIndex;
    private final int componentCount;
    private final ProtocolComponent component;

    public prMoveCommand(TherapyProtocol protocol, int fromIndex, int toIndex) {
        this.protocol = Objects.requireNonNull(protocol, "protocol");
        this.fromIndex = fromIndex;
        this.toIndex = toIndex;
        var components = protocol.getComponents();
        componentCount = components.size();
        if (fromIndex < 0 || fromIndex >= componentCount || toIndex < 0 || toIndex >= componentCount
                || fromIndex == toIndex) {
            throw new IllegalArgumentException("Choose a different position for the exercise.");
        }
        if (!(components.get(fromIndex) instanceof RehabilitationExercise)
                && !(components.get(fromIndex) instanceof TherapyModule)) {
            throw new IllegalArgumentException("Select an exercise or module to move.");
        }
        component = components.get(fromIndex);
    }

    @Override
    public void execute() {
        move(fromIndex, toIndex);
    }

    @Override
    public void undo() {
        move(toIndex, fromIndex);
    }

    @Override
    public void redo() {
        execute();
    }

    @Override
    public int firstAffectedIndexOnUndo() {
        return firstAffectedIndex(toIndex);
    }

    @Override
    public int firstAffectedIndexOnRedo() {
        return firstAffectedIndex(fromIndex);
    }

    private int firstAffectedIndex(int currentIndex) {
        var components = protocol.getComponents();
        if (!matches(components, currentIndex)) {
            return -1;
        }
        int first = Math.min(fromIndex, toIndex);
        int exerciseIndex = 0;
        for (int i = 0; i < first; i++) {
            exerciseIndex += components.get(i).getExercises().size();
        }
        return exerciseIndex;
    }

    private void move(int from, int to) {
        if (!matches(protocol.getComponents(), from)) {
            throw new IllegalArgumentException("The protocol order changed. Reopen the editor and try again.");
        }
        if (component instanceof TherapyModule module) {
            protocol.moveModule(module, to);
        } else {
            protocol.moveStandaloneExercise(from, to);
        }
    }

    private boolean matches(List<ProtocolComponent> components, int currentIndex) {
        return components.size() == componentCount && components.get(currentIndex) == component;
    }
}
