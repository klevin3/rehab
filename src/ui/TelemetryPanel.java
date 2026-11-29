package ui;

import java.util.Locale;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import medsim.TelemetrySample;

final class TelemetryPanel extends TitledPane {
    private final Label heartRate = new Label("—");
    private final Label oxygenSaturation = new Label("—");
    private final Label fatigue = new Label("—");
    private final Label pain = new Label("—");

    TelemetryPanel() {
        setText("Telemetry");
        setCollapsible(false);

        GridPane readings = new GridPane();
        readings.setHgap(12);
        for (int index = 0; index < 4; index++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(25);
            readings.getColumnConstraints().add(column);
        }
        readings.addRow(0,
                reading("Heart rate", heartRate),
                reading("Oxygen saturation", oxygenSaturation),
                reading("Fatigue", fatigue),
                reading("Pain score", pain));
        setContent(readings);
    }

    private VBox reading(String caption, Label value) {
        Label label = new Label(caption);
        label.setWrapText(true);
        value.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        return new VBox(4, label, value);
    }

    void updateSample(TelemetrySample sample) {
        heartRate.setText(String.format(Locale.ROOT, "%.1f BPM", sample.getHeartRateBpm()));
        oxygenSaturation.setText(String.format(Locale.ROOT, "%.1f%%", sample.getSpo2Percentage()));
        fatigue.setText(String.format(Locale.ROOT, "%.2f / 10", sample.getFatigueIndex()));
        pain.setText(sample.getPainScore() + " / 10");
    }

    void clearSample() {
        heartRate.setText("—");
        oxygenSaturation.setText("—");
        fatigue.setText("—");
        pain.setText("—");
    }
}
