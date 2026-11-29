package Session;

import java.util.Objects;

public class SessionContext {
    private SessionState state;
    private SessionProgress progress = SessionProgress.initial();

    public SessionContext() {
        this(new IdleState());
    }

    public SessionContext(SessionState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    public SessionState getState() {
        return state;
    }

    public SessionStatus getStatus() {
        return state.getStatus();
    }

    public SessionProgress getProgress() {
        return progress;
    }

    public boolean updateProgress(SessionProgress progress) {
        if (state.getStatus() != SessionStatus.RUNNING) {
            return false;
        }

        this.progress = Objects.requireNonNull(progress, "progress");
        return true;
    }

    public boolean pause() {
        if (state.getStatus() != SessionStatus.RUNNING) {
            return false;
        }

        state = new PausedState();
        return true;
    }
}
