package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;

import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public class RehabApplication {

    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final ExerciseCatalogController controller = new ExerciseCatalogController(catalog);
    private final ProtocolEditorController protocolController = new ProtocolEditorController();

    private void show() {
        // Task 8: creation form fields
        JTextField nameField = new JTextField(20);

        JComboBox<AnatomicalDistrict> districtBox = new JComboBox<>(AnatomicalDistrict.values());
        districtBox.setSelectedIndex(-1);

        JComboBox<ExerciseGoal.Type> goalTypeBox = new JComboBox<>(ExerciseGoal.Type.values());
        goalTypeBox.setSelectedIndex(-1);

        JTextField targetField = new JTextField(20);

        // Task 8: feedback shown to the user after each creation attempt
        JLabel messageLabel = new JLabel(" ");

        // E1-08: table listing the catalog exercises, inside a scroll pane
        ExerciseCatalogTableModel tableModel = new ExerciseCatalogTableModel(catalog, controller);
        JTable exerciseTable = new JTable(tableModel);
        JScrollPane tableScrollPane = new JScrollPane(exerciseTable);
        tableScrollPane.setPreferredSize(new Dimension(520, 160));

        // E1-09: selecting a row loads that exercise into the form fields
        exerciseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        exerciseTable.getSelectionModel().addListSelectionListener(event -> {
            int row = exerciseTable.getSelectedRow();
            if (event.getValueIsAdjusting() || row < 0) {
                return;
            }
            RehabilitationExercise selected = tableModel.getExerciseAt(row);
            nameField.setText(selected.name());
            districtBox.setSelectedItem(selected.getAnatomicalDistrict());
            goalTypeBox.setSelectedItem(selected.getGoal().type());
            targetField.setText(Integer.toString(selected.getGoal().target()));
            controller.loadHeartRateLimitForEdit(selected);
            controller.loadTargetIntensityForEdit(selected);
        });

        // E1-08: message shown while the catalog has no exercises
        JLabel emptyCatalogLabel = new JLabel("No exercises in the catalog");
        emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0);

        // empties every form field, used after a successful create or save
        Runnable clearForm = () -> {
            nameField.setText("");
            districtBox.setSelectedIndex(-1);
            goalTypeBox.setSelectedIndex(-1);
            targetField.setText("");
            controller.clearHeartRateInput();
            controller.clearTargetIntensityInput();
        };

        // Task 8: "Create" button, calls the controller and shows its result
        JButton createButton = new JButton("Create");
        createButton.addActionListener(event -> {
            ExerciseCatalogController.CreationResult result = controller.tryCreateExercise(
                    nameField.getText(),
                    (AnatomicalDistrict) districtBox.getSelectedItem(),
                    (ExerciseGoal.Type) goalTypeBox.getSelectedItem(),
                    targetField.getText());

            if (result.isSuccess()) {
                messageLabel.setText("Created: " + result.exercise().name());
                clearForm.run();
                // E1-08: show the new exercise in the table and hide the "empty" message
                tableModel.refresh();
                emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0);
            } else {
                messageLabel.setText(result.errorMessage());
            }
        });

        // E1-09: "Save" button, writes the form values to the selected exercise
        JButton saveButton = new JButton("Save");
        saveButton.addActionListener(event -> {
            int row = exerciseTable.getSelectedRow();
            RehabilitationExercise selected = row < 0 ? null : tableModel.getExerciseAt(row);

            ExerciseCatalogController.CreationResult result = controller.tryUpdateExercise(
                    selected,
                    nameField.getText(),
                    (AnatomicalDistrict) districtBox.getSelectedItem(),
                    (ExerciseGoal.Type) goalTypeBox.getSelectedItem(),
                    targetField.getText());

            if (result.isSuccess()) {
                messageLabel.setText("Updated: " + result.exercise().name());
                clearForm.run();
                // redraw the row with the new values
                tableModel.refresh();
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
        root.add(controller.getTargetIntensityInput());
        // E1-10: "Delete" button, removes the selected exercise after a confirmation
        JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(event -> {
            int row = exerciseTable.getSelectedRow();
            RehabilitationExercise selected = row < 0 ? null : tableModel.getExerciseAt(row);

            // with no selection, skip the dialog: the controller reports the missing selection
            if (selected != null) {
                int answer = JOptionPane.showConfirmDialog(
                        exerciseTable,
                        "Delete \"" + selected.name() + "\" from the catalog?",
                        "Delete exercise",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (answer != JOptionPane.YES_OPTION) {
                    return;
                }
            }

            ExerciseCatalogController.CreationResult result = controller.tryDeleteExercise(selected);

            if (result.isSuccess()) {
                messageLabel.setText("Deleted: " + result.exercise().name());
                clearForm.run();
                // remove the row and show the "empty" message if no exercise is left
                tableModel.refresh();
                emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0);
            } else {
                messageLabel.setText(result.errorMessage());
            }
        });

        JPanel buttons = new JPanel();
        buttons.add(createButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);
        root.add(buttons);
        root.add(messageLabel);
        root.add(tableScrollPane);
        root.add(emptyCatalogLabel);

        JPanel protocolForm = new JPanel(new GridLayout(0, 2, 10, 10));
        protocolForm.setBorder(BorderFactory.createTitledBorder("Create a therapy protocol"));

        JTextField protocolNameField = new JTextField(20);
        JLabel protocolMessageLabel = new JLabel(" ");
        JButton createProtocolButton = new JButton("Create protocol");
        createProtocolButton.addActionListener(event -> {
            ProtocolEditorController.CreationResult result =
                    protocolController.tryCreateProtocol(protocolNameField.getText());

            if (result.isSuccess()) {
                protocolMessageLabel.setText("Created: " + result.protocol().name());
                protocolNameField.setText("");
            } else {
                protocolMessageLabel.setText(result.errorMessage());
            }
        });

        protocolForm.add(new JLabel("Protocol name"));
        protocolForm.add(protocolNameField);
        protocolForm.add(createProtocolButton);
        protocolForm.add(protocolMessageLabel);
        root.add(protocolForm);

        JFrame frame = new JFrame("Rehabilitation session manager");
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
