package Session;

public class PausedState implements SessionState {
    @Override
    public SessionStatus getStatus() {
        return SessionStatus.PAUSED;
    }
}
