package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;

import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class RehabApplication {

    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final ExerciseCatalogController controller = new ExerciseCatalogController(catalog);

    private void show() {
        // creation form fields
        JTextField nameField = new JTextField(20);

        JComboBox<AnatomicalDistrict> districtBox = new JComboBox<>(AnatomicalDistrict.values());
        districtBox.setSelectedIndex(-1);

        JComboBox<ExerciseGoal.Type> goalTypeBox = new JComboBox<>(ExerciseGoal.Type.values());
        goalTypeBox.setSelectedIndex(-1);

        JTextField targetField = new JTextField(20);

        // feedback shown to the user after each creation attempt
        JLabel messageLabel = new JLabel(" ");

        // table listing the catalog exercises, inside a scroll pane
        ExerciseCatalogTableModel tableModel = new ExerciseCatalogTableModel(catalog, controller);
        JTable exerciseTable = new JTable(tableModel);
        JScrollPane tableScrollPane = new JScrollPane(exerciseTable);
        tableScrollPane.setPreferredSize(new Dimension(520, 160));

        // message shown while the catalog has no exercises
        JLabel emptyCatalogLabel = new JLabel("No exercises in the catalog");
        emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0);

        // "Create" button, calls the controller and shows its result
        JButton createButton = new JButton("Create");
        createButton.addActionListener(event -> {
            ExerciseCatalogController.CreationResult result = controller.tryCreateExercise(
                    nameField.getText(),
                    (AnatomicalDistrict) districtBox.getSelectedItem(),
                    (ExerciseGoal.Type) goalTypeBox.getSelectedItem(),
                    targetField.getText());

            if (result.isSuccess()) {
                messageLabel.setText("Created: " + result.exercise().name());
                nameField.setText("");
                districtBox.setSelectedIndex(-1);
                goalTypeBox.setSelectedIndex(-1);
                targetField.setText("");
                controller.clearHeartRateInput();
                // Task 6: show the new exercise in the table and hide the "empty" message
                tableModel.refresh();
                emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0);
            } else {
                messageLabel.setText(result.errorMessage());
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.add(new JLabel("Name"));
        form.add(nameField);
        form.add(new JLabel("District"));
        form.add(districtBox);
        form.add(new JLabel("Goal type"));
        form.add(goalTypeBox);
        form.add(new JLabel("Target (seconds or repetitions)"));
        form.add(targetField);

        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        root.add(form);
        root.add(controller.getMaxSafeHeartRateInput());
        root.add(createButton);
        root.add(messageLabel);
        root.add(tableScrollPane);
        root.add(emptyCatalogLabel);

        JFrame frame = new JFrame("Create a catalog exercise");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(root);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RehabApplication().show());
    }
}
