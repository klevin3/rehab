package ui.session;

import Exercise.RehabilitationExercise;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Bounds;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.PopupWindow.AnchorLocation;
import javafx.stage.Screen;
import ui.ExerciseCatalogController;

/** Search field and catalog suggestions for the last row of the exercise table. */
final class SessionExercisePicker extends VBox {
    private static final double SUGGESTION_HEIGHT = 145;
    private static final double FIELD_GAP = 3;
    private final TextField search = new TextField();
    private final ListView<RehabilitationExercise> choices = new ListView<>();
    private final Popup suggestions = new Popup();
    private final ChangeListener<RehabilitationExercise> selectionListener;

    SessionExercisePicker(ObservableList<RehabilitationExercise> exercises,
                          ObjectProperty<RehabilitationExercise> selection) {
        super(3);
        var matches = new FilteredList<>(exercises);
        search.setPromptText("Search exercises");
        search.setAccessibleText("Search exercises by name or district");
        search.setMinWidth(0);
        search.textProperty().addListener((observable, old, text) -> {
            var selected = selection.get();
            if (selected != null && selected.name().equals(text)) {
                suggestions.hide();
                return;
            }
            if (selected != null) {
                selection.set(null);
            }
            String query = text.strip().toLowerCase(Locale.ROOT);
            matches.setPredicate(exercise -> label(exercise).toLowerCase(Locale.ROOT).contains(query));
            choices.getSelectionModel().clearSelection();
            if (search.isFocused()) {
                showSuggestions();
            }
        });
        search.setOnMouseClicked(event -> {
            if (selection.get() == null) {
                showSuggestions();
            }
        });

        choices.setItems(matches);
        choices.setAccessibleText("Matching exercises");
        choices.setPrefWidth(260);
        choices.setMinHeight(0);
        choices.setPlaceholder(new Label("No matching exercises"));
        choices.setCellFactory(list -> {
            var cell = new ListCell<RehabilitationExercise>() {
                @Override
                protected void updateItem(RehabilitationExercise exercise, boolean empty) {
                    super.updateItem(exercise, empty);
                    setText(empty || exercise == null ? null : label(exercise));
                }
            };
            cell.setOnMouseClicked(event -> {
                if (!cell.isEmpty()) {
                    selection.set(cell.getItem());
                    suggestions.hide();
                }
            });
            return cell;
        });
        search.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DOWN) {
                showSuggestions();
                choices.getSelectionModel().selectNext();
                choices.scrollTo(choices.getSelectionModel().getSelectedIndex());
                event.consume();
            } else if (suggestions.isShowing() && event.getCode() == KeyCode.UP) {
                choices.getSelectionModel().selectPrevious();
                choices.scrollTo(choices.getSelectionModel().getSelectedIndex());
                event.consume();
            } else if (suggestions.isShowing() && event.getCode() == KeyCode.ENTER) {
                var choice = choices.getSelectionModel().getSelectedItem();
                if (choice == null && !matches.isEmpty()) {
                    choice = matches.get(0);
                }
                if (choice != null) {
                    selection.set(choice);
                    suggestions.hide();
                }
                event.consume();
            } else if (event.getCode() == KeyCode.TAB) {
                suggestions.hide();
            }
        });
        suggestions.getContent().add(choices);
        suggestions.setAutoHide(true);
        suggestions.setConsumeAutoHidingEvents(false);
        sceneProperty().addListener((observable, old, scene) -> {
            if (scene == null) {
                suggestions.hide();
            }
        });

        selectionListener = (observable, old, exercise) -> {
            if (exercise != null) {
                search.setText(exercise.name());
                suggestions.hide();
            } else if (old != null && old.name().equals(search.getText())) {
                search.clear();
                suggestions.hide();
            }
        };
        selection.addListener(new WeakChangeListener<>(selectionListener));
        if (selection.get() != null) {
            search.setText(selection.get().name());
        }

        Tooltip clinicalDetails = new Tooltip();
        clinicalDetails.setWrapText(true);
        clinicalDetails.setMaxWidth(320);
        clinicalDetails.textProperty().bind(Bindings.createStringBinding(() -> {
            var exercise = selection.get();
            if (exercise == null) {
                return "";
            }
            return exercise.getClinicalTagsDescription();
        }, selection));
        search.tooltipProperty().bind(Bindings.createObjectBinding(
                () -> selection.get() == null ? null : clinicalDetails, selection));
        getChildren().add(search);
    }

    private void showSuggestions() {
        Bounds bounds = search.localToScreen(search.getBoundsInLocal());
        if (bounds == null) {
            return;
        }
        var screens = Screen.getScreensForRectangle(bounds.getMinX(), bounds.getMinY(),
                bounds.getWidth(), bounds.getHeight());
        var area = (screens.isEmpty() ? Screen.getPrimary() : screens.get(0)).getVisualBounds();
        double below = area.getMaxY() - bounds.getMaxY() - FIELD_GAP;
        double above = bounds.getMinY() - area.getMinY() - FIELD_GAP;
        boolean openAbove = below < SUGGESTION_HEIGHT && above > below;
        choices.setPrefHeight(Math.min(SUGGESTION_HEIGHT, Math.max(0, openAbove ? above : below)));
        suggestions.setAnchorLocation(openAbove ? AnchorLocation.WINDOW_BOTTOM_LEFT : AnchorLocation.WINDOW_TOP_LEFT);
        double y = openAbove ? bounds.getMinY() - FIELD_GAP : bounds.getMaxY() + FIELD_GAP;
        if (suggestions.isShowing()) {
            suggestions.setAnchorX(bounds.getMinX());
            suggestions.setAnchorY(y);
        } else {
            suggestions.show(search, bounds.getMinX(), y);
        }
    }

    private static String label(RehabilitationExercise exercise) {
        return exercise.name() + " · " + ExerciseCatalogController.formatDistrict(exercise.getAnatomicalDistrict());
    }
}
