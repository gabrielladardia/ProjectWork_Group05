package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SessionState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import edu.unisa.medsim.TelemetrySample;

/**
 * Tests the execution of a single exercise through the exercise session service (US1.12).
 */
class ExerciseSessionServiceTest {

    private static final int DURATION_SECONDS = 30;

    private final ExerciseSessionService service = new ExerciseSessionService();

    private final RehabilitationExercise exercise = new RehabilitationExercise(
            "Arm Raises", "Upper Limb", DURATION_SECONDS, null, IntensityLevel.LOW, 130);

    @Test
    void testNoSessionBeforeStart() {
        assertNull(service.getCurrentSession());
        assertFalse(service.hasActiveSession());
    }

    @Test
    void testStartExerciseWithSelectedExerciseAndProfile() {
        ExerciseSession session = service.startExercise(exercise, ClinicalProfileType.HYPERTENSIVE);

        assertNotNull(session);
        assertNotSame(exercise, session.getExercise());
        assertEquals(exercise.getName(),
                session.getExercise().getName());        
        assertEquals(ClinicalProfileType.HYPERTENSIVE, session.getPatientProfile());
        assertEquals(SessionState.RUNNING, session.getState());
        assertSame(session, service.getCurrentSession());
        assertTrue(service.hasActiveSession());
    }

    @Test
    void testStartExerciseWithoutProfileIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.startExercise(exercise, null));

        assertNull(service.getCurrentSession());
        assertFalse(service.hasActiveSession());
    }

    @Test
    void testStartWithoutExerciseIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.startExercise(null, ClinicalProfileType.ATHLETIC));

        assertNull(service.getCurrentSession());
    }

    @Test
    void testCannotStartWhileAnotherSessionIsActive() {
        ExerciseSession first = service.startExercise(exercise, ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class,
                () -> service.startExercise(exercise, ClinicalProfileType.CARDIAC_REHAB));

        assertSame(first, service.getCurrentSession());
    }

    @Test
    void testAdvanceSessionUpdatesCurrentSession() {
        ExerciseSession session = service.startExercise(exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);

        assertEquals(10, session.getElapsedSeconds());
        assertTrue(service.hasActiveSession());
    }

    @Test
    void testAdvanceWithoutSessionIsRejected() {
        assertThrows(IllegalStateException.class, () -> service.advanceSession(1));
    }

    @Test
    void testExerciseRunsUntilCompletion() {
        ExerciseSession session = service.startExercise(exercise, ClinicalProfileType.FRAGILE_ELDERLY);

        for (int t = 0; t < DURATION_SECONDS; t++) {
            service.advanceSession(1);
        }

        assertTrue(session.isCompleted());
        assertFalse(service.hasActiveSession());
        assertThrows(IllegalStateException.class, () -> service.advanceSession(1));
    }

    @Test
    void testNewExerciseCanStartAfterCompletion() {
        service.startExercise(exercise, ClinicalProfileType.ATHLETIC);
        service.advanceSession(DURATION_SECONDS);

        ExerciseSession second = service.startExercise(exercise, ClinicalProfileType.PULMONARY_COPD);

        assertSame(second, service.getCurrentSession());
        assertEquals(SessionState.RUNNING, second.getState());
    }
    
    // ---------- Pause ----------

    //Checks that pausing preserves session progress and telemetry
    @Test
    void testPauseSession() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        TelemetrySample lastSample = service.getCurrentTelemetry();

        service.pauseSession();

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertSame(session, service.getCurrentSession());
        assertSame(lastSample, service.getCurrentTelemetry());
        assertTrue(service.hasActiveSession());
        assertTrue(service.isTelemetryActive());
    }

    //Checks that a session cannot be paused before starting
    @Test
    void testPauseWithoutSessionIsRejected() {
        assertThrows(IllegalStateException.class,
                () -> service.pauseSession());
    }

    //Checks that progress and telemetry cannot advance while paused
    @Test
    void testAdvanceWhilePaused() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        service.pauseSession();

        TelemetrySample lastSample = service.getCurrentTelemetry();

        assertThrows(IllegalStateException.class,
                () -> service.advanceSession(1));

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertSame(lastSample, service.getCurrentTelemetry());
    }
    
    // ---------- Resume ----------

    //Checks that resuming preserves session progress and telemetry
    @Test
    void testResumeSession() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        service.pauseSession();

        TelemetrySample lastSample = service.getCurrentTelemetry();

        service.resumeSession();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertSame(session, service.getCurrentSession());
        assertSame(lastSample, service.getCurrentTelemetry());
        assertTrue(service.hasActiveSession());
        assertTrue(service.isTelemetryActive());
    }

    //Checks that a session cannot be resumed before starting
    @Test
    void testResumeWithoutSessionIsRejected() {
        assertThrows(IllegalStateException.class,
                () -> service.resumeSession());
    }

    //Checks that progress and telemetry advance after resuming
    @Test
    void testAdvanceAfterResume() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        service.pauseSession();

        TelemetrySample lastSample = service.getCurrentTelemetry();

        service.resumeSession();
        service.advanceSession(5);

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(15, session.getElapsedSeconds());
        assertNotSame(lastSample, service.getCurrentTelemetry());
        assertTrue(service.isTelemetryActive());
        assertEquals(10, lastSample.getElapsedSeconds());
        assertEquals(15, service.getCurrentTelemetry().getElapsedSeconds());
    }
    
    // ---------- Stop ----------

    //Checks that stopping a running session terminates telemetry
    @Test
    void testStopWhileRunning() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        TelemetrySample lastSample = service.getCurrentTelemetry();

        service.stopSession();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertSame(lastSample, service.getCurrentTelemetry());
        assertFalse(service.hasActiveSession());
        assertFalse(service.isTelemetryActive());
    }

    //Checks that a paused session can be stopped
    @Test
    void testStopWhilePaused() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        service.pauseSession();
        service.stopSession();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertFalse(service.hasActiveSession());
        assertFalse(service.isTelemetryActive());
    }

    //Checks that a session cannot be stopped before starting
    @Test
    void testStopWithoutSessionIsRejected() {
        assertThrows(IllegalStateException.class,
                () -> service.stopSession());
    }

    //Checks that progress and telemetry cannot advance after stopping
    @Test
    void testAdvanceAfterStop() {
        ExerciseSession session = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.advanceSession(10);
        service.stopSession();

        TelemetrySample lastSample = service.getCurrentTelemetry();

        assertThrows(IllegalStateException.class,
                () -> service.advanceSession(1));

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertSame(lastSample, service.getCurrentTelemetry());
        assertFalse(service.isTelemetryActive());
    }

    //Checks that a new exercise can start after stopping
    @Test
    void testNewExerciseCanStartAfterStop() {
        ExerciseSession first = service.startExercise(
                exercise, ClinicalProfileType.ATHLETIC);

        service.stopSession();

        ExerciseSession second = service.startExercise(
                exercise, ClinicalProfileType.CARDIAC_REHAB);

        assertNotSame(first, second);
        assertSame(second, service.getCurrentSession());
        assertEquals(SessionState.STOPPED, first.getState());
        assertEquals(SessionState.RUNNING, second.getState());
        assertEquals(0, second.getElapsedSeconds());
        assertTrue(service.hasActiveSession());
        assertTrue(service.isTelemetryActive());
    }
}
