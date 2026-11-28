package ui;

import Exercise.ExerciseGoal;
import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.Protocols;
import Organization.TherapyProtocol;
import Session.SessionContext;
import medsim.ClinicalProfileType;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

public class RehabApplication {

    private final ExerciseCatalog catalog = new ExerciseCatalog();
    private final Protocols protocols = new Protocols();
    private final ExerciseCatalogController controller = new ExerciseCatalogController(catalog, protocols);
    private final ProtocolEditorController protocolController =
            new ProtocolEditorController(protocols, catalog);
    private final SessionMonitorController sessionMonitorController = new SessionMonitorController();

    private JPanel createWorkspace(JFrame frame) {
        JLabel sessionStatusValue = new JLabel("Idle");
        JLabel sessionProtocolValue = new JLabel("None");
        JLabel sessionExerciseValue = new JLabel("None");
        JLabel sessionProfileValue = new JLabel("None");
        JLabel telemetryStatusValue = new JLabel("Not running");
        JPanel sessionMonitorPanel = new JPanel(new GridLayout(0, 2, 10, 5));
        sessionMonitorPanel.add(new JLabel("Status"));
        sessionMonitorPanel.add(sessionStatusValue);
        sessionMonitorPanel.add(new JLabel("Protocol"));
        sessionMonitorPanel.add(sessionProtocolValue);
        sessionMonitorPanel.add(new JLabel("Current exercise"));
        sessionMonitorPanel.add(sessionExerciseValue);
        sessionMonitorPanel.add(new JLabel("Patient profile"));
        sessionMonitorPanel.add(sessionProfileValue);
        sessionMonitorPanel.add(new JLabel("Telemetry simulation"));
        sessionMonitorPanel.add(telemetryStatusValue);
        JRadioButton singleMode = new JRadioButton("Single");
        JRadioButton protocolMode = new JRadioButton("Protocol");
        ButtonGroup modes = new ButtonGroup();
        modes.add(singleMode);
        modes.add(protocolMode);

        JComboBox<RehabilitationExercise> exerciseChoices = new JComboBox<>();
        exerciseChoices.getAccessibleContext().setAccessibleName("Single exercise");
        JComboBox<TherapyProtocol> protocolChoices = new JComboBox<>();
        protocolChoices.getAccessibleContext().setAccessibleName("Therapy protocol");
        JComboBox<ClinicalProfileType> patientProfileBox = new JComboBox<>(ClinicalProfileType.values());
        patientProfileBox.setSelectedIndex(-1);
        int selectorHeight = patientProfileBox.getPreferredSize().height;
        exerciseChoices.setPreferredSize(new Dimension(150, selectorHeight));
        protocolChoices.setPreferredSize(new Dimension(150, selectorHeight));
        patientProfileBox.setPreferredSize(new Dimension(145, selectorHeight));
        JLabel patientProfileLabel = new JLabel("Patient profile");
        patientProfileLabel.setLabelFor(patientProfileBox);

        JButton startSessionButton = new JButton("Start");
        DefaultTableModel previewModel = new DefaultTableModel(new String[] {
                "#", "Name", "District", "Goal type", "Target", "Target intensity", "Maximum safe heart rate"
        }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable runPreview = new JTable(previewModel);
        runPreview.setFillsViewportHeight(true);
        runPreview.setPreferredScrollableViewportSize(new Dimension(670, runPreview.getRowHeight() * 7));
        int[] columnWidths = {35, 128, 100, 87, 67, 102, 150};
        for (int column = 0; column < columnWidths.length; column++) {
            runPreview.getColumnModel().getColumn(column).setPreferredWidth(columnWidths[column]);
        }
        runPreview.getAccessibleContext().setAccessibleName("Exercises to run");
        JScrollPane previewScrollPane = new JScrollPane(runPreview);
        previewScrollPane.setBorder(BorderFactory.createTitledBorder("Exercises to run"));
        JTextArea sessionMessage = sessionMessage("");
        Timer telemetryTimer = new Timer(1000, event -> sessionMonitorController.advanceTelemetry(1));

        Runnable updateModeControls = () -> {
            boolean single = singleMode.isSelected();
            boolean protocol = protocolMode.isSelected();
            exerciseChoices.setVisible(single);
            protocolChoices.setVisible(protocol);
            patientProfileLabel.setVisible(single);
            patientProfileBox.setVisible(single);

            var exercise = single ? (RehabilitationExercise) exerciseChoices.getSelectedItem() : null;
            var selectedProtocol = protocol ? (TherapyProtocol) protocolChoices.getSelectedItem() : null;
            boolean hasChoice = exercise != null || selectedProtocol != null;
            boolean running = sessionMonitorController.isSessionRunning();
            startSessionButton.setVisible(hasChoice && !running);
            previewScrollPane.setVisible(hasChoice && !running);
            if (running) {
                return;
            }

            List<RehabilitationExercise> exercisesToRun = exercise == null ? List.of() : List.of(exercise);
            if (selectedProtocol != null) {
                exercisesToRun = selectedProtocol.getExercises();
            }
            previewModel.setRowCount(0);
            int position = 1;
            for (RehabilitationExercise item : exercisesToRun) {
                String[] details = controller.getExerciseRow(item);
                String goalType = item.getGoal().type() == ExerciseGoal.Type.DURATION ? "Duration" : "Repetitions";
                previewModel.addRow(new Object[] {
                        position++, details[0], details[1], goalType, details[2], details[3] + "/10", details[4]
                });
            }

            String message = null;
            if (single && exerciseChoices.getItemCount() == 0) {
                message = "No exercises in the catalog.";
            } else if (single && hasChoice && patientProfileBox.getSelectedIndex() < 0) {
                message = "Select a patient profile to start.";
            } else if (protocol && protocolChoices.getItemCount() == 0) {
                message = "No therapy protocols available.";
            } else if (selectedProtocol != null) {
                message = sessionMonitorController.getProtocolStartError(selectedProtocol);
            }
            startSessionButton.setEnabled(hasChoice && message == null);
            sessionMessage.setText(message == null ? "" : message);
        };

        Runnable refreshExercises = () -> {
            refreshOptions(exerciseChoices, catalog.getExercises());
            updateModeControls.run();
        };
        Runnable refreshProtocols = () -> {
            refreshOptions(protocolChoices, protocolController.getProtocols());
            updateModeControls.run();
        };
        ExerciseCatalogPanel catalogPanel = new ExerciseCatalogPanel(catalog, controller);
        TherapyProtocolsPanel protocolPanel = new TherapyProtocolsPanel(
                protocolController, catalog, sessionMonitorController::isProtocolInUse, refreshProtocols);
        catalog.addChangeListener(refreshExercises);
        refreshExercises.run();
        refreshProtocols.run();

        singleMode.addActionListener(event -> {
            updateModeControls.run();
            if (exerciseChoices.isShowing() && exerciseChoices.getItemCount() > 0) {
                exerciseChoices.showPopup();
            }
        });
        protocolMode.addActionListener(event -> {
            updateModeControls.run();
            if (protocolChoices.isShowing() && protocolChoices.getItemCount() > 0) {
                protocolChoices.showPopup();
            }
        });
        exerciseChoices.addActionListener(event -> updateModeControls.run());
        protocolChoices.addActionListener(event -> updateModeControls.run());
        patientProfileBox.addActionListener(event -> updateModeControls.run());

        startSessionButton.addActionListener(event -> {
            try {
                long seed = System.nanoTime();
                if (singleMode.isSelected()) {
                    sessionMonitorController.selectExercise((RehabilitationExercise) exerciseChoices.getSelectedItem());
                    sessionMonitorController.prepareSession((ClinicalProfileType) patientProfileBox.getSelectedItem(), seed);
                } else {
                    sessionMonitorController.selectProtocol((TherapyProtocol) protocolChoices.getSelectedItem());
                    sessionMonitorController.prepareProtocolSession(seed);
                }

                SessionContext session = sessionMonitorController.startSession();
                TherapyProtocol activeProtocol = session.getPreparedProtocol();
                sessionStatusValue.setText(activeProtocol == null ? "In progress" : "Protocol in progress");
                sessionProtocolValue.setText(activeProtocol == null ? "None" : activeProtocol.name());
                sessionExerciseValue.setText(session.getActiveExercise().name());
                sessionProfileValue.setText(session.getProfileType().toString());
                telemetryStatusValue.setText("Running");
                sessionMessage.setText("");

                singleMode.setEnabled(false);
                protocolMode.setEnabled(false);
                exerciseChoices.setEnabled(false);
                protocolChoices.setEnabled(false);
                patientProfileBox.setEnabled(false);
                updateModeControls.run();
                telemetryTimer.start();
            } catch (IllegalStateException exception) {
                sessionMessage.setText(exception.getMessage());
            }
        });

        int modeLabelWidth = protocolMode.getPreferredSize().width;
        singleMode.setPreferredSize(new Dimension(modeLabelWidth, singleMode.getPreferredSize().height));
        JPanel singleRow = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 3));
        singleRow.add(singleMode);
        singleRow.add(exerciseChoices);
        singleRow.add(patientProfileLabel);
        singleRow.add(patientProfileBox);
        JPanel protocolRow = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 3));
        protocolRow.add(protocolMode);
        protocolRow.add(protocolChoices);
        JPanel modeChoices = new JPanel(new GridLayout(0, 1));
        modeChoices.setBorder(BorderFactory.createTitledBorder("Mode"));
        modeChoices.add(singleRow);
        modeChoices.add(protocolRow);

        JPanel startControls = new JPanel(new BorderLayout(8, 0));
        startControls.add(startSessionButton, BorderLayout.WEST);
        startControls.add(sessionMessage, BorderLayout.CENTER);
        JPanel sessionActions = new JPanel(new BorderLayout(0, 6));
        sessionActions.add(startControls, BorderLayout.NORTH);
        sessionActions.add(previewScrollPane, BorderLayout.CENTER);
        JPanel sessionDetails = new JPanel(new BorderLayout(0, 12));
        sessionDetails.add(sessionMonitorPanel, BorderLayout.NORTH);
        sessionDetails.add(modeChoices, BorderLayout.CENTER);
        sessionDetails.add(sessionActions, BorderLayout.SOUTH);
        JPanel sessionPanel = new JPanel(new BorderLayout());
        sessionPanel.add(sessionDetails, BorderLayout.NORTH);

        JPanel navigation = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        navigation.add(windowButton(frame, "Exercise Catalog", catalogPanel, new Dimension(720, 430)));
        navigation.add(windowButton(frame, "Therapy Protocols", protocolPanel, new Dimension(760, 470)));

        JScrollPane sessionScrollPane = scrollContent(sessionPanel);
        sessionScrollPane.setBorder(BorderFactory.createTitledBorder("Session Monitor"));
        JPanel workspace = new JPanel(new BorderLayout(0, 12));
        workspace.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        workspace.setPreferredSize(new Dimension(730, 470));
        workspace.add(navigation, BorderLayout.NORTH);
        workspace.add(sessionScrollPane, BorderLayout.CENTER);
        return workspace;
    }

    private <T> void refreshOptions(JComboBox<T> choices, List<T> options) {
        Object selected = choices.getSelectedItem();
        var model = new DefaultComboBoxModel<T>();
        for (T option : options) {
            model.addElement(option);
        }
        model.setSelectedItem(selected != null && options.contains(selected) ? selected : null);
        choices.setModel(model);
    }

    private JButton windowButton(JFrame owner, String title, JPanel content, Dimension size) {
        JScrollPane scrollPane = scrollContent(content);
        scrollPane.setPreferredSize(size);
        JButton button = new JButton(title);
        button.addActionListener(event -> {
            if (SwingUtilities.getWindowAncestor(scrollPane) instanceof JDialog existing) {
                existing.setVisible(true);
                existing.toFront();
                return;
            }

            JDialog dialog = new JDialog(owner, title);
            dialog.setDefaultCloseOperation(JDialog.HIDE_ON_CLOSE);
            dialog.setContentPane(scrollPane);
            dialog.pack();
            dialog.setLocationByPlatform(true);
            dialog.setVisible(true);
        });
        return button;
    }

    private JScrollPane scrollContent(JPanel content) {
        content.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
        JScrollPane scrollPane = new JScrollPane(content);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private JTextArea sessionMessage(String text) {
        JTextArea message = new JTextArea(text, 2, 20);
        message.setFont(UIManager.getFont("Label.font"));
        message.setEditable(false);
        message.setFocusable(false);
        message.setOpaque(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        return message;
    }

    private void show() {
        JFrame frame = new JFrame("Rehabilitation session manager");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(createWorkspace(frame));
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RehabApplication().show());
    }
}
