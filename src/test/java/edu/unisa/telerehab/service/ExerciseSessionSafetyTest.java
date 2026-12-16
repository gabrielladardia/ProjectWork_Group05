/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import edu.unisa.telerehab.model.SessionState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import edu.unisa.medsim.PatientTelemetrySimulator;

/**
 * Tests automatic safety pause, recovery telemetry
 * and safety-related session notifications.
 *
 * @author Anna
 */
class ExerciseSessionSafetyTest {

    private final RehabilitationExercise exercise =
            new RehabilitationExercise(
                    "Walking", "Leg",
                    60, null, IntensityLevel.MEDIUM, 160);

    private final SafetyViolation heartRateViolation =
            new SafetyViolation(
                    SafetyParameter.HEART_RATE, 170, 160);

    private final SafetyViolation painViolation =
            new SafetyViolation(
                    SafetyParameter.PAIN_SCORE, 8, 7);
    
    private final SafetyViolation spo2Violation =
            new SafetyViolation(
                    SafetyParameter.SPO2, 88, 90);    

    /**
     * Records safety notifications for verification.
     */
    private static class RecordingSafetyListener
            implements SafetySessionListener {

        private final List<List<SafetyViolation>> pauses =
                new ArrayList<>();
        
        private final List<List<SafetyViolation>> updates =
                new ArrayList<>();

        private int endedCount;

        @Override
        public void onSafetyPaused(
                List<SafetyViolation> violations) {
            pauses.add(violations);
        }

        @Override
        public void onSafetyPauseEnded() {
            endedCount++;
        }
        
        @Override
        public void onSafetyViolationsUpdated(
        List<SafetyViolation> violations) {

            updates.add(violations);
        }
    }
    
