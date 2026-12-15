package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.ProtocolSession;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.service.safety.SafetyViolationDetector;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests safety management during the execution of a therapy protocol
 * (US2.04 - T2.04.10): synchronization between protocol and exercise states,
 * progress preservation, recovery telemetry and safety notifications.
 *
 * @author Francesco
 */
class ProtocolSessionSafetyTest {

    private static final String FIRST_EXERCISE = "Knee Extension";
    private static final String SECOND_EXERCISE = "Squat";
    private static final int FIRST_DURATION = 30;
    private static final int SECOND_DURATION = 40;

    private final SafetyViolation heartRateViolation =
            new SafetyViolation(SafetyParameter.HEART_RATE, 170, 160);

    private final SafetyViolation painViolation =
            new SafetyViolation(SafetyParameter.PAIN_SCORE, 8, 7);

    /**
     * Records safety notifications together with the protocol state observed
     * when each notification is received.
     */
    private static class RecordingSafetyListener implements SafetySessionListener {

        private final ProtocolSessionService protocolService;
        private final List<List<SafetyViolation>> pauses = new ArrayList<>();
        private final List<SessionState> protocolStatesAtPause = new ArrayList<>();
        private final List<SessionState> protocolStatesAtEnd = new ArrayList<>();
        private int updateCount;

        RecordingSafetyListener(ProtocolSessionService protocolService) {
            this.protocolService = protocolService;
        }

        @Override
        public void onSafetyPaused(List<SafetyViolation> violations) {
            pauses.add(violations);
            protocolStatesAtPause.add(protocolService.getCurrentSession().getState());
        }

        @Override
        public void onSafetyPauseEnded() {
            protocolStatesAtEnd.add(protocolService.getCurrentSession().getState());
        }

        @Override
        public void onSafetyViolationsUpdated(List<SafetyViolation> violations) {
            updateCount++;
        }
    }

