package Session;

public class SafetyPausedState implements SessionState {
    @Override
    public SessionStatus getStatus() {
        return SessionStatus.SAFETY_PAUSED;
    }
}
