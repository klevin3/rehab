package Funcions.exCommands;

import Exercise.RehabilitationExercise;

public interface exCommandInterface {
    RehabilitationExercise exercise();

    //Applies the command for the first time.
    void execute();

    //Reverses the most recent application of the command
    void undo();

    //Reapplies the original change after it has been undone
    void redo();
}
