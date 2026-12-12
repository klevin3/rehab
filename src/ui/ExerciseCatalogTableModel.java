package ui;

import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import java.util.Objects;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class ExerciseCatalogTableModel {
    private static final String[] COLUMN_NAMES = {
            "Name", "District", "Goal", "Intensity", "Max heart rate", "Clinical tags"
    };

    private final ExerciseCatalog catalog;
    private final ExerciseCatalogController controller;
    private final ObservableList<RehabilitationExercise> rows = FXCollections.observableArrayList();
    private final ObservableList<RehabilitationExercise> readOnlyRows = FXCollections.unmodifiableObservableList(rows);

    public ExerciseCatalogTableModel(ExerciseCatalog catalog, ExerciseCatalogController controller) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.controller = Objects.requireNonNull(controller, "controller");
        refresh();
        catalog.addChangeListener(this::refresh);
    }

    public ObservableList<RehabilitationExercise> getRows() {
        return readOnlyRows;
    }

    public int getRowCount() {
        return rows.size();
    }

    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    public void refresh() {
        rows.setAll(catalog.getExercises());
    }

    public RehabilitationExercise getExerciseAt(int row) {
        return rows.get(row);
    }

    public String getValueAt(int row, int column) {
        return getCell(getExerciseAt(row), column);
    }

    String getCell(RehabilitationExercise exercise, int column) {
        return controller.getExerciseRow(exercise)[column];
    }
}
