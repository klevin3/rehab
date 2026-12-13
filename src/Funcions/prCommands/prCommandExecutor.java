package Funcions.prCommands;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

public class prCommandExecutor {
    private final Deque<prCommandInterface> undoStack = new ArrayDeque<>();
    private final Deque<prCommandInterface> redoStack = new ArrayDeque<>();
    private final ReadOnlyBooleanWrapper undoStackNotEmpty = new ReadOnlyBooleanWrapper();
    private final ReadOnlyBooleanWrapper redoStackNotEmpty = new ReadOnlyBooleanWrapper();
    private final ReadOnlyObjectWrapper<prCommandInterface> nextUndoCommand = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyObjectWrapper<prCommandInterface> nextRedoCommand = new ReadOnlyObjectWrapper<>();

    public void execute(prCommandInterface command) {
        prCommandInterface operation = Objects.requireNonNull(command, "command");
        operation.execute();
        if (!operation.isNoOp()) {
            undoStack.push(operation);
            redoStack.clear();
        }
        updateAvailability();
    }

    public ReadOnlyBooleanProperty isUndoStackNotEmptyProperty() {
        return undoStackNotEmpty.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty isRedoStackNotEmptyProperty() {
        return redoStackNotEmpty.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<prCommandInterface> nextUndoCommandProperty() {
        return nextUndoCommand.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<prCommandInterface> nextRedoCommandProperty() {
        return nextRedoCommand.getReadOnlyProperty();
    }

    public void clear() {
        undoStack.clear();
        redoStack.clear();
        updateAvailability();
    }

    public boolean undo() {
        prCommandInterface command = undoStack.peek();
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
        prCommandInterface command = redoStack.peek();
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
        nextUndoCommand.set(undoStack.peek());
        nextRedoCommand.set(redoStack.peek());
        undoStackNotEmpty.set(!undoStack.isEmpty());
        redoStackNotEmpty.set(!redoStack.isEmpty());
    }
}
