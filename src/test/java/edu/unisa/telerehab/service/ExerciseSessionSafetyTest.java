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

    /**
     * Records safety notifications for verification.
     */
    private static class RecordingSafetyListener
            implements SafetySessionListener {

        private final List<List<SafetyViolation>> pauses =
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
    }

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
}

