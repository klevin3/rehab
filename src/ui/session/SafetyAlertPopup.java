package ui.session;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Application-wide modal presentation of a safety pause. */
public final class SafetyAlertPopup extends StackPane {
    private final Label title = new Label();
    private final Label message = new Label();

    public SafetyAlertPopup(Runnable onEnd, Runnable onConfirm) {
        setAlignment(Pos.CENTER);
        setPickOnBounds(true);
        getStyleClass().add("safety-alert-overlay");
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Label icon = new Label("!");
        icon.getStyleClass().add("safety-alert-icon");
        icon.setAccessibleText("Safety warning");
        title.getStyleClass().add("safety-alert-title");
        message.getStyleClass().add("safety-alert-message");
        message.setWrapText(true);
        VBox alertText = new VBox(4, title, message);
        HBox.setHgrow(alertText, javafx.scene.layout.Priority.ALWAYS);
        HBox messageRow = new HBox(12, icon, alertText);
        messageRow.setAlignment(Pos.CENTER_LEFT);

        Button end = new Button("End session");
        end.getStyleClass().add("safety-alert-end-button");
        end.setAccessibleText("End the safety-paused session");
        end.setOnAction(event -> onEnd.run());
        Button confirm = new Button("Confirm safety resume");
        confirm.getStyleClass().add("safety-alert-confirm-button");
        confirm.setAccessibleText("Clinician confirms resuming the safety-paused session");
        confirm.setOnAction(event -> onConfirm.run());
        HBox buttons = new HBox(8, end, confirm);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(18, messageRow, buttons);
        card.getStyleClass().add("safety-alert-card");
        card.setMaxWidth(560);
        card.setPrefSize(560, javafx.scene.layout.Region.USE_COMPUTED_SIZE);
        getChildren().add(card);
        setVisible(false);
        setManaged(false);
    }

    public void render(SafetyAlertPresentation presentation) {
        title.setText(presentation.title());
        message.setText(presentation.message());
        setVisible(presentation.visible());
        setManaged(presentation.visible());
    }
}
