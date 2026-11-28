package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class ExerciseCatalogPanel extends JPanel {
    private final ExerciseCatalogTableModel tableModel;
    private final JTable exerciseTable;

    public ExerciseCatalogPanel(
            ExerciseCatalog catalog,
            ExerciseCatalogController controller
    ) {
        super(new BorderLayout(0, 8));

        JLabel messageLabel = new JLabel(" ");

        // E1-08: table listing the catalog exercises, inside a scroll pane
        tableModel = new ExerciseCatalogTableModel(catalog, controller);
        exerciseTable = new JTable(tableModel);
        exerciseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        exerciseTable.setFillsViewportHeight(true);
        JScrollPane tableScrollPane = new JScrollPane(exerciseTable);
        tableScrollPane.setPreferredSize(new Dimension(520, 90));

        // E1-08: message shown while the catalog has no exercises
        JLabel emptyCatalogLabel = new JLabel("No exercises in the catalog");
        emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0);
        // E1-13: the message follows the catalog, so no screen has to update it by hand
        catalog.addChangeListener(() -> emptyCatalogLabel.setVisible(tableModel.getRowCount() == 0));

        JButton newButton = new JButton("New");
        newButton.addActionListener(event -> showExerciseDialog(controller, null, messageLabel));

        JButton editButton = new JButton("Edit");
        editButton.setVisible(false);
        editButton.addActionListener(event -> {
            RehabilitationExercise selected = getSelectedExercise();
            if (selected == null) {
                messageLabel.setText("Select an exercise to edit");
            } else {
                showExerciseDialog(controller, selected, messageLabel);
            }
        });

        // E1-10: "Delete" button, removes the selected exercise after a confirmation
        JButton deleteButton = new JButton("Delete");
        deleteButton.setVisible(false);
        deleteButton.addActionListener(event -> {
            RehabilitationExercise selected = getSelectedExercise();

            // an exercise used in a protocol cannot be deleted: say so before asking for confirmation
            String blockedReason = controller.getDeleteBlockedReason(selected);
            if (blockedReason != null) {
                messageLabel.setText(blockedReason);
                return;
            }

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
            } else {
                messageLabel.setText(result.errorMessage());
            }
        });

        exerciseTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                RehabilitationExercise selected = getSelectedExercise();
                editButton.setVisible(selected != null);
                deleteButton.setVisible(selected != null);
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        buttons.add(newButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        JPanel catalogActions = new JPanel(new BorderLayout(8, 0));
        catalogActions.add(buttons, BorderLayout.WEST);
        catalogActions.add(messageLabel, BorderLayout.CENTER);

        JPanel catalogList = new JPanel(new BorderLayout(0, 4));
        catalogList.add(tableScrollPane, BorderLayout.CENTER);
        catalogList.add(emptyCatalogLabel, BorderLayout.SOUTH);
        add(catalogList, BorderLayout.CENTER);
        add(catalogActions, BorderLayout.NORTH);
    }

    private void showExerciseDialog(
            ExerciseCatalogController controller,
            RehabilitationExercise exercise,
            JLabel messageLabel
    ) {
        boolean isNew = exercise == null;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), isNew ? "Excercise" : "Edit Exercise",
                Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(createExerciseForm(controller, exercise, saved -> {
            messageLabel.setText((isNew ? "Added: " : "Updated: ") + saved.name());
            dialog.dispose();
        }));
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private JPanel createExerciseForm(
            ExerciseCatalogController controller,
            RehabilitationExercise exercise,
            Consumer<RehabilitationExercise> onExerciseSaved
    ) {
        JTextField nameField = new JTextField(20);
        JComboBox<AnatomicalDistrict> districtBox = new JComboBox<>(AnatomicalDistrict.values());
        JComboBox<ExerciseGoal.Type> goalTypeBox = new JComboBox<>(ExerciseGoal.Type.values());
        JTextField targetField = new JTextField();
        JTextField maxSafeHeartRateField = new JTextField();
        JTextField targetIntensityField = new JTextField();
        if (exercise == null) {
            districtBox.setSelectedIndex(-1);
            goalTypeBox.setSelectedIndex(-1);
        } else {
            nameField.setText(exercise.name());
            districtBox.setSelectedItem(exercise.getAnatomicalDistrict());
            goalTypeBox.setSelectedItem(exercise.getGoal().type());
            targetField.setText(Integer.toString(exercise.getGoal().target()));
            int heartRate = exercise.getMaxSafeHeartRateBpm();
            if (heartRate != 0) {
                maxSafeHeartRateField.setText(Integer.toString(heartRate));
            }
            targetIntensityField.setText(Integer.toString(exercise.getTargetIntensity()));
        }

        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 8));
        fields.add(new JLabel("Name"));
        fields.add(nameField);
        fields.add(new JLabel("District"));
        fields.add(districtBox);
        fields.add(new JLabel("Goal type"));
        fields.add(goalTypeBox);
        fields.add(new JLabel("Target (seconds or repetitions)"));
        fields.add(targetField);
        fields.add(new JLabel("Maximum safe heart rate (BPM)"));
        fields.add(maxSafeHeartRateField);
        fields.add(new JLabel("Target intensity (0-10)"));
        fields.add(targetIntensityField);

        JTextArea feedback = new JTextArea(2, 20);
        feedback.setFont(UIManager.getFont("Label.font"));
        feedback.setEditable(false);
        feedback.setFocusable(false);
        feedback.setOpaque(false);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        JButton submitButton = new JButton("Save");
        submitButton.addActionListener(event -> {
            String name = nameField.getText();
            var district = (AnatomicalDistrict) districtBox.getSelectedItem();
            var goalType = (ExerciseGoal.Type) goalTypeBox.getSelectedItem();
            String target = targetField.getText();
            String heartRate = maxSafeHeartRateField.getText();
            String intensity = targetIntensityField.getText();
            var result = exercise == null
                    ? controller.tryCreateExercise(name, district, goalType, target, heartRate, intensity)
                    : controller.tryUpdateExercise(exercise, name, district, goalType, target, heartRate, intensity);
            if (result.isSuccess()) {
                onExerciseSaved.accept(result.exercise());
            } else {
                feedback.setText(result.errorMessage());
            }
        });

        JPanel actions = new JPanel(new BorderLayout(10, 0));
        actions.add(feedback, BorderLayout.CENTER);
        actions.add(submitButton, BorderLayout.EAST);
        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        form.add(fields, BorderLayout.CENTER);
        form.add(actions, BorderLayout.SOUTH);
        return form;
    }

    private RehabilitationExercise getSelectedExercise() {
        int row = exerciseTable.getSelectedRow();
        return row < 0 ? null : tableModel.getExerciseAt(exerciseTable.convertRowIndexToModel(row));
    }
}
