package ui;

import Session.SessionContext;
import Session.SessionStatus;

import java.awt.GridLayout;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class SessionMonitorController {
    private final SessionContext session;
    private final JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
    private final JLabel statusLabel = new JLabel();
    private final JButton pauseButton = new JButton("Pause");

    public SessionMonitorController(SessionContext session) {
        this.session = Objects.requireNonNull(session, "session");
        panel.setBorder(BorderFactory.createTitledBorder("Session monitor"));
        panel.add(statusLabel);
        panel.add(pauseButton);

        pauseButton.addActionListener(event -> {
            if (session.pause()) {
                refresh();
            } else {
                statusLabel.setText("Only a running session can be paused");
            }
        });

        refresh();
    }

    public JPanel getPanel() {
        return panel;
    }

    public JButton getPauseButton() {
        return pauseButton;
    }

    public void refresh() {
        SessionStatus status = session.getStatus();
        statusLabel.setText("Session status: " + status);
        pauseButton.setEnabled(status == SessionStatus.RUNNING);
    }
}
