package ui.session;

import java.util.Locale;
import java.util.function.Function;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableValue;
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

    // Creates the telemetry summary and binds each reading to the latest sample.
    TelemetryPanel(ObservableValue<TelemetrySample> sample) {
        setText("Telemetry");
        setCollapsible(false);

        bindReading(heartRate, sample, value -> String.format(Locale.ROOT, "%.1f BPM", value.getHeartRateBpm()));
        bindReading(oxygenSaturation, sample, value -> String.format(Locale.ROOT, "%.1f%%", value.getSpo2Percentage()));
        bindReading(fatigue, sample, value -> String.format(Locale.ROOT, "%.2f / 10", value.getFatigueIndex()));
        bindReading(pain, sample, value -> value.getPainScore() + " / 10");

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

    // Places a reading label and its value in one column.
    private VBox reading(String caption, Label value) {
        Label label = new Label(caption);
        label.setWrapText(true);
        value.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        return new VBox(4, label, value);
    }

    // Formats each incoming reading and shows a dash until a sample is available.
    private void bindReading(Label label, ObservableValue<TelemetrySample> sample,
                             Function<TelemetrySample, String> format) {
        label.textProperty().bind(Bindings.createStringBinding(() -> {
            TelemetrySample value = sample.getValue();
            return value == null ? "—" : format.apply(value);
        }, sample));
    }
}
