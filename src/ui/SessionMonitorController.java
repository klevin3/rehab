package ui;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import Session.SessionContext;
import Session.SessionStatus;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.util.Duration;
import medsim.ClinicalProfileType;
import medsim.TelemetrySample;

public class SessionMonitorController {
    private SessionContext currentSession;
    private final ReadOnlyObjectWrapper<SessionStatus> sessionState = new ReadOnlyObjectWrapper<>(SessionStatus.IDLE);
    private final ReadOnlyIntegerWrapper activeExerciseIndex = new ReadOnlyIntegerWrapper(-1);
    private final ReadOnlyObjectWrapper<TelemetrySample> telemetrySample = new ReadOnlyObjectWrapper<>();
    private final boolean automaticTelemetry;//false for tests
    private Timeline fxTimer;

    public SessionMonitorController() {//constructor for tests
        this(false);
    }

    static SessionMonitorController withAutomaticTelemetry() {//constructor for app
        return new SessionMonitorController(true);
    }

    private SessionMonitorController(boolean automaticTelemetry) {
        this.automaticTelemetry = automaticTelemetry;
    }

    SessionContext startExerciseSession(RehabilitationExercise exercise, ClinicalProfileType profileType) {//singleStart action
        SessionContext session = new SessionContext(profileType, exercise);
        session.start();
        currentSession = session;
        bindCurrentSession();
        return currentSession;
    }

    SessionContext startProtocolSession(TherapyProtocol protocol) {//protocolStart action
        if (protocol == null || protocol.getTargetProfile() == null || !protocol.hasExercises()) {
            throw new IllegalStateException("Select a protocol with a patient profile and at least one exercise.");
        }
        SessionContext session = new SessionContext(protocol);
        session.start();
        currentSession = session;
        bindCurrentSession();
        return currentSession;
    }

    private void bindCurrentSession() {//binding with SessionContext
        configureTimer();
        activeExerciseIndex.bind(currentSession.activeExerciseIndexProperty());
        telemetrySample.bind(currentSession.latestSampleProperty());
        sessionState.bind(currentSession.stateProperty());
        startTimer();
    }

    private void configureTimer() {//starting fx timer
        if (!automaticTelemetry || fxTimer != null) {
            return;
        }
        fxTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> currentSession.tickElapsed(1)));
        fxTimer.setCycleCount(Timeline.INDEFINITE);
        sessionStateProperty().addListener((observable, old, current) -> {
            if (current != SessionStatus.RUNNING && current != SessionStatus.PAUSED) {
                stopTimer();
            }
        });
    }

    public boolean pauseSession() {//pause Action
        if (currentSession == null || !currentSession.pause()) {
            return false;
        }
        if (fxTimer != null) {
            fxTimer.pause();
        }
        return true;
    }

    public boolean resumeSession() {//resume Action
        if (currentSession == null || !currentSession.resume()) {
            return false;
        }
        startTimer();
        return true;
    }

    public boolean skipActiveExercise() {//skip Action
        if (currentSession == null || !currentSession.skipActiveExercise()) {
            return false;
        }
        if (fxTimer != null && currentSession.isRunning()) {
            fxTimer.playFromStart();
        }
        return true;
    }

    public boolean endSession() {//end Action
        return currentSession != null && currentSession.end();
    }

    public boolean newSession() {//newSession Action
        if (currentSession == null || !currentSession.reset()) {
            return false;
        }
        unbindCurrentSession();
        return true;
    }

    private void unbindCurrentSession() {//unbinding from SessionContext
        currentSession = null;
        sessionState.unbind();
        activeExerciseIndex.unbind();
        telemetrySample.unbind();
        telemetrySample.set(null);
    }

    private void startTimer() {//starting Timer funcion
        if (fxTimer != null && fxTimer.getStatus() != Animation.Status.RUNNING) {
            fxTimer.play();
        }
    }

    void stopTimer() {//stopping Timer funcion
        if (fxTimer != null && fxTimer.getStatus() != Animation.Status.STOPPED) {
            fxTimer.stop();
        }
    }

    public SessionContext getCurrentSession() {
        return currentSession;
    }

    ReadOnlyObjectProperty<SessionStatus> sessionStateProperty() {//for button Status label
        return sessionState.getReadOnlyProperty();
    }

    ReadOnlyIntegerProperty activeExerciseIndexProperty() {//for active excercise row
        return activeExerciseIndex.getReadOnlyProperty();
    }

    ReadOnlyObjectProperty<TelemetrySample> telemetrySampleProperty() {//for telemetry display
        return telemetrySample.getReadOnlyProperty();
    }

    TherapyProtocol getCurrentProtocol() {//for checking if a protocol is used before deleting
        return currentSession == null ? null : currentSession.getPreparedProtocol();
    }
}
