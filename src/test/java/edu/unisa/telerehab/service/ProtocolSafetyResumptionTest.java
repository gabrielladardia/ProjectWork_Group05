package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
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
 * Tests the clinically authorized resumption of a safety-paused therapy protocol
 * (US2.06 - T2.06.8): safety validation, synchronization between protocol and
 * exercise states, progress preservation, telemetry restoration and notifications.
 *
 * @author Francesco
 */
class ProtocolSafetyResumptionTest {

    private static final ClinicalProfileType PROFILE = ClinicalProfileType.CARDIAC_REHAB;
    private static final String FIRST_EXERCISE = "Knee Extension";
    private static final String SECOND_EXERCISE = "Squat";
    private static final int FIRST_DURATION = 30;
    private static final int SECOND_DURATION = 40;

    private final SafetyViolation heartRateViolation =
            new SafetyViolation(SafetyParameter.HEART_RATE, 170, 160);

    /**
     * Detector whose result is controlled by the test: it reports a violation
     * while {@link #unsafe} is true.
     */
    private static class SwitchableDetector implements SafetyViolationDetector {

        private final SafetyViolation violation;
        private boolean unsafe;

        SwitchableDetector(SafetyViolation violation) {
            this.violation = violation;
        }

        @Override
        public List<SafetyViolation> evaluate(TelemetrySample sample, RehabilitationExercise exercise) {
            return unsafe ? List.of(violation) : List.of();
        }
    }

    /**
     * Records safety notifications together with the protocol and exercise
     * states observed when each notification is received.
     */
    private static class RecordingSafetyListener implements SafetySessionListener {

        private final ProtocolSessionService protocolService;
        private final ExerciseSessionService exerciseService;
        private int pauseCount;
        private final List<SessionState> protocolStatesAtEnd = new ArrayList<>();
        private final List<SessionState> exerciseStatesAtEnd = new ArrayList<>();

        RecordingSafetyListener(ProtocolSessionService protocolService,
                                ExerciseSessionService exerciseService) {
            this.protocolService = protocolService;
            this.exerciseService = exerciseService;
        }

        @Override
        public void onSafetyPaused(List<SafetyViolation> violations) {
            pauseCount++;
        }

        @Override
        public void onSafetyPauseEnded() {
            protocolStatesAtEnd.add(protocolService.getCurrentSession().getState());
            exerciseStatesAtEnd.add(exerciseService.getCurrentSession().getState());
        }
    }

    private final SwitchableDetector detector = new SwitchableDetector(heartRateViolation);
    private final ExerciseSessionService exerciseService =
            new ExerciseSessionService(ExerciseSessionService.DEFAULT_SEED, detector);
    private final ProtocolSessionService service = new ProtocolSessionService(exerciseService);
    private final RecordingSafetyListener listener = new RecordingSafetyListener(service, exerciseService);

