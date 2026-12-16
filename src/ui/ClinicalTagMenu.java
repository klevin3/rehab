package ui;

import Exercise.ClinicalTag;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Set;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.MenuButton;
import javafx.scene.control.Tooltip;

/** Multi-select clinical tags shared by exercise editing and protocol generation. */
final class ClinicalTagMenu extends MenuButton {
    private final EnumMap<ClinicalTag, CheckMenuItem> choices = new EnumMap<>(ClinicalTag.class);

    ClinicalTagMenu(String prompt) {
        this(prompt, false);
    }

    static ClinicalTagMenu forFilter(String prompt) {
        return new ClinicalTagMenu(prompt, true);
    }

    private ClinicalTagMenu(String prompt, boolean compact) {
        super("None");
        setAccessibleText(prompt);
        setMaxWidth(Double.MAX_VALUE);
        for (ClinicalTag tag : ClinicalTag.values()) {
            CheckMenuItem item = new CheckMenuItem(tag.displayName(), ClinicalTagsView.createDot(tag));
            choices.put(tag, item);
            getItems().add(item);
            item.selectedProperty().addListener((observable, oldValue, selected) -> {
                var tags = selectedTags();
                if (compact) {
                    setText(switch (tags.size()) {
                        case 0 -> "None";
                        case 1 -> tags.iterator().next().displayName();
                        default -> tags.size() + " tags selected";
                    });
                    setGraphic(tags.size() == 1 ? ClinicalTagsView.createDot(tags.iterator().next()) : null);
                    setTooltip(tags.size() > 1 ? new Tooltip(String.join("\n",
                            tags.stream().map(ClinicalTag::displayName).toList())) : null);
                } else {
                    setText(tags.isEmpty() ? "None" : "");
                    setGraphic(tags.isEmpty() ? null : new ClinicalTagsView(tags));
                }
                setAccessibleText(tags.isEmpty() ? prompt : prompt + ": " + tags);
            });
        }
    }

    void disableSelectedIn(ClinicalTagMenu other) {
        choices.forEach((tag, item) -> item.disableProperty().bind(other.choices.get(tag).selectedProperty()));
    }

    void selectTags(Set<ClinicalTag> tags) {
        choices.forEach((tag, item) -> item.setSelected(tags.contains(tag)));
    }

    Set<ClinicalTag> selectedTags() {
        var tags = EnumSet.noneOf(ClinicalTag.class);
        choices.forEach((tag, item) -> {
            if (item.isSelected()) {
                tags.add(tag);
            }
        });
        return tags;
    }
}
