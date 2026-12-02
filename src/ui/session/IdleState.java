package ui.session;

import Exercise.RehabilitationExercise;
import Organization.TherapyProtocol;
import java.util.List;
import medsim.ClinicalProfileType;

final class IdleState extends SessionState {
    @Override
    String statusText() {
        return "Idle";
    }

    @Override
    boolean allowsSetup() {
        return true;
    }

    @Override
    SessionState startExercise(RehabilitationExercise exercise, ClinicalProfileType profile) {
        if (exercise == null) {
            throw new IllegalStateException("A session must have an exercise before it can be started");
        }
        return new RunningState(profile, null, List.of(exercise));
    }

    @Override
    SessionState startProtocol(TherapyProtocol protocol) {
        if (protocol == null || protocol.getTargetProfile() == null || !protocol.hasExercises()) {
            throw new IllegalStateException("Select a protocol with a patient profile and at least one exercise.");
        }
        return new RunningState(protocol.getTargetProfile(), protocol, protocol.getExercises());
    }
}
