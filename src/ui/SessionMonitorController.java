package ui;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Session.SessionContext;
import java.util.Objects;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionMonitorController {
    private RehabilitationExercise selectedExercise;
    private TherapyProtocol selectedProtocol;
    private SessionContext preparedSession;
    private SessionContext activeSession;

    /** Stores the catalog exercise selected for a future single-exercise session. */
    public void selectExercise(RehabilitationExercise exercise) {
        selectedExercise = Objects.requireNonNull(exercise, "exercise");
        if (!isSessionActive()) {
            preparedSession = null;
        }
    }

    public RehabilitationExercise getSelectedExercise() {
        return selectedExercise;
    }

    public void selectProtocol(TherapyProtocol protocol) {
        selectedProtocol = Objects.requireNonNull(protocol, "protocol");
        if (!isSessionActive()) {
            preparedSession = null;
        }
    }

    public TherapyProtocol getSelectedProtocol() {
        return selectedProtocol;
    }

    public void clearSelectedProtocol() {
        selectedProtocol = null;
    }

    public String getSelectedProtocolStartError() {
        return getProtocolStartError(selectedProtocol);
    }

    String getProtocolStartError(TherapyProtocol protocol) {
        if (protocol == null) {
            return "Select a protocol first";
        }
        if (protocol.getTargetProfile() == null) {
            return "Assign a target patient profile to the protocol first";
        }
        if (!protocol.hasExercises()) {
            return "Add at least one exercise to the protocol before starting it";
        }
        return null;
    }

    public boolean canStartSelectedProtocol() {
        return getSelectedProtocolStartError() == null;
    }

    /** Prepares a session from the selected protocol and its assigned patient profile. */
    public SessionContext prepareProtocolSession(long seed) {
        if (isSessionActive()) {
            throw new IllegalStateException("A session is already active");
        }
        String error = getSelectedProtocolStartError();
        if (error != null) {
            throw new IllegalStateException(error);
        }
        preparedSession = new SessionContext(selectedProtocol, seed);
        return preparedSession;
    }

    public void clearSelectedExercise() {
        selectedExercise = null;
        if (!isSessionActive()) {
            preparedSession = null;
        }
    }

    /** Creates a session context using the selected exercise and patient profile. */
    public SessionContext prepareSession(ClinicalProfileType profileType, long seed) {
        if (isSessionActive()) {
            throw new IllegalStateException("A session is already active");
        }
        if (selectedExercise == null) {
            throw new IllegalStateException("Select an exercise before preparing a session");
        }
        preparedSession = new SessionContext(
                Objects.requireNonNull(profileType, "profileType"),
                seed,
                selectedExercise
        );
        return preparedSession;
    }

    public SessionContext startSession() {
        if (preparedSession == null) {
            throw new IllegalStateException("Prepare a session before starting it");
        }
        preparedSession.start();
        activeSession = preparedSession;
        return activeSession;
    }

    public SessionContext getPreparedSession() {
        return preparedSession;
    }

    public SessionContext getActiveSession() {
        return activeSession;
    }

    public boolean isSessionRunning() {
        return activeSession != null && activeSession.isRunning();
    }

    public boolean isSessionPaused() {
        return activeSession != null && activeSession.isPaused();
    }

    public boolean isSessionActive() {
        return isSessionRunning() || isSessionPaused();
    }

    public boolean pauseSession() {
        return activeSession != null && activeSession.pause();
    }

    public boolean resumeSession() {
        return activeSession != null && activeSession.resume();
    }

    public boolean endSession() {
        return activeSession != null && activeSession.end();
    }

    public boolean prepareForNewSession() {
        if (activeSession == null || !activeSession.reset()) {
            return false;
        }

        activeSession = null;
        preparedSession = null;
        return true;
    }

    /** Returns whether the active session accepts an upcoming exercise. */
    public boolean canAddUpcomingExercise() {
        return activeSession != null && activeSession.canAddUpcomingExercise();
    }

    /** Adds an exercise to the active session's future plan when its current state allows it. */
    public boolean addUpcomingExercise(RehabilitationExercise exercise) {
        return activeSession != null && activeSession.addUpcomingExercise(exercise);
    }

    public boolean skipActiveExercise() {
        return activeSession != null && activeSession.skipActiveExercise();
    }

    /** Returns whether the protocol is tied to a session being prepared or run. */
    public boolean isProtocolInUse(TherapyProtocol protocol) {
        if (protocol == null) {
            return false;
        }
        if (preparedSession != null && preparedSession.getPreparedProtocol() == protocol) {
            return preparedSession != activeSession || isSessionActive();
        }
        return activeSession != null
                && activeSession.getPreparedProtocol() == protocol
                && isSessionActive();
    }

    /** Advances the active session's simulated patient telemetry. */
    public TelemetrySample advanceTelemetry(int deltaSeconds) {
        if (!isSessionRunning()) {
            throw new IllegalStateException("Start a session before advancing telemetry");
        }
        return activeSession.tick(deltaSeconds);
    }

    public void recordRepetition() {
        if (!isSessionRunning()) {
            throw new IllegalStateException("Start a session before recording a repetition");
        }
        activeSession.recordRepetition();
    }
}
