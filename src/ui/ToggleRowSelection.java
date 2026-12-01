package ui;

import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/** Makes a selected table row toggle off when clicked again. */
final class ToggleRowSelection {
    private ToggleRowSelection() {
    }

    static <T> void install(TableView<T> table) {
        table.setRowFactory(view -> {
            TableRow<T> row = new TableRow<>();
            row.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
                if (event.getButton() != MouseButton.PRIMARY || event.getClickCount() != 1 || row.isEmpty()) {
                    return;
                }
                if (table.getSelectionModel().getSelectedItem() == row.getItem()) {
                    table.getSelectionModel().clearSelection(row.getIndex());
                } else {
                    table.getSelectionModel().select(row.getIndex());
                }
                // Prevent TableView's default press handler from immediately toggling it again.
                event.consume();
            });
            return row;
        });
    }
}
