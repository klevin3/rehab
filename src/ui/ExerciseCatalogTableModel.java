package ui;

import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;

import java.util.Objects;
import javax.swing.table.AbstractTableModel;

public class ExerciseCatalogTableModel extends AbstractTableModel {

    // table columns, in display order
    private static final String[] COLUMN_NAMES = {
            "Name", "District", "Goal", "Intensity", "Max heart rate"
    };

    private final ExerciseCatalog catalog;
    private final ExerciseCatalogController controller;

    public ExerciseCatalogTableModel(ExerciseCatalog catalog, ExerciseCatalogController controller) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.controller = Objects.requireNonNull(controller, "controller");
        // E1-13: the table redraws itself whenever the catalog changes
        catalog.addChangeListener(this::refresh);
    }

    //  one row per catalog exercise, in insertion order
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

    // tell the table the catalog changed, so it redraws its rows
    public void refresh() {
        fireTableDataChanged();
    }

    // the exercise shown in a table row
    public RehabilitationExercise getExerciseAt(int row) {
        return catalog.getExercises().get(row);
    }

    // cell text, formatted by the controller
    @Override
    public Object getValueAt(int row, int column) {
        return controller.getExerciseRow(getExerciseAt(row))[column];
    }
}
