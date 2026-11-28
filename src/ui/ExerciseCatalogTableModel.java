package ui;

import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;

import java.util.Objects;
import javax.swing.table.AbstractTableModel;

public class ExerciseCatalogTableModel extends AbstractTableModel {

    // Task 4: table columns, in display order
    private static final String[] COLUMN_NAMES = {
            "Name", "District", "Goal", "Intensity", "Max heart rate"
    };

    private final ExerciseCatalog catalog;
    private final ExerciseCatalogController controller;

    public ExerciseCatalogTableModel(ExerciseCatalog catalog, ExerciseCatalogController controller) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.controller = Objects.requireNonNull(controller, "controller");
    }

    // Task 4: one row per catalog exercise, in insertion order
    @Override
    public int getRowCount() {
        return catalog.getExercises().size();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    // Task 6: tell the table the catalog changed, so it redraws its rows
    public void refresh() {
        fireTableDataChanged();
    }

    // Task 4: cell text, formatted by the controller
    @Override
    public Object getValueAt(int row, int column) {
        RehabilitationExercise exercise = catalog.getExercises().get(row);
        return controller.getExerciseRow(exercise)[column];
    }
}
