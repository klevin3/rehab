package Funcions.commands;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.Predicate;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;

public class commandExecutor {
    private final Deque<commandInterface> undoStack = new ArrayDeque<>();
    private final Deque<commandInterface> redoStack = new ArrayDeque<>();
    private final ReadOnlyBooleanWrapper canUndo = new ReadOnlyBooleanWrapper();
    private final ReadOnlyBooleanWrapper canRedo = new ReadOnlyBooleanWrapper();

    public void execute(commandInterface command) {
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

    public void removeDeletedInstances(Predicate<commandInterface> matches) {
        undoStack.removeIf(matches);
        redoStack.removeIf(matches);
        updateAvailability();
    }

    public boolean undo() {
        commandInterface command = undoStack.peek();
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
        commandInterface command = redoStack.peek();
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
