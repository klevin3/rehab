package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class RehabApplication extends Application {

    private final ExerciseCatalogController controller = new ExerciseCatalogController(new ExerciseCatalog());

    @Override
    public void start(Stage stage) {
        // Task 8: creation form fields
        TextField nameField = new TextField();
        nameField.setPromptText("Exercise name");

        ComboBox<AnatomicalDistrict> districtBox = new ComboBox<>();
        districtBox.getItems().addAll(AnatomicalDistrict.values());
        districtBox.setPromptText("Select a district");

        ComboBox<ExerciseGoal.Type> goalTypeBox = new ComboBox<>();
        goalTypeBox.getItems().addAll(ExerciseGoal.Type.values());
        goalTypeBox.setPromptText("Select a goal type");

        TextField targetField = new TextField();
        targetField.setPromptText("Seconds or repetitions");

        // Task 8: feedback shown to the user after each creation attempt
        Label messageLabel = new Label();

        // Task 8: "Create" button, calls the controller and shows its result
        Button createButton = new Button("Create");
        createButton.setOnAction(event -> {
            ExerciseCatalogController.CreationResult result = controller.createExercise(
                    nameField.getText(),
                    districtBox.getValue(),
                    goalTypeBox.getValue(),
                    targetField.getText());

            if (result.isSuccess()) {
                messageLabel.setText("Created: " + result.exercise().name());
                nameField.clear();
                districtBox.setValue(null);
                goalTypeBox.setValue(null);
                targetField.clear();
            } else {
                messageLabel.setText(result.errorMessage());
            }
        });

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Name"), nameField);
        form.addRow(1, new Label("District"), districtBox);
        form.addRow(2, new Label("Goal type"), goalTypeBox);
        form.addRow(3, new Label("Target"), targetField);

        VBox root = new VBox(15, form, createButton, messageLabel);
        root.setPadding(new Insets(20));

        stage.setTitle("Create a catalog exercise");
        stage.setScene(new Scene(root, 380, 280));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
