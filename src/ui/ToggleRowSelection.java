package ui;

import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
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
                if (isInsideButton(event.getTarget(), row)) {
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

    private static boolean isInsideButton(Object target, TableRow<?> row) {
        Object current = target;
        while (current instanceof Node node && node != row) {
            if (node instanceof ButtonBase) {
                return true;
            }
            current = node.getParent();
        }
        return false;
    }
}
