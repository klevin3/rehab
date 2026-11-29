package Session;

public class RunningState implements SessionState {
    @Override
    public SessionStatus getStatus() {
        return SessionStatus.RUNNING;
    }
}