    private static TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation",
                ClinicalProfileType.CARDIAC_REHAB);

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                FIRST_EXERCISE, "Knee", FIRST_DURATION, null, IntensityLevel.MEDIUM, 120)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                SECOND_EXERCISE, "Leg", SECOND_DURATION, null, IntensityLevel.MEDIUM, 130)));

        return protocol;
    }

    private static ExerciseSessionService exerciseService(SafetyViolationDetector detector) {
        return new ExerciseSessionService(ExerciseSessionService.DEFAULT_SEED, detector);
    }

    /** Detector reporting a violation only at the given telemetry time. */
    private SafetyViolationDetector violationAt(int elapsedSeconds) {
        return (sample, exercise) -> sample.getElapsedSeconds() == elapsedSeconds
                ? List.of(heartRateViolation)
                : List.of();
    }

    // AC1 – Automatic safety pause of the protocol

    @Test
    void testViolationSafetyPausesProtocolAndCurrentExercise() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(5);
        service.advanceSession(5);

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(SessionState.SAFETY_PAUSED, exerciseService.getCurrentSession().getState());
        assertTrue(service.isSafetyPaused());
        assertTrue(service.hasActiveSession(), "A safety-paused protocol is still active");
    }

    @Test
    void testUnsafeTelemetryAtProtocolStartSafetyPausesImmediately() {
        ExerciseSessionService exerciseService = exerciseService((sample, exercise) -> List.of(heartRateViolation));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        ProtocolSession protocol = service.startProtocol(createProtocol());

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(0, protocol.getCurrentExerciseIndex());
        assertEquals(0, exerciseService.getCurrentSession().getElapsedSeconds());
    }

    @Test
    void testUnsafeTelemetryAtStartOfNextExerciseSafetyPausesProtocol() {
        ExerciseSessionService exerciseService = exerciseService((sample, exercise) ->
                SECOND_EXERCISE.equals(exercise.getName()) ? List.of(heartRateViolation) : List.of());
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(FIRST_DURATION);

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(1, protocol.getCurrentExerciseIndex());
        assertEquals(1, protocol.getCompletedExerciseCount());
        assertEquals(SECOND_EXERCISE, exerciseService.getCurrentSession().getExercise().getName());
        assertEquals(SessionState.SAFETY_PAUSED, exerciseService.getCurrentSession().getState());
    }

    @Test
    void testDefaultDetectorSafetyPausesProtocol() {
        //Real thresholds: CARDIAC_REHAB at HIGH intensity exceeds 140 BPM after a few seconds
        TherapyProtocol protocol = new TherapyProtocol("High intensity", ClinicalProfileType.CARDIAC_REHAB);
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                "Stationary Bike", "Cardio", 120, null, IntensityLevel.HIGH, 140)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                "Walking", "Cardio", 60, null, IntensityLevel.LOW, 140)));

        ExerciseSessionService exerciseService = new ExerciseSessionService();
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        ProtocolSession session = service.startProtocol(protocol);

        for (int t = 0; t < 60 && session.getState() == SessionState.RUNNING; t++) {
            service.advanceSession(1);
        }

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(SafetyParameter.HEART_RATE,
                exerciseService.getSafetyPauseViolations().get(0).getParameter());
    }

    // AC2 – Progress preservation and no advancement

    @Test
    void testSafetyPausePreservesProtocolAndExerciseProgress() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(FIRST_DURATION + 10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(FIRST_DURATION);   //first exercise completed
        service.advanceSession(5);
        service.advanceSession(5);                //violation at t=40

        ExerciseSession exercise = exerciseService.getCurrentSession();
        int elapsed = exercise.getElapsedSeconds();

        for (int i = 0; i < 20; i++) {
            service.advanceSession(1);
        }

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(1, protocol.getCurrentExerciseIndex());
        assertEquals(1, protocol.getCompletedExerciseCount());
        assertEquals(0, protocol.getSkippedExerciseCount());
        assertEquals(5, elapsed);
        assertEquals(elapsed, exercise.getElapsedSeconds());
    }

    @Test
    void testProtocolDoesNotAdvanceEvenAfterLongRecovery() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(10);

        //Much longer than the remaining exercise time
        for (int i = 0; i < 3 * FIRST_DURATION; i++) {
            service.advanceSession(1);
        }

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(0, protocol.getCurrentExerciseIndex());
        assertEquals(FIRST_EXERCISE, exerciseService.getCurrentSession().getExercise().getName());
        assertFalse(exerciseService.getCurrentSession().isCompleted());
    }

    @Test
    void testViolationOnLastSampleOfExercisePreventsAdvancement() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(FIRST_DURATION));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(FIRST_DURATION - 1);
        service.advanceSession(1);

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(0, protocol.getCurrentExerciseIndex());
        assertEquals(0, protocol.getCompletedExerciseCount());
        assertEquals(FIRST_DURATION - 1, exerciseService.getCurrentSession().getElapsedSeconds());
    }

    @Test
    void testProtocolOperationsAreRejectedDuringSafetyPause() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RehabilitationExercise extra = new RehabilitationExercise(
                "Arm Raise", "Arm", null, 10, IntensityLevel.LOW, 110);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(10);

        assertThrows(IllegalStateException.class, service::skipCurrentExercise);
        assertThrows(IllegalStateException.class, service::pauseSession);
        assertThrows(IllegalStateException.class, service::resumeSession);
        assertThrows(IllegalStateException.class, () -> service.addUpcomingExercise(extra, 2));
        assertThrows(IllegalStateException.class, () -> service.removeUpcomingExercise(1));

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(2, protocol.getTotalExerciseCount());
        assertEquals(0, protocol.getSkippedExerciseCount());
    }

    // AC3 – Continuous recovery telemetry

    @Test
    void testRecoveryTelemetryIsPublishedWithoutResettingSimulation() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        List<TelemetrySample> received = new ArrayList<>();
        exerciseService.addTelemetryListener(received::add);

        service.startProtocol(createProtocol());
        service.advanceSession(10);
        TelemetrySample atPause = exerciseService.getCurrentTelemetry();
        int publishedAtPause = received.size();

        service.advanceSession(3);
        service.advanceSession(3);

        TelemetrySample latest = exerciseService.getCurrentTelemetry();
        assertTrue(exerciseService.isTelemetryActive());
        assertEquals(publishedAtPause + 2, received.size());
        assertEquals(atPause.getElapsedSeconds() + 6, latest.getElapsedSeconds(),
                "Recovery telemetry continues the same simulation");
        assertSame(latest, received.get(received.size() - 1));
    }

    @Test
    void testRecoveryUpdatesArePublishedAfterEveryAdvance() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        service.startProtocol(createProtocol());
        service.advanceSession(10);
        service.advanceSession(1);
        service.advanceSession(1);
        service.advanceSession(1);

        assertEquals(3, listener.updateCount);
    }

    // AC4 – Multiple simultaneous violations

    @Test
    void testSimultaneousViolationsTriggerSingleTransitionAndNotification() {
        ExerciseSessionService exerciseService = exerciseService((sample, exercise) ->
                sample.getElapsedSeconds() >= 10 ? List.of(heartRateViolation, painViolation) : List.of());
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        service.startProtocol(createProtocol());
        service.advanceSession(10);
        service.advanceSession(1);
        service.advanceSession(1);

        assertEquals(1, listener.pauses.size());
        assertEquals(List.of(heartRateViolation, painViolation), listener.pauses.get(0));
    }

    // AC5 – Absence of safety violations

    @Test
    void testSafeProtocolCompletesWithoutSafetyPause() {
        ExerciseSessionService exerciseService = exerciseService((sample, exercise) -> List.of());
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(FIRST_DURATION);
        service.advanceSession(SECOND_DURATION);

        assertEquals(SessionState.COMPLETED, protocol.getState());
        assertEquals(2, protocol.getCompletedExerciseCount());
        assertFalse(exerciseService.isTelemetryActive());
        assertTrue(listener.pauses.isEmpty());
        assertTrue(listener.protocolStatesAtEnd.isEmpty());
    }

    // Safety notifications

    @Test
    void testSafetyPauseIsNotifiedOnceAfterSynchronization() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        service.startProtocol(createProtocol());
        service.advanceSession(10);

        assertEquals(List.of(List.of(heartRateViolation)), listener.pauses);
        assertEquals(List.of(SessionState.SAFETY_PAUSED), listener.protocolStatesAtPause,
                "The listener must observe the protocol already safety-paused");
    }

    @Test
    void testSafetyPauseAtNextExerciseStartIsNotifiedAfterSynchronization() {
        ExerciseSessionService exerciseService = exerciseService((sample, exercise) ->
                SECOND_EXERCISE.equals(exercise.getName()) ? List.of(heartRateViolation) : List.of());
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        service.startProtocol(createProtocol());
        service.advanceSession(FIRST_DURATION);

        assertEquals(1, listener.pauses.size());
        assertEquals(List.of(SessionState.SAFETY_PAUSED), listener.protocolStatesAtPause);
    }

    // Termination during a safety pause

    @Test
    void testStopDuringSafetyPauseTerminatesBothSessions() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        ProtocolSession protocol = service.startProtocol(createProtocol());
        service.advanceSession(10);

        service.stopSession();

        assertEquals(SessionState.STOPPED, protocol.getState());
        assertEquals(SessionState.STOPPED, exerciseService.getCurrentSession().getState());
        assertFalse(service.hasActiveSession());
        assertFalse(exerciseService.isTelemetryActive());
        assertEquals(List.of(SessionState.STOPPED), listener.protocolStatesAtEnd,
                "The end of the safety pause is notified once, after both sessions are stopped");
        assertEquals(0, protocol.getCurrentExerciseIndex());

        assertThrows(IllegalStateException.class, service::stopSession);
        assertThrows(IllegalStateException.class, () -> service.advanceSession(1));
        assertEquals(1, listener.protocolStatesAtEnd.size());
    }

    @Test
    void testNewProtocolCanStartAfterStoppingSafetyPausedProtocol() {
        ExerciseSessionService exerciseService = exerciseService(violationAt(10));
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);

        service.startProtocol(createProtocol());
        service.advanceSession(10);
        service.stopSession();

        ProtocolSession second = service.startProtocol(createProtocol());

        assertEquals(SessionState.RUNNING, second.getState());
        assertTrue(exerciseService.isTelemetryActive());
    }

    @Test
    void testStopWithoutSafetyPauseDoesNotNotifyPauseEnd() {
        ExerciseSessionService exerciseService = exerciseService((sample, exercise) -> List.of());
        ProtocolSessionService service = new ProtocolSessionService(exerciseService);
        RecordingSafetyListener listener = new RecordingSafetyListener(service);
        exerciseService.addSafetySessionListener(listener);

        service.startProtocol(createProtocol());
        service.advanceSession(5);
        service.stopSession();

        assertTrue(listener.protocolStatesAtEnd.isEmpty());
    }
}
