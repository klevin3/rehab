package ui;

import Exercise.RehabilitationExercise;
import Organization.ExerciseCatalog;
import Organization.TherapyProtocol;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import medsim.ClinicalProfileType;

public class TherapyProtocolsPanel extends JPanel {
    private final ProtocolEditorController controller;
    private final ExerciseCatalog catalog;
    private final Runnable onProtocolsChanged;

    public TherapyProtocolsPanel(
            ProtocolEditorController controller,
            ExerciseCatalog catalog,
            Predicate<TherapyProtocol> isProtocolInUse,
            Runnable onProtocolsChanged
    ) {
        super(new BorderLayout(0, 8));
        this.controller = controller;
        this.catalog = catalog;
        this.onProtocolsChanged = onProtocolsChanged;

        List<TherapyProtocol> protocols = controller.getProtocols();
        AbstractTableModel model = new AbstractTableModel() {
            @Override
            public int getRowCount() {
                return protocols.size();
            }

            @Override
            public int getColumnCount() {
                return 2;
            }

            @Override
            public String getColumnName(int column) {
                return column == 0 ? "Name" : "Target profile";
            }

            @Override
            public Object getValueAt(int row, int column) {
                TherapyProtocol protocol = protocols.get(row);
                return column == 0 ? protocol.name() : protocol.getTargetProfile();
            }
        };

        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        JLabel message = new JLabel(" ");

        JButton newButton = new JButton("New");
        newButton.addActionListener(event -> {
            JDialog dialog = createDialog("New Therapy Protocol");
            dialog.setContentPane(createProtocolForm(protocol -> {
                int row = protocols.size() - 1;
                model.fireTableRowsInserted(row, row);
                table.setRowSelectionInterval(row, row);
                message.setText("Created: " + protocol.name());
                onProtocolsChanged.run();
                dialog.dispose();
            }));
            showDialog(dialog);
        });

        JButton editButton = new JButton("Edit");
        editButton.setVisible(false);
        editButton.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                TherapyProtocol protocol = protocols.get(table.convertRowIndexToModel(row));
                JDialog dialog = createDialog("Edit Protocol - " + protocol.name());
                dialog.setContentPane(createProtocolEditor(protocol));
                showDialog(dialog);
            }
        });

        JButton deleteButton = new JButton("Delete");
        deleteButton.setVisible(false);
        deleteButton.addActionListener(event -> {
            TherapyProtocol protocol = controller.getSelectedProtocolForDeletion();
            if (protocol == null) {
                return;
            }
            if (isProtocolInUse.test(protocol)) {
                message.setText("Cannot delete a protocol with a prepared or running session.");
                return;
            }

            int confirmation = JOptionPane.showConfirmDialog(table,
                    "Delete \"" + protocol.name() + "\"?", "Delete Therapy Protocol",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirmation == JOptionPane.YES_OPTION) {
                if (controller.deleteSelectedProtocol()) {
                    table.clearSelection();
                    model.fireTableDataChanged();
                    message.setText("Deleted: " + protocol.name());
                    onProtocolsChanged.run();
                } else {
                    message.setText("The selected protocol is no longer available.");
                }
            }
        });

        table.getSelectionModel().addListSelectionListener(event -> {
            if (event.getValueIsAdjusting()) {
                return;
            }
            int row = table.getSelectedRow();
            TherapyProtocol selected = row < 0 ? null : protocols.get(table.convertRowIndexToModel(row));
            controller.selectProtocolForDeletion(selected);
            editButton.setVisible(selected != null);
            deleteButton.setVisible(selected != null);
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 4));
        buttons.add(newButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.add(buttons, BorderLayout.WEST);
        toolbar.add(message, BorderLayout.CENTER);
        add(toolbar, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    private JPanel createProtocolForm(Consumer<TherapyProtocol> onSaved) {
        JTextField name = new JTextField(20);
        JComboBox<ClinicalProfileType> profile = new JComboBox<>(ClinicalProfileType.values());
        profile.setSelectedIndex(-1);
        JPanel fields = new JPanel(new GridLayout(0, 2, 10, 8));
        fields.add(new JLabel("Name"));
        fields.add(name);
        fields.add(new JLabel("Target profile"));
        fields.add(profile);

        JLabel message = new JLabel(" ");
        JButton save = new JButton("Save");
        save.addActionListener(event -> {
            var result = controller.tryCreateProtocol(name.getText(), (ClinicalProfileType) profile.getSelectedItem());
            if (result.isSuccess()) {
                onSaved.accept(result.protocol());
            } else {
                message.setText(result.errorMessage());
            }
        });
        JPanel actions = new JPanel(new BorderLayout(10, 0));
        actions.add(message, BorderLayout.CENTER);
        actions.add(save, BorderLayout.EAST);

        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        form.add(fields, BorderLayout.CENTER);
        form.add(actions, BorderLayout.SOUTH);
        return form;
    }

    private JPanel createProtocolEditor(TherapyProtocol protocol) {
        JList<RehabilitationExercise> catalogExercises =
                new JList<>(catalog.getExercises().toArray(RehabilitationExercise[]::new));
        DefaultListModel<RehabilitationExercise> protocolModel = new DefaultListModel<>();
        protocolModel.addAll(protocol.getExercises());
        JList<RehabilitationExercise> protocolExercises = new JList<>(protocolModel);
        JLabel message = new JLabel(" ");

        JButton addButton = new JButton("Add");
        addButton.setVisible(false);
        catalogExercises.addListSelectionListener(event -> addButton.setVisible(!catalogExercises.isSelectionEmpty()));
        addButton.addActionListener(event -> {
            List<RehabilitationExercise> selected = catalogExercises.getSelectedValuesList();
            int added = 0;
            for (RehabilitationExercise exercise : selected) {
                var result = controller.tryAddExerciseToProtocol(protocol, exercise);
                if (!result.isSuccess()) {
                    message.setText(result.errorMessage());
                    break;
                }
                protocolModel.addElement(result.exercise());
                added++;
            }
            if (added > 0) {
                onProtocolsChanged.run();
                if (added == selected.size()) {
                    message.setText("Added exercises to " + protocol.name());
                }
            }
        });

        JButton removeButton = new JButton("Remove");
        removeButton.setVisible(false);
        protocolExercises.addListSelectionListener(event ->
                removeButton.setVisible(!protocolExercises.isSelectionEmpty()));
        removeButton.addActionListener(event -> {
            int[] selected = protocolExercises.getSelectedIndices();
            int removed = 0;
            for (int index = selected.length - 1; index >= 0; index--) {
                int row = selected[index];
                var result = controller.tryRemoveExerciseFromProtocol(protocol, row);
                if (!result.isSuccess()) {
                    message.setText(result.errorMessage());
                    break;
                }
                protocolModel.remove(row);
                removed++;
            }
            if (removed > 0) {
                protocolExercises.clearSelection();
                onProtocolsChanged.run();
                if (removed == selected.length) {
                    message.setText("Removed exercises from " + protocol.name());
                }
            }
        });

        JPanel lists = new JPanel(new GridLayout(1, 2, 12, 0));
        lists.add(exerciseList("Exercise Catalog", catalogExercises, addButton));
        lists.add(exerciseList("Protocol Exercises", protocolExercises, removeButton));

        JPanel editor = new JPanel(new BorderLayout(0, 8));
        editor.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        editor.add(lists, BorderLayout.CENTER);
        editor.add(message, BorderLayout.SOUTH);
        return editor;
    }

    private JPanel exerciseList(String title, JList<RehabilitationExercise> exercises, JButton action) {
        JScrollPane scrollPane = new JScrollPane(exercises);
        scrollPane.setPreferredSize(new Dimension(260, 240));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING));
        buttons.add(action);
        JPanel section = new JPanel(new BorderLayout());
        section.setBorder(BorderFactory.createTitledBorder(title));
        section.add(scrollPane, BorderLayout.CENTER);
        section.add(buttons, BorderLayout.SOUTH);
        return section;
    }

    private JDialog createDialog(String title) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title, Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        return dialog;
    }

    private void showDialog(JDialog dialog) {
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
}
