package Funcions.exCommands;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.Predicate;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

public class exCommandExecutor {
    private final Deque<exCommandInterface> undoStack = new ArrayDeque<>();
    private final Deque<exCommandInterface> redoStack = new ArrayDeque<>();
    private final ReadOnlyBooleanWrapper undoStackNotEmpty = new ReadOnlyBooleanWrapper();
    private final ReadOnlyBooleanWrapper redoStackNotEmpty = new ReadOnlyBooleanWrapper();
    private final ReadOnlyObjectWrapper<exCommandInterface> nextUndoCommand = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyObjectWrapper<exCommandInterface> nextRedoCommand = new ReadOnlyObjectWrapper<>();

    public void execute(exCommandInterface command) {
        Objects.requireNonNull(command, "command").execute();
        undoStack.push(command);
        redoStack.clear();
        updateAvailability();
    }

    public ReadOnlyBooleanProperty isUndoStackNotEmptyProperty() {
        return undoStackNotEmpty.getReadOnlyProperty();
    }

    public ReadOnlyBooleanProperty isRedoStackNotEmptyProperty() {
        return redoStackNotEmpty.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<exCommandInterface> nextUndoCommandProperty() {
        return nextUndoCommand.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<exCommandInterface> nextRedoCommandProperty() {
        return nextRedoCommand.getReadOnlyProperty();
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
        nextUndoCommand.set(undoStack.peek());
        nextRedoCommand.set(redoStack.peek());
        undoStackNotEmpty.set(!undoStack.isEmpty());
        redoStackNotEmpty.set(!redoStack.isEmpty());
    }
}