    private static TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation", PROFILE);

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                FIRST_EXERCISE, "Knee", FIRST_DURATION, null, IntensityLevel.MEDIUM, 120)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                SECOND_EXERCISE, "Leg", SECOND_DURATION, null, IntensityLevel.MEDIUM, 130)));

        return protocol;
    }

    /** Starts the protocol, advances it with the given safe steps and triggers a safety pause. */
    private ProtocolSession safetyPauseAfter(int... exerciseSteps) {
        exerciseService.addSafetySessionListener(listener);
        ProtocolSession protocol = service.startProtocol(createProtocol());
        for (int step : exerciseSteps) {
            service.advanceSession(step);
        }

        detector.unsafe = true;
        service.advanceSession(1);
        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState(), "Precondition: safety pause");
        return protocol;
    }

    private void recoverFor(int seconds) {
        for (int t = 0; t < seconds; t++) {
            service.advanceSession(1);
        }
    }

    // AC1 – Safety validation before the confirmation request

    @Test
    void testResumptionIsNotAllowedWhileViolationIsPresent() {
        safetyPauseAfter(10);
        recoverFor(5);

        assertFalse(service.canResumeSafely());
        assertFalse(exerciseService.canResumeSafely());
    }

    @Test
    void testResumptionIsAllowedOnceValuesAreSafe() {
        safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(1);

        assertTrue(service.canResumeSafely());
    }

    @Test
    void testResumptionIsNotAllowedWhenProtocolIsNotSafetyPaused() {
        assertFalse(service.canResumeSafely(), "No protocol");

        service.startProtocol(createProtocol());
        assertFalse(service.canResumeSafely(), "RUNNING");

        service.pauseSession();
        assertFalse(service.canResumeSafely(), "PAUSED");
    }

    // AC2 – Prevention of unsafe resumption

    @Test
    void testConfirmationWithViolationKeepsBothSessionsSafetyPaused() {
        ProtocolSession protocol = safetyPauseAfter(10);
        ExerciseSession exercise = exerciseService.getCurrentSession();
        int elapsed = exercise.getElapsedSeconds();

        assertThrows(IllegalStateException.class, service::resumeAfterSafetyConfirmation);

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(SessionState.SAFETY_PAUSED, exercise.getState());
        assertEquals(elapsed, exercise.getElapsedSeconds());
        assertTrue(listener.protocolStatesAtEnd.isEmpty(), "No end-of-pause notification");
    }

    @Test
    void testConditionsWorseningDuringConfirmationPreventResumption() {
        ProtocolSession protocol = safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(1);
        assertTrue(service.canResumeSafely(), "Confirmation requested with safe values");

        //A new recovery sample becomes unsafe before the clinician confirms
        detector.unsafe = true;
        recoverFor(1);

        assertThrows(IllegalStateException.class, service::resumeAfterSafetyConfirmation);
        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(SessionState.SAFETY_PAUSED, exerciseService.getCurrentSession().getState());
        assertTrue(listener.protocolStatesAtEnd.isEmpty());
    }

    @Test
    void testConfirmedResumptionIsRejectedWhenNotSafetyPaused() {
        service.startProtocol(createProtocol());
        assertThrows(IllegalStateException.class, service::resumeAfterSafetyConfirmation);

        service.pauseSession();
        assertThrows(IllegalStateException.class, service::resumeAfterSafetyConfirmation);
        assertEquals(SessionState.PAUSED, service.getCurrentSession().getState());
    }

    // AC3 – Resumption after confirmation from the preserved progress

    @Test
    void testConfirmedResumptionSynchronizesProtocolAndExercise() {
        ProtocolSession protocol = safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(3);

        service.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, protocol.getState());
        assertEquals(SessionState.RUNNING, exerciseService.getCurrentSession().getState());
        assertFalse(service.isSafetyPaused());
        assertFalse(service.canResumeSafely());
    }

    @Test
    void testConfirmedResumptionPreservesPositionAndProgress() {
        ProtocolSession protocol = safetyPauseAfter(FIRST_DURATION, 10);
        ExerciseSession exercise = exerciseService.getCurrentSession();
        int elapsed = exercise.getElapsedSeconds();
        detector.unsafe = false;
        recoverFor(20);

        service.resumeAfterSafetyConfirmation();

        assertEquals(1, protocol.getCurrentExerciseIndex());
        assertEquals(1, protocol.getCompletedExerciseCount());
        assertSame(exercise, exerciseService.getCurrentSession(), "Same exercise session resumed");
        assertEquals(SECOND_EXERCISE, exercise.getExercise().getName());
        assertEquals(10, elapsed);
        assertEquals(elapsed, exercise.getElapsedSeconds());
    }

    @Test
    void testResumedProtocolContinuesFromPreservedProgressAndCompletes() {
        ProtocolSession protocol = safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(5);
        service.resumeAfterSafetyConfirmation();

        service.advanceSession(FIRST_DURATION - 10 - 1);
        assertEquals(0, protocol.getCurrentExerciseIndex(), "First exercise not completed yet");

        service.advanceSession(1);
        assertEquals(1, protocol.getCurrentExerciseIndex(), "Remaining time of the first exercise completed");

        service.advanceSession(SECOND_DURATION);
        assertEquals(SessionState.COMPLETED, protocol.getState());
        assertEquals(2, protocol.getCompletedExerciseCount());
        assertFalse(exerciseService.isTelemetryActive());
    }

    // AC5 – No automatic resumption

    @Test
    void testRecoveryAloneNeverResumesProtocol() {
        ProtocolSession protocol = safetyPauseAfter(10);
        int elapsed = exerciseService.getCurrentSession().getElapsedSeconds();
        detector.unsafe = false;

        recoverFor(3 * FIRST_DURATION);

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(SessionState.SAFETY_PAUSED, exerciseService.getCurrentSession().getState());
        assertEquals(0, protocol.getCurrentExerciseIndex());
        assertEquals(elapsed, exerciseService.getCurrentSession().getElapsedSeconds());
        assertTrue(service.canResumeSafely(), "Values are safe, but confirmation is still required");
        assertTrue(listener.protocolStatesAtEnd.isEmpty());
    }

    // AC6 – Telemetry mode restoration

    @Test
    void testExerciseTelemetryIsRestoredWithoutResettingSimulation() {
        safetyPauseAfter(10);                  //exercise 10 s, violation sample at 11 s
        detector.unsafe = false;
        recoverFor(4);                         //recovery 4 x 1 s
        service.resumeAfterSafetyConfirmation();
        service.advanceSession(2);             //exercise again

        //Reference: the same sequence of steps on an independent simulator
        int intensity = IntensityLevel.MEDIUM.getSimulatorIntensity();
        PatientTelemetrySimulator reference =
                new PatientTelemetrySimulator(PROFILE, ExerciseSessionService.DEFAULT_SEED);
        reference.step(10, intensity, false);
        reference.step(1, intensity, false);
        for (int t = 0; t < 4; t++) {
            reference.step(1, 0, true);
        }
        TelemetrySample expected = reference.step(2, intensity, false);

        TelemetrySample actual = exerciseService.getCurrentTelemetry();
        assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds());
        assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm(), 1e-9);
        assertEquals(expected.getSpo2Percentage(), actual.getSpo2Percentage(), 1e-9);
        assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex(), 1e-9);
        assertEquals(12, exerciseService.getCurrentSession().getElapsedSeconds(),
                "Exercise progress advances again after the resumption");
    }

    // Safety notifications

    @Test
    void testEndOfSafetyPauseIsNotifiedOnceAfterSynchronization() {
        safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(2);

        service.resumeAfterSafetyConfirmation();
        exerciseService.publishPendingSafetyEvents();

        assertEquals(List.of(SessionState.RUNNING), listener.protocolStatesAtEnd,
                "Protocol already running when notified, notification sent once");
        assertEquals(List.of(SessionState.RUNNING), listener.exerciseStatesAtEnd);
    }

    @Test
    void testStopAfterResumptionDoesNotNotifyEndOfPauseAgain() {
        safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(1);
        service.resumeAfterSafetyConfirmation();

        service.stopSession();

        assertEquals(1, listener.protocolStatesAtEnd.size());
    }

    @Test
    void testResumedProtocolCanBeSafetyPausedAgain() {
        ProtocolSession protocol = safetyPauseAfter(10);
        detector.unsafe = false;
        recoverFor(1);
        service.resumeAfterSafetyConfirmation();

        detector.unsafe = true;
        service.advanceSession(1);

        assertEquals(SessionState.SAFETY_PAUSED, protocol.getState());
        assertEquals(2, listener.pauseCount);
        assertEquals(1, listener.protocolStatesAtEnd.size());
    }

    // Real safety thresholds

    @Test
    void testConfirmedResumptionWithDefaultDetector() {
        TherapyProtocol protocol = new TherapyProtocol("High intensity", PROFILE);
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                "Stationary Bike", "Cardio", 120, null, IntensityLevel.HIGH, 140)));

        ExerciseSessionService realExerciseService = new ExerciseSessionService();
        ProtocolSessionService realService = new ProtocolSessionService(realExerciseService);
        ProtocolSession session = realService.startProtocol(protocol);

        for (int t = 0; t < 60 && session.getState() == SessionState.RUNNING; t++) {
            realService.advanceSession(1);
        }
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertFalse(realService.canResumeSafely(), "Heart rate still above 140 BPM");

        for (int t = 0; t < 60 && !realService.canResumeSafely(); t++) {
            realService.advanceSession(1);
        }
        assertTrue(realExerciseService.getCurrentTelemetry().getHeartRateBpm() <= 140);

        int elapsed = realExerciseService.getCurrentSession().getElapsedSeconds();
        realService.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(elapsed, realExerciseService.getCurrentSession().getElapsedSeconds());
    }
}
