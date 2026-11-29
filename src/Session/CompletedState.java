package Session;

public class CompletedState implements SessionState {
    @Override
    public SessionStatus getStatus() {
        return SessionStatus.COMPLETED;
    }
}