    /**
     * Verifies that exercise execution continues normally
     * when no safety violations are detected.
     */
    @Test
    void testSafeExerciseContinuesNormally() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> List.of());

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertTrue(listener.pauses.isEmpty());

        service.advanceSession(50);

        assertEquals(SessionState.COMPLETED, session.getState());
        assertFalse(service.isTelemetryActive());
        assertEquals(0, listener.endedCount);
    }

    /**
     * Verifies that simultaneous safety violations trigger
     * a single safety pause and a single notification.
     */    
    @Test
    void testSimultaneousViolationsTriggerSingleSafetyPause() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() >= 10
                                ? List.of(heartRateViolation, painViolation)
                                : List.of());

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(5);
        service.advanceSession(5);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(5, session.getElapsedSeconds());
        assertTrue(service.hasActiveSession());
        assertTrue(service.isTelemetryActive());

        assertEquals(1, listener.pauses.size());
        assertEquals(
                List.of(heartRateViolation, painViolation),
                listener.pauses.get(0));

        service.advanceSession(1);

        assertEquals(1, listener.pauses.size());
    }
    
    /**
     * Verifies that recovery telemetry continues without
     * advancing exercise progress during a safety pause.
     */
    @Test
    void testRecoveryTelemetryPreservesProgress() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() == 10
                                ? List.of(heartRateViolation)
                                : List.of());

        List<TelemetrySample> received = new ArrayList<>();
        service.addTelemetryListener(received::add);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(5);
        service.advanceSession(5);

        int progress = session.getProgress();

        TelemetrySample before = service.getCurrentTelemetry();
        TelemetrySample recovery = service.advanceSession(3);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(progress, session.getProgress());
        assertEquals(5, session.getElapsedSeconds());

        assertEquals(before.getElapsedSeconds() + 3,
                recovery.getElapsedSeconds());

        assertSame(recovery, service.getCurrentTelemetry());
        assertSame(recovery, received.get(received.size() - 1));

        assertThrows(IllegalStateException.class,
                service::resumeSession);

        assertTrue(service.isTelemetryActive());
    }
    
    /**
     * Verifies that a safety violation takes precedence
     * over exercise completion.
     */
    @Test
    void testSafetyViolationPreventsExerciseCompletion() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() >= 60
                                ? List.of(heartRateViolation)
                                : List.of());

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(59);
        service.advanceSession(1);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(59, session.getElapsedSeconds());
        assertFalse(session.isCompleted());
        assertTrue(service.isTelemetryActive());
    }
    
    /**
     * Verifies that stopping a safety-paused session terminates
     * telemetry and notifies the registered listener only once.
     */
    @Test
    void testStopEndsSafetyPauseAndNotifiesListener() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> List.of(heartRateViolation));

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.stopSession();

        assertEquals(SessionState.STOPPED, session.getState());
        assertFalse(service.hasActiveSession());
        assertFalse(service.isTelemetryActive());
        assertEquals(1, listener.pauses.size());
        assertEquals(1, listener.endedCount);

        assertThrows(IllegalStateException.class,
                service::stopSession);

        assertEquals(1, listener.endedCount);
    }
    
    /**
     * Verifies that protocol safety events are deferred until
     * explicit publication and are not duplicated.
     */
    @Test
    void testProtocolSafetyNotificationsAreDeferred() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> List.of(heartRateViolation));

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startProtocolExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertTrue(listener.pauses.isEmpty());

        service.publishPendingSafetyEvents();
        service.publishPendingSafetyEvents();

        assertEquals(1, listener.pauses.size());

        service.stopSession();

        assertEquals(0, listener.endedCount);

        service.publishPendingSafetyEvents();
        service.publishPendingSafetyEvents();

        assertEquals(1, listener.endedCount);
    }
    
    /**
     * Verifies that the default safety detector automatically
     * suspends execution when a physiological threshold is exceeded.
     */    
    @Test
    void testDefaultDetectorTriggersSafetyPause() {

        ExerciseSessionService service =
                new ExerciseSessionService();

        RehabilitationExercise cardiacExercise =
                new RehabilitationExercise(
                        "Knee Extension", "Knee",
                        60, null, IntensityLevel.MEDIUM, 120);

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                cardiacExercise, ClinicalProfileType.CARDIAC_REHAB);

        assertEquals(SessionState.RUNNING, session.getState());

        TelemetrySample sample = service.advanceSession(10);

        assertTrue(sample.getHeartRateBpm() > 120);
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());

        assertEquals(1, listener.pauses.size());

        assertTrue(listener.pauses.get(0).stream()
                .anyMatch(violation ->
                        violation.getParameter() == SafetyParameter.HEART_RATE));
    }
    
    /**
     * Verifies that recovery mode preserves completed repetitions
     * and maintains continuity of the physiological simulation.
     */
    @Test
    void testRecoveryModePreservesRepetitionsAndSimulationState() {

        RehabilitationExercise repetitionExercise =
                new RehabilitationExercise(
                        "Squat", "Leg",
                        null, 20, IntensityLevel.MEDIUM, 160);

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() == 10
                                ? List.of(heartRateViolation)
                                : List.of());

        PatientTelemetrySimulator reference =
                new PatientTelemetrySimulator(
                        ClinicalProfileType.ATHLETIC,
                        ExerciseSessionService.DEFAULT_SEED);

        ExerciseSession session = service.startExercise(
                repetitionExercise, ClinicalProfileType.ATHLETIC);

        int intensity = repetitionExercise.getIntensityLevel()
                .getSimulatorIntensity();

        service.advanceSession(5);
        reference.step(5, intensity, false);

        service.advanceSession(5);
        reference.step(5, intensity, false);

        int repetitions = session.getCompletedRepetitions();

        TelemetrySample expected = reference.step(3, 0, true);
        TelemetrySample actual = service.advanceSession(3);

        assertEquals(expected.getElapsedSeconds(),
                actual.getElapsedSeconds());

        assertEquals(expected.getHeartRateBpm(),
                actual.getHeartRateBpm(), 1e-9);

        assertEquals(expected.getSpo2Percentage(),
                actual.getSpo2Percentage(), 1e-9);

        assertEquals(expected.getFatigueIndex(),
                actual.getFatigueIndex(), 1e-9);

        assertEquals(expected.getPainScore(),
                actual.getPainScore());

        assertEquals(1, repetitions);
        assertEquals(repetitions, session.getCompletedRepetitions());
        assertEquals(5, session.getElapsedSeconds());
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
    }
    
    /**
     * Verifies that duplicate listener registrations are prevented
     * and removed listeners no longer receive notifications.
     */
    @Test
    void testSafetyListenerRegistrationAndRemoval() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> List.of(heartRateViolation));

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);
        service.addSafetySessionListener(listener);

        service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        assertEquals(1, listener.pauses.size());

        service.removeSafetySessionListener(listener);

        service.stopSession();

        assertEquals(0, listener.endedCount);
    }
    
    /**
     * Verifies that null safety listeners cannot be registered.
     */
    @Test
    void testNullSafetyListenerIsRejected() {

        ExerciseSessionService service =
                new ExerciseSessionService();

        assertThrows(IllegalArgumentException.class,
                () -> service.addSafetySessionListener(null));
    }
    
    /**
     * Verifies that new violations are detected during recovery
     * without losing the original cause of the safety pause
     * or triggering another state transition.
     */
    @Test
    void testNewViolationsDetectedDuringRecovery() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> {

                            int time = sample.getElapsedSeconds();

                            if (time == 5) {
                                return List.of(heartRateViolation);
                            }

                            if (time == 6) {
                                return List.of(
                                        heartRateViolation, spo2Violation);
                            }

                            if (time == 7) {
                                return List.of(spo2Violation);
                            }

                            return List.of();
                        });

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(4);
        service.advanceSession(1);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());

        assertEquals(List.of(heartRateViolation),
                service.getSafetyPauseViolations());

        assertEquals(List.of(heartRateViolation),
                service.getCurrentSafetyViolations());

        // A new violation appears during recovery.
        service.advanceSession(1);

        assertEquals(List.of(heartRateViolation, spo2Violation),
                service.getCurrentSafetyViolations());

        // Heart rate returns within its safe range.
        service.advanceSession(1);

        assertEquals(List.of(spo2Violation),
                service.getCurrentSafetyViolations());

        // All monitored parameters return within their safe ranges.
        service.advanceSession(1);

        assertTrue(service.getCurrentSafetyViolations().isEmpty());

        assertEquals(List.of(heartRateViolation),
                service.getSafetyPauseViolations());

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(4, session.getElapsedSeconds());
        assertEquals(1, listener.pauses.size());
        assertEquals(0, listener.endedCount);

        assertEquals(List.of(
                List.of(heartRateViolation, spo2Violation),
                List.of(spo2Violation),
                List.of()), listener.updates);
    }

    /**
     * Verifies that stopping a safety-paused session clears
     * both original and current safety violations.
     */
    @Test
    void testSafetyViolationsClearedAfterStop() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() >= 5
                                ? List.of(heartRateViolation)
                                : List.of());

        service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(5);

        assertFalse(service.getSafetyPauseViolations().isEmpty());
        assertFalse(service.getCurrentSafetyViolations().isEmpty());

        service.stopSession();

        assertTrue(service.getSafetyPauseViolations().isEmpty());
        assertTrue(service.getCurrentSafetyViolations().isEmpty());

        ExerciseSession nextSession = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        assertEquals(SessionState.RUNNING, nextSession.getState());
        assertTrue(service.getSafetyPauseViolations().isEmpty());
        assertTrue(service.getCurrentSafetyViolations().isEmpty());
    }

    /**
     * Verifies that recovery safety updates for protocol exercises
     * are deferred until explicit event publication.
     */
    @Test
    void testProtocolRecoveryUpdatesAreDeferred() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() == 0
                                ? List.of(heartRateViolation)
                                : List.of(spo2Violation));

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startProtocolExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.publishPendingSafetyEvents();

        service.advanceSession(1);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());

        assertEquals(List.of(spo2Violation),
                service.getCurrentSafetyViolations());

        assertTrue(listener.updates.isEmpty());

        service.publishPendingSafetyEvents();
        service.publishPendingSafetyEvents();

        assertEquals(1, listener.updates.size());

        assertEquals(List.of(spo2Violation),
                listener.updates.get(0));
    }
    
    /**
     * Verifies that resumption is rejected while any
     * monitored parameter remains outside its safety threshold.
     */
    @Test
    void testUnsafeResumptionIsRejected() {

        for (SafetyViolation violation : List.of(
                heartRateViolation, painViolation, spo2Violation)) {

            ExerciseSessionService service =
                    new ExerciseSessionService(
                            ExerciseSessionService.DEFAULT_SEED,
                            (sample, ex) -> List.of(violation));

            RecordingSafetyListener listener =
                    new RecordingSafetyListener();

            service.addSafetySessionListener(listener);

            ExerciseSession session = service.startExercise(
                    exercise, ClinicalProfileType.ATHLETIC);

            assertFalse(service.canResumeSafely());

            assertThrows(IllegalStateException.class,
                    service::resumeAfterSafetyConfirmation);

            assertEquals(SessionState.SAFETY_PAUSED,
                    session.getState());

            assertEquals(0, listener.endedCount);
            assertTrue(service.isTelemetryActive());
        }
    }

    /**
     * Verifies that safe recovery requires explicit confirmation
     * and that resumption preserves exercise and simulation state.
     */
    @Test
    void testConfirmedResumePreservesSimulationState() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() == 5
                                ? List.of(heartRateViolation)
                                : List.of());

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        PatientTelemetrySimulator reference =
                new PatientTelemetrySimulator(
                        ClinicalProfileType.ATHLETIC,
                        ExerciseSessionService.DEFAULT_SEED);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        int intensity = exercise.getIntensityLevel()
                .getSimulatorIntensity();

        service.advanceSession(4);
        reference.step(4, intensity, false);

        service.advanceSession(1);
        reference.step(1, intensity, false);

        assertFalse(service.canResumeSafely());

        service.advanceSession(3);
        reference.step(3, 0, true);

        assertTrue(service.canResumeSafely());
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(4, session.getElapsedSeconds());
        assertEquals(0, listener.endedCount);

        TelemetrySample beforeResume = service.getCurrentTelemetry();

        service.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, session.getState());
        assertSame(session, service.getCurrentSession());
        assertEquals(4, session.getElapsedSeconds());
        assertSame(beforeResume, service.getCurrentTelemetry());
        assertTrue(service.isTelemetryActive());
        assertTrue(service.getSafetyPauseViolations().isEmpty());
        assertTrue(service.getCurrentSafetyViolations().isEmpty());
        assertEquals(1, listener.endedCount);

        TelemetrySample expected = reference.step(1, intensity, false);
        TelemetrySample actual = service.advanceSession(1);

        assertEquals(5, session.getElapsedSeconds());
        assertEquals(expected.getElapsedSeconds(),
                actual.getElapsedSeconds());
        assertEquals(expected.getHeartRateBpm(),
                actual.getHeartRateBpm(), 1e-9);
        assertEquals(expected.getSpo2Percentage(),
                actual.getSpo2Percentage(), 1e-9);
        assertEquals(expected.getFatigueIndex(),
                actual.getFatigueIndex(), 1e-9);
        assertEquals(expected.getPainScore(),
                actual.getPainScore());

        assertThrows(IllegalStateException.class,
                service::resumeAfterSafetyConfirmation);

        assertEquals(1, listener.endedCount);
    }

    /**
     * Verifies that safety conditions are revalidated
     * immediately before confirmed resumption.
     */
    @Test
    void testSafetyConditionsRevalidatedBeforeConfirmation() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> {

                            if (sample.getElapsedSeconds() == 0) {
                                return List.of(heartRateViolation);
                            }

                            if (sample.getElapsedSeconds() >= 2) {
                                return List.of(spo2Violation);
                            }

                            return List.of();
                        });

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(1);

        // The clinician requests resumption.
        assertTrue(service.canResumeSafely());

        // A new violation appears before confirmation.
        service.advanceSession(1);

        assertThrows(IllegalStateException.class,
                service::resumeAfterSafetyConfirmation);

        assertFalse(service.canResumeSafely());
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(List.of(spo2Violation),
                service.getCurrentSafetyViolations());
        assertEquals(0, listener.endedCount);
    }
    
    /**
     * Verifies that invalid telemetry prevents safety resumption.
     */
    @Test
    void testInvalidTelemetryPreventsResumption() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() == 0
                                ? List.of(heartRateViolation)
                                : List.of());

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        TelemetrySample[] invalidSamples = {
            new TelemetrySample(1, Double.NaN, 98, 1, 0),
            new TelemetrySample(1, 80, 105, 1, 0),
            new TelemetrySample(1, 80, 98, 1, 11)
        };

        for (TelemetrySample sample : invalidSamples) {

            session.updateTelemetry(sample);

            assertFalse(service.canResumeSafely());

            assertThrows(IllegalStateException.class,
                    service::resumeAfterSafetyConfirmation);

            assertEquals(SessionState.SAFETY_PAUSED,
                    session.getState());
        }
    }
    
    /**
     * Verifies that confirmed resumption requires
     * an active safety-paused session.
     */
    @Test
    void testConfirmedResumeWithoutSafetyPauseIsRejected() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) -> List.of());

        assertFalse(service.canResumeSafely());

        assertThrows(IllegalStateException.class,
                service::resumeAfterSafetyConfirmation);

        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        assertFalse(service.canResumeSafely());

        service.pauseSession();

        assertFalse(service.canResumeSafely());

        assertThrows(IllegalStateException.class,
                service::resumeAfterSafetyConfirmation);

        // Ordinary resumption remains unaffected.
        service.resumeSession();

        assertEquals(SessionState.RUNNING, session.getState());
    } 
    
    /**
     * Verifies that protocol resumption notifications
     * are deferred until explicit event publication.
     */
    @Test
    void testProtocolConfirmedResumeNotificationIsDeferred() {

        ExerciseSessionService service =
                new ExerciseSessionService(
                        ExerciseSessionService.DEFAULT_SEED,
                        (sample, ex) ->
                                sample.getElapsedSeconds() == 0
                                ? List.of(heartRateViolation)
                                : List.of());

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startProtocolExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.publishPendingSafetyEvents();

        service.advanceSession(1);
        service.publishPendingSafetyEvents();

        assertTrue(service.canResumeSafely());

        service.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(0, listener.endedCount);

        service.publishPendingSafetyEvents();
        service.publishPendingSafetyEvents();

        assertEquals(1, listener.endedCount);
    }   
    
    /**
     * Verifies confirmed safety resumption using the real
     * telemetry simulator and the default safety detector.
     */
    @Test
    void testConfirmedResumeWithDefaultDetector() {

        ExerciseSessionService service =
                new ExerciseSessionService();

        RehabilitationExercise cardiacExercise =
                new RehabilitationExercise(
                        "Knee Extension", "Knee",
                        60, null, IntensityLevel.MEDIUM, 120);

        RecordingSafetyListener listener =
                new RecordingSafetyListener();

        service.addSafetySessionListener(listener);

        ExerciseSession session = service.startExercise(
                cardiacExercise, ClinicalProfileType.CARDIAC_REHAB);

        service.advanceSession(10);

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertFalse(service.canResumeSafely());

        int progressBeforeRecovery = session.getElapsedSeconds();

        // Generate recovery telemetry within a bounded simulation time.
        final int MAX_RECOVERY_SECONDS = 120;

        for (int i = 0; i < MAX_RECOVERY_SECONDS
                && !service.canResumeSafely(); i++) {
            service.advanceSession(1);
        }

        assertTrue(service.canResumeSafely(),
                "Safety conditions were not restored within the recovery limit.");

        assertTrue(service.canResumeSafely());
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(progressBeforeRecovery, session.getElapsedSeconds());
        assertEquals(0, listener.endedCount);

        TelemetrySample beforeResume = service.getCurrentTelemetry();

        service.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(progressBeforeRecovery, session.getElapsedSeconds());
        assertSame(beforeResume, service.getCurrentTelemetry());
        assertTrue(service.isTelemetryActive());
        assertEquals(1, listener.endedCount);
        assertTrue(service.getSafetyPauseViolations().isEmpty());
        assertTrue(service.getCurrentSafetyViolations().isEmpty());
    }
}
