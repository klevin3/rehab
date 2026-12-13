package Funcions.prCommands;

/** A command that changes the exercise sequence of a protocol. */
public interface prCommandInterface {
    void execute();

    void undo();

    void redo();

    /** Indicates that execute completed without changing the protocol and should not enter history. */
    default boolean isNoOp() {
        return false;
    }

    /** Returns the first exercise position affected by undo, or -1 if the position is no longer valid. */
    int firstAffectedIndexOnUndo();

    /** Returns the first exercise position affected by redo, or -1 if the position is no longer valid. */
    int firstAffectedIndexOnRedo();
}
