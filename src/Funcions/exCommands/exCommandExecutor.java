package Funcions.exCommands;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.Predicate;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;

public class exCommandExecutor {
    private final Deque<exCommandInterface> undoStack = new ArrayDeque<>();
    private final Deque<exCommandInterface> redoStack = new ArrayDeque<>();
    private final ReadOnlyBooleanWrapper canUndo = new ReadOnlyBooleanWrapper();
    private final ReadOnlyBooleanWrapper canRedo = new ReadOnlyBooleanWrapper();

    public void execute(exCommandInterface command) {
        Objects.requireNonNull(command, "command").execute();
        undoStack.push(command);
        redoStack.clear();
        updateAvailability();
    }

    public ReadOnlyBooleanProperty canUndoProperty() {
        return canUndo.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty canRedoProperty() {
        return canRedo.getReadOnlyProperty();
    }

    public void removeDeletedInstances(Predicate<exCommandInterface> matches) {
        undoStack.removeIf(matches);
        redoStack.removeIf(matches);
        updateAvailability();
    }

    public boolean undo() {
        exCommandInterface command = undoStack.peek();
        if (command == null) {
            return false;
        }

        command.undo();
        undoStack.pop();
        redoStack.push(command);
        updateAvailability();
        return true;
    }

    public boolean redo() {
        exCommandInterface command = redoStack.peek();
        if (command == null) {
            return false;
        }

        command.redo();
        redoStack.pop();
        undoStack.push(command);
        updateAvailability();
        return true;
    }

    private void updateAvailability() {
        canUndo.set(!undoStack.isEmpty());
        canRedo.set(!redoStack.isEmpty());
    }
}
