package Session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SessionContextTest {

    @Test
    void pauseMovesRunningSessionToPausedWithoutChangingProgress() {
        SessionContext session = new SessionContext(new RunningState());
        SessionProgress progress = new SessionProgress(2, 17);
        assertTrue(session.updateProgress(progress));

        assertTrue(session.pause());

        assertEquals(SessionStatus.PAUSED, session.getStatus());
        assertSame(progress, session.getProgress());
    }

    @Test
    void idleSessionCannotBePaused() {
        SessionContext session = new SessionContext();
        SessionState initialState = session.getState();

        assertFalse(session.pause());

        assertEquals(SessionStatus.IDLE, session.getStatus());
        assertSame(initialState, session.getState());
    }

    @Test
    void progressCannotAdvanceWhilePaused() {
        SessionContext session = new SessionContext(new RunningState());
        SessionProgress progress = new SessionProgress(1, 9);
        assertTrue(session.updateProgress(progress));
        assertTrue(session.pause());

        assertFalse(session.updateProgress(new SessionProgress(1, 10)));

        assertSame(progress, session.getProgress());
    }
}
