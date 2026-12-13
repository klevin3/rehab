package Funcions.exCommands;

public interface exCommandInterface {
    //Applies the command for the first time.
    void execute();

    //Reverses the most recent application of the command
    void undo();

    //Reapplies the original change after it has been undone
    void redo();
}
