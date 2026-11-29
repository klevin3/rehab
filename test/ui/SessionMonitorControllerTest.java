package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import Session.PausedState;
import Session.RunningState;
import Session.SessionContext;
import Session.SessionStatus;
import org.junit.jupiter.api.Test;

class SessionMonitorControllerTest {

    @Test
    void pauseButtonPausesRunningSession() {
        SessionContext session = new SessionContext(new RunningState());
        SessionMonitorController controller = new SessionMonitorController(session);

        assertTrue(controller.getPauseButton().isEnabled());
        controller.getPauseButton().doClick();

        assertEquals(SessionStatus.PAUSED, session.getStatus());
        assertFalse(controller.getPauseButton().isEnabled());
    }

    @Test
    void pauseButtonIsDisabledWhenSessionIsNotRunning() {
        SessionContext session = new SessionContext(new PausedState());
        SessionMonitorController controller = new SessionMonitorController(session);

        assertFalse(controller.getPauseButton().isEnabled());
    }
}
