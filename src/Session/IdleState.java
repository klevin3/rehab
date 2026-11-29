package Session;

public class IdleState implements SessionState {
    @Override
    public SessionStatus getStatus() {
        return SessionStatus.IDLE;
    }
}
