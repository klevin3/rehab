package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Organization.ExerciseCatalog;
import medsim.ClinicalProfileType;

import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class RehabApplication {

    private final ExerciseCatalogController controller = new ExerciseCatalogController(new ExerciseCatalog());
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
                nameField.setText("");
                districtBox.setSelectedIndex(-1);
                goalTypeBox.setSelectedIndex(-1);
                targetField.setText("");
                controller.clearHeartRateInput();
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

        JPanel protocolForm = new JPanel(new GridLayout(0, 2, 10, 10));
        protocolForm.setBorder(BorderFactory.createTitledBorder("Create a therapy protocol"));

        JTextField protocolNameField = new JTextField(20);
        JComboBox<ClinicalProfileType> targetProfileBox = new JComboBox<>(ClinicalProfileType.values());
        targetProfileBox.setSelectedIndex(-1);
        JLabel protocolMessageLabel = new JLabel(" ");
        JButton createProtocolButton = new JButton("Create protocol");
        createProtocolButton.addActionListener(event -> {
            ProtocolEditorController.CreationResult result =
                    protocolController.tryCreateProtocol(
                            protocolNameField.getText(),
                            (ClinicalProfileType) targetProfileBox.getSelectedItem());

            if (result.isSuccess()) {
                protocolMessageLabel.setText("Created: " + result.protocol().name());
                protocolNameField.setText("");
                targetProfileBox.setSelectedIndex(-1);
            } else {
                protocolMessageLabel.setText(result.errorMessage());
            }
        });

        protocolForm.add(new JLabel("Protocol name"));
        protocolForm.add(protocolNameField);
        protocolForm.add(new JLabel("Target patient profile"));
        protocolForm.add(targetProfileBox);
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
