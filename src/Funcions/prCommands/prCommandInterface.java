package Funcions.prCommands;

/** A command that changes the exercise sequence of a protocol. */
public interface prCommandInterface {
    void execute();

    void undo();

    void redo();

    /** Returns the first exercise position affected by undo, or -1 if the position is no longer valid. */
    int firstAffectedIndexOnUndo();

    /** Returns the first exercise position affected by redo, or -1 if the position is no longer valid. */
    int firstAffectedIndexOnRedo();
}
