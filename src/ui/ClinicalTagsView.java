package ui;

import Exercise.ClinicalTag;
import Exercise.RehabilitationExercise;
import java.util.Collection;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Circle;

/** Renders clinical tags with their assigned color dots and readable labels. */
public final class ClinicalTagsView extends FlowPane {
    public ClinicalTagsView(RehabilitationExercise exercise) {
        this(exercise.getClinicalTags());
        setAccessibleText(exercise.getClinicalTagsDescription());
    }

    public ClinicalTagsView(Collection<ClinicalTag> tags) {
        setHgap(6);
        setVgap(4);
        setAlignment(Pos.CENTER_LEFT);
        getStyleClass().add("clinical-tags-view");

        List<ClinicalTag> orderedTags = java.util.Arrays.stream(ClinicalTag.values())
                .filter(tags::contains)
                .toList();
        if (orderedTags.isEmpty()) {
            Label none = new Label("None");
            none.getStyleClass().add("clinical-tag-none");
            getChildren().add(none);
            setAccessibleText("Clinical tags / contraindications: None");
            return;
        }

        for (ClinicalTag tag : orderedTags) {
            Label label = new Label(tag.displayName());
            label.getStyleClass().add("clinical-tag-label");
            HBox item = new HBox(5, createDot(tag), label);
            item.setAlignment(Pos.CENTER_LEFT);
            item.getStyleClass().add("clinical-tag-item");
            getChildren().add(item);
        }
        setAccessibleRole(AccessibleRole.TEXT);
        setAccessibleText("Clinical tags / contraindications: "
                + String.join(", ", orderedTags.stream().map(ClinicalTag::displayName).toList()));
    }

    public static Circle createDot(ClinicalTag tag) {
        Circle dot = new Circle(4.5);
        dot.getStyleClass().add("clinical-tag-dot");
        dot.getStyleClass().add("clinical-tag-" + tag.name().toLowerCase().replace('_', '-'));
        return dot;
    }
}
