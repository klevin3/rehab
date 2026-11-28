package ui;

import Exercise.AnatomicalDistrict;
import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;
import Session.SessionContext;
import medsim.ClinicalProfileType;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class RehabApplication {

    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final Protocols protocols = new Protocols();
    private final ExerciseCatalogController controller = new ExerciseCatalogController(catalog, protocols);
    private final ProtocolEditorController protocolController =
            new ProtocolEditorController(protocols, catalog);
    private final SessionMonitorController sessionMonitorController = new SessionMonitorController();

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
        exerciseTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane tableScrollPane = new JScrollPane(exerciseTable);
        tableScrollPane.setPreferredSize(new Dimension(520, 160));

        JLabel selectedExerciseLabel = new JLabel("Select an exercise from the catalog to prepare it for a session.");
        JLabel sessionPreparationLabel = new JLabel("Choose a patient profile to prepare the session.");
        JLabel sessionStatusValue = new JLabel("Idle");
        JLabel sessionProtocolValue = new JLabel("None");
        JLabel sessionExerciseValue = new JLabel("None");
        JLabel sessionProfileValue = new JLabel("None");
        JLabel telemetryStatusValue = new JLabel("Not running");
        JPanel sessionMonitorPanel = new JPanel(new GridLayout(0, 2, 10, 5));
        sessionMonitorPanel.setBorder(BorderFactory.createTitledBorder("Session Monitor"));
        sessionMonitorPanel.add(new JLabel("Status"));
        sessionMonitorPanel.add(sessionStatusValue);
        sessionMonitorPanel.add(new JLabel("Protocol"));
        sessionMonitorPanel.add(sessionProtocolValue);
        sessionMonitorPanel.add(new JLabel("Exercise"));
        sessionMonitorPanel.add(sessionExerciseValue);
        sessionMonitorPanel.add(new JLabel("Patient profile"));
        sessionMonitorPanel.add(sessionProfileValue);
        sessionMonitorPanel.add(new JLabel("Telemetry simulation"));
        sessionMonitorPanel.add(telemetryStatusValue);
        JComboBox<ClinicalProfileType> patientProfileBox =
                new JComboBox<>(ClinicalProfileType.values());
        patientProfileBox.setSelectedIndex(-1);
        JButton prepareSessionButton = new JButton("Prepare single-exercise session");
        prepareSessionButton.setEnabled(false);
        JButton startSessionButton = new JButton("Start exercise");
        startSessionButton.setEnabled(false);
        Timer telemetryTimer = new Timer(1000, event -> sessionMonitorController.advanceTelemetry(1));
        JComboBox<TherapyProtocol> protocolToStartBox = new JComboBox<>();
        for (TherapyProtocol protocol : protocolController.getProtocols()) {
            protocolToStartBox.addItem(protocol);
        }
        JLabel selectedProtocolLabel = new JLabel("No protocol selected");
        JButton prepareProtocolSessionButton = new JButton("Prepare protocol session");
        prepareProtocolSessionButton.setEnabled(false);
        prepareSessionButton.addActionListener(event -> {
            RehabilitationExercise selectedExercise = sessionMonitorController.getSelectedExercise();
            ClinicalProfileType profile = (ClinicalProfileType) patientProfileBox.getSelectedItem();
            if (selectedExercise == null) {
                sessionPreparationLabel.setText("Select an exercise from the catalog first.");
                return;
            }
            if (profile == null) {
                sessionPreparationLabel.setText("Select a patient profile first.");
                return;
            }

            SessionContext session = sessionMonitorController.prepareSession(profile, System.nanoTime());
            sessionPreparationLabel.setText("Session prepared. Press Start exercise when ready.");
            sessionStatusValue.setText("Prepared");
            sessionProtocolValue.setText("None");
            sessionExerciseValue.setText(session.getPreparedExercise().name());
            sessionProfileValue.setText(session.getProfileType().toString());
            telemetryStatusValue.setText("Waiting for session start");
            prepareSessionButton.setEnabled(false);
            startSessionButton.setEnabled(true);
        });

        startSessionButton.addActionListener(event -> {
            try {
                SessionContext session = sessionMonitorController.startSession();
                sessionPreparationLabel.setText("Exercise started.");
                sessionStatusValue.setText("In progress");
                sessionExerciseValue.setText(session.getActiveExercise().name());
                sessionProfileValue.setText(session.getProfileType().toString());
                telemetryStatusValue.setText("Running");
                TherapyProtocol activeProtocol = session.getPreparedProtocol();
                if (activeProtocol != null) {
                    sessionStatusValue.setText("Protocol in progress");
                    sessionProtocolValue.setText(activeProtocol.name());
                    sessionPreparationLabel.setText(
                            "Started protocol " + activeProtocol.name()
                                    + "; current exercise: " + session.getActiveExercise().name());
                    protocolToStartBox.setEnabled(false);
                    prepareProtocolSessionButton.setEnabled(false);
                } else {
                    sessionProtocolValue.setText("None");
                }
                telemetryTimer.start();
                startSessionButton.setEnabled(false);
                exerciseTable.setEnabled(false);
                patientProfileBox.setEnabled(false);
            } catch (IllegalStateException exception) {
                sessionPreparationLabel.setText(exception.getMessage());
            }
        });

        exerciseTable.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            int selectedViewRow = exerciseTable.getSelectedRow();
            if (selectedViewRow < 0) {
                sessionMonitorController.clearSelectedExercise();
                selectedExerciseLabel.setText("Select an exercise from the catalog to prepare it for a session.");
                sessionPreparationLabel.setText("Choose an exercise and patient profile to prepare the session.");
                prepareSessionButton.setEnabled(false);
                startSessionButton.setEnabled(false);
                if (!sessionMonitorController.isSessionRunning()) {
                    sessionStatusValue.setText("Idle");
                    sessionProtocolValue.setText("None");
                    sessionExerciseValue.setText("None");
                    sessionProfileValue.setText("None");
                    telemetryStatusValue.setText("Not running");
                }
                return;
            }

            int selectedModelRow = exerciseTable.convertRowIndexToModel(selectedViewRow);
            RehabilitationExercise selectedExercise = tableModel.getExerciseAt(selectedModelRow);
            sessionMonitorController.selectExercise(selectedExercise);
            nameField.setText(selectedExercise.name());
            districtBox.setSelectedItem(selectedExercise.getAnatomicalDistrict());
            goalTypeBox.setSelectedItem(selectedExercise.getGoal().type());
            targetField.setText(Integer.toString(selectedExercise.getGoal().target()));
            controller.loadHeartRateLimitForEdit(selectedExercise);
            controller.loadTargetIntensityForEdit(selectedExercise);
            selectedExerciseLabel.setText("Selected for session: " + selectedExercise.name());
            if (!sessionMonitorController.isSessionRunning()) {
                sessionPreparationLabel.setText("Choose a patient profile to prepare the session.");
                sessionStatusValue.setText("Not started");
                sessionProtocolValue.setText("None");
                sessionExerciseValue.setText(selectedExercise.name());
                sessionProfileValue.setText("None");
                telemetryStatusValue.setText("Not running");
                prepareSessionButton.setEnabled(true);
                startSessionButton.setEnabled(false);
            }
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
        root.add(selectedExerciseLabel);
        root.add(new JLabel("Patient profile for the session"));
        root.add(patientProfileBox);
        root.add(prepareSessionButton);
        root.add(startSessionButton);
        root.add(sessionPreparationLabel);
        root.add(sessionMonitorPanel);

        JPanel protocolForm = new JPanel(new GridLayout(0, 2, 10, 10));
        protocolForm.setBorder(BorderFactory.createTitledBorder("Create a therapy protocol"));

        DefaultListModel<TherapyProtocol> availableProtocolsModel = new DefaultListModel<>();
        for (TherapyProtocol protocol : protocolController.getProtocols()) {
            availableProtocolsModel.addElement(protocol);
        }
        JList<TherapyProtocol> availableProtocolsList = new JList<>(availableProtocolsModel);
        availableProtocolsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        availableProtocolsList.setVisibleRowCount(4);
        JScrollPane availableProtocolsScrollPane = new JScrollPane(availableProtocolsList);
        availableProtocolsScrollPane.setPreferredSize(new Dimension(260, 90));
        JLabel emptyProtocolsLabel = new JLabel("No therapy protocols available");
        emptyProtocolsLabel.setVisible(availableProtocolsModel.isEmpty());
        JLabel protocolDeletionSelectionLabel = new JLabel("No protocol selected for deletion");
        JLabel protocolMessageLabel = new JLabel(" ");
        JButton deleteProtocolButton = new JButton("Delete selected protocol");
        deleteProtocolButton.setEnabled(false);
        availableProtocolsList.addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            TherapyProtocol selectedProtocol = availableProtocolsList.getSelectedValue();
            protocolController.selectProtocolForDeletion(selectedProtocol);
            protocolDeletionSelectionLabel.setText(selectedProtocol == null
                    ? "No protocol selected for deletion"
                    : "Selected for deletion: " + selectedProtocol.name());
            deleteProtocolButton.setEnabled(selectedProtocol != null);
        });
        Runnable refreshProtocolViews = () -> {
            TherapyProtocol selectedForStarting =
                    (TherapyProtocol) protocolToStartBox.getSelectedItem();
            if (!protocolController.getProtocols().contains(selectedForStarting)) {
                selectedForStarting = null;
            }

            availableProtocolsModel.clear();
            for (TherapyProtocol protocol : protocolController.getProtocols()) {
                availableProtocolsModel.addElement(protocol);
            }
            protocolToStartBox.removeAllItems();
            for (TherapyProtocol protocol : protocolController.getProtocols()) {
                protocolToStartBox.addItem(protocol);
            }
            if (selectedForStarting != null) {
                protocolToStartBox.setSelectedItem(selectedForStarting);
            }
            availableProtocolsList.clearSelection();
            emptyProtocolsLabel.setVisible(protocolController.getProtocols().isEmpty());
        };
        deleteProtocolButton.addActionListener(event -> {
            TherapyProtocol selectedProtocol = protocolController.getSelectedProtocolForDeletion();
            if (selectedProtocol == null) {
                protocolMessageLabel.setText("Select a protocol before deleting it.");
                return;
            }
            if (sessionMonitorController.isProtocolInUse(selectedProtocol)) {
                protocolMessageLabel.setText(
                        "Cannot delete a protocol with a prepared or running session.");
                JOptionPane.showMessageDialog(
                        null,
                        "This protocol is being used by a prepared or running session.",
                        "Protocol in use",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            int confirmation = JOptionPane.showConfirmDialog(
                    null,
                    "Are you sure you want to delete the protocol \"" + selectedProtocol.name() + "\"?",
                    "Confirm protocol deletion",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirmation == JOptionPane.YES_OPTION) {
                if (protocolController.deleteSelectedProtocol()) {
                    refreshProtocolViews.run();
                    protocolMessageLabel.setText("Deleted protocol: " + selectedProtocol.name());
                } else {
                    protocolMessageLabel.setText("The selected protocol is no longer available.");
                }
            } else {
                protocolMessageLabel.setText("Protocol deletion canceled.");
            }
        });

        JTextField protocolNameField = new JTextField(20);
        JComboBox<ClinicalProfileType> targetProfileBox = new JComboBox<>(ClinicalProfileType.values());
        targetProfileBox.setSelectedIndex(-1);
        // runs when a protocol is chosen, and again after an exercise is added to it
        Runnable onProtocolSelected = () -> {
            TherapyProtocol selectedProtocol = (TherapyProtocol) protocolToStartBox.getSelectedItem();
            if (selectedProtocol == null) {
                sessionMonitorController.clearSelectedProtocol();
                selectedProtocolLabel.setText("No protocol selected");
                prepareProtocolSessionButton.setEnabled(false);
            } else {
                sessionMonitorController.selectProtocol(selectedProtocol);
                String startError = sessionMonitorController.getSelectedProtocolStartError();
                selectedProtocolLabel.setText(startError == null
                        ? "Selected protocol: " + selectedProtocol.name() + " — ready to start"
                        : selectedProtocol.name() + " cannot start: " + startError);
                prepareProtocolSessionButton.setEnabled(sessionMonitorController.canStartSelectedProtocol());
            }
            startSessionButton.setEnabled(false);
        };
        protocolToStartBox.addActionListener(event -> onProtocolSelected.run());
        prepareProtocolSessionButton.addActionListener(event -> {
            try {
                SessionContext session = sessionMonitorController.prepareProtocolSession(System.nanoTime());
                sessionPreparationLabel.setText("Protocol session prepared. Press Start when ready.");
                sessionStatusValue.setText("Protocol prepared");
                sessionProtocolValue.setText(session.getPreparedProtocol().name());
                sessionExerciseValue.setText("Ready (" + session.getPreparedExercises().size() + " exercises)");
                sessionProfileValue.setText(session.getProfileType().toString());
                telemetryStatusValue.setText("Waiting for session start");
                prepareProtocolSessionButton.setEnabled(false);
                startSessionButton.setEnabled(true);
            } catch (IllegalStateException exception) {
                selectedProtocolLabel.setText(exception.getMessage());
            }
        });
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
                availableProtocolsModel.addElement(result.protocol());
                emptyProtocolsLabel.setVisible(false);
                protocolToStartBox.addItem(result.protocol());
                protocolToStartBox.setSelectedItem(result.protocol());
            } else {
                protocolMessageLabel.setText(result.errorMessage());
            }
        });

        protocolForm.add(new JLabel("Protocol name"));
        protocolForm.add(protocolNameField);
        protocolForm.add(new JLabel("Available therapy protocols"));
        protocolForm.add(availableProtocolsScrollPane);
        protocolForm.add(new JLabel("Deletion selection"));
        protocolForm.add(protocolDeletionSelectionLabel);
        protocolForm.add(new JLabel(""));
        protocolForm.add(deleteProtocolButton);
        protocolForm.add(new JLabel(""));
        protocolForm.add(emptyProtocolsLabel);
        protocolForm.add(new JLabel("Target patient profile"));
        protocolForm.add(targetProfileBox);
        protocolForm.add(new JLabel("Protocol to start"));
        protocolForm.add(protocolToStartBox);
        protocolForm.add(new JLabel(""));
        protocolForm.add(selectedProtocolLabel);
        protocolForm.add(prepareProtocolSessionButton);
        protocolForm.add(createProtocolButton);
        protocolForm.add(protocolMessageLabel);
        root.add(protocolForm);

        // E1-11: exercises of the selected protocol, in insertion order
        DefaultListModel<RehabilitationExercise> protocolExercisesModel = new DefaultListModel<>();
        JList<RehabilitationExercise> protocolExercisesList = new JList<>(protocolExercisesModel);
        JScrollPane protocolExercisesScrollPane = new JScrollPane(protocolExercisesList);
        protocolExercisesScrollPane.setPreferredSize(new Dimension(520, 100));

        Runnable refreshProtocolExercises = () -> {
            protocolExercisesModel.clear();
            TherapyProtocol shown = (TherapyProtocol) protocolToStartBox.getSelectedItem();
            if (shown != null) {
                protocolExercisesModel.addAll(shown.getExercises());
            }
        };
        protocolToStartBox.addActionListener(event -> refreshProtocolExercises.run());

        // E1-11: adds the exercise selected in the catalog table to the selected protocol
        JButton addExerciseToProtocolButton = new JButton("Add selected catalog exercise to protocol");
        addExerciseToProtocolButton.addActionListener(event -> {
            TherapyProtocol targetProtocol = (TherapyProtocol) protocolToStartBox.getSelectedItem();
            int exerciseRow = exerciseTable.getSelectedRow();
            RehabilitationExercise exerciseToAdd = exerciseRow < 0 ? null : tableModel.getExerciseAt(exerciseRow);

            ProtocolEditorController.AddExerciseResult addResult =
                    protocolController.tryAddExerciseToProtocol(targetProtocol, exerciseToAdd);

            if (addResult.isSuccess()) {
                protocolMessageLabel.setText(
                        "Added " + addResult.exercise().name() + " to " + targetProtocol.name());
                refreshProtocolExercises.run();
                // the protocol may now be ready to start, so refresh its start state
                onProtocolSelected.run();
            } else {
                protocolMessageLabel.setText(addResult.errorMessage());
            }
        });

        // E1-12: removes the exercise selected in the protocol list; the catalog is not changed
        JButton removeExerciseFromProtocolButton = new JButton("Remove selected from protocol");
        removeExerciseFromProtocolButton.addActionListener(event -> {
            TherapyProtocol sourceProtocol = (TherapyProtocol) protocolToStartBox.getSelectedItem();

            ProtocolEditorController.RemoveExerciseResult removeResult =
                    protocolController.tryRemoveExerciseFromProtocol(
                            sourceProtocol, protocolExercisesList.getSelectedIndex());

            if (removeResult.isSuccess()) {
                protocolMessageLabel.setText(
                        "Removed " + removeResult.exercise().name() + " from " + sourceProtocol.name());
                refreshProtocolExercises.run();
                // the protocol may no longer be ready to start, so refresh its start state
                onProtocolSelected.run();
            } else {
                protocolMessageLabel.setText(removeResult.errorMessage());
            }
        });

        JPanel protocolExercisesPanel = new JPanel(new BorderLayout());
        protocolExercisesPanel.setBorder(BorderFactory.createTitledBorder("Exercises in the selected protocol"));
        JPanel protocolExerciseButtons = new JPanel();
        protocolExerciseButtons.add(addExerciseToProtocolButton);
        protocolExerciseButtons.add(removeExerciseFromProtocolButton);
        protocolExercisesPanel.add(protocolExerciseButtons, BorderLayout.NORTH);
        protocolExercisesPanel.add(protocolExercisesScrollPane, BorderLayout.CENTER);
        root.add(protocolExercisesPanel);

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
