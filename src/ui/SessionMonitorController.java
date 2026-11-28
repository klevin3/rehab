package ui;

import Exercise.RehabilitationExercise;
import Session.SessionContext;
import java.util.Objects;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionMonitorController {
    private RehabilitationExercise selectedExercise;
    private SessionContext preparedSession;
    private SessionContext activeSession;

    /** Stores the catalog exercise selected for a future single-exercise session. */
    public void selectExercise(RehabilitationExercise exercise) {
        selectedExercise = Objects.requireNonNull(exercise, "exercise");
        preparedSession = null;
    }

    public RehabilitationExercise getSelectedExercise() {
        return selectedExercise;
    }

    public void clearSelectedExercise() {
        selectedExercise = null;
        preparedSession = null;
    }

    /** Creates a session context using the selected exercise and patient profile. */
    public SessionContext prepareSession(ClinicalProfileType profileType, long seed) {
        if (isSessionRunning()) {
            throw new IllegalStateException("A session is already running");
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

    /** Advances the active session's simulated patient telemetry. */
    public TelemetrySample advanceTelemetry(int deltaSeconds) {
        if (!isSessionRunning()) {
            throw new IllegalStateException("Start a session before advancing telemetry");
        }
        return activeSession.tick(deltaSeconds, activeSession.getActiveExercise());
    }
}
