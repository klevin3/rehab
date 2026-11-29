package ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.layout.StackPane;

/** Small clipboard illustration used beside empty catalog and protocol messages. */
final class EmptyStateIllustration {
    private EmptyStateIllustration() {
    }

    static Node create() {
        Color teal = Color.web("#0F766E");
        Color paleTeal = Color.web("#F1F7F5");
        Color border = Color.web("#B7D3D0");
        Color lineColor = Color.web("#9BBEB8");

        Rectangle sheet = new Rectangle(8, 7, 43, 49);
        sheet.setArcWidth(9);
        sheet.setArcHeight(9);
        sheet.setFill(paleTeal);
        sheet.setStroke(border);
        sheet.setStrokeWidth(2);

        Rectangle clip = new Rectangle(20, 3, 19, 10);
        clip.setArcWidth(5);
        clip.setArcHeight(5);
        clip.setFill(teal);

        Group rows = new Group();
        for (int y : new int[] {24, 35, 46}) {
            Circle bullet = new Circle(18, y, 2.5, Color.web("#D99070"));
            Line rule = new Line(25, y, y == 35 ? 41 : 45, y);
            rule.setStroke(lineColor);
            rule.setStrokeWidth(3.5);
            rule.setStrokeLineCap(StrokeLineCap.ROUND);
            rows.getChildren().addAll(bullet, rule);
        }

        Circle addBadge = new Circle(53, 47, 14, teal);
        Line horizontal = new Line(47, 47, 59, 47);
        Line vertical = new Line(53, 41, 53, 53);
        for (Line line : new Line[] {horizontal, vertical}) {
            line.setStroke(Color.WHITE);
            line.setStrokeWidth(3);
            line.setStrokeLineCap(StrokeLineCap.ROUND);
        }

        Group illustration = new Group(sheet, clip, rows, addBadge, horizontal, vertical);
        illustration.setScaleX(0.74);
        illustration.setScaleY(0.74);
        StackPane sizedGraphic = new StackPane(illustration);
        sizedGraphic.setMinSize(48, 48);
        sizedGraphic.setPrefSize(48, 48);
        sizedGraphic.setMaxSize(48, 48);
        return sizedGraphic;
    }
}
