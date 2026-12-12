package Funcions.commands;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.Predicate;

public class commandExecutor {
    private final Deque<commandInterface> undoStack = new ArrayDeque<>();
    private final Deque<commandInterface> redoStack = new ArrayDeque<>();

    public void execute(commandInterface command) {
        Objects.requireNonNull(command, "command").execute();
        undoStack.push(command);
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void removeDeletedInstances(Predicate<commandInterface> matches) {
        undoStack.removeIf(matches);
        redoStack.removeIf(matches);
    }

    public boolean undo() {
        commandInterface command = undoStack.peek();

        command.undo();
        undoStack.pop();
        redoStack.push(command);
        return true;
    }

    public boolean redo() {
        commandInterface command = redoStack.peek();

        command.redo();
        redoStack.pop();
        undoStack.push(command);
        return true;
    }
}
