package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the Safety-Paused state of a protocol session (State pattern)
 * - US2.04, T2.04.10.
 *
 * @author Francesco
 */
class ProtocolSessionSafetyPauseTest {

    private ProtocolSession session;

    private static TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation",
                ClinicalProfileType.CARDIAC_REHAB);

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                "Squat", "Leg", 40, null, IntensityLevel.MEDIUM, 130)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise(
                "Walking", "Cardio", 60, null, IntensityLevel.LOW, 110)));

        return protocol;
    }

    private static RehabilitationExercise extraExercise() {
        return new RehabilitationExercise("Arm Raise", "Arm", null, 10, IntensityLevel.LOW, 110);
    }

    @BeforeEach
    void setUp() {
        session = new ProtocolSession(createProtocol());
        session.start();
    }

    // AC1 – Transition to the Safety-Paused state

    @Test
    void testRunningProtocolCanBeSafetyPaused() {
        session.safetyPause();

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertTrue(session.isActive(), "A safety-paused protocol is still active");
    }

    @Test
    void testSafetyPauseIsRejectedWhenNotRunning() {
        ProtocolSession idle = new ProtocolSession(createProtocol());
        assertThrows(IllegalStateException.class, idle::safetyPause);

        session.pause();
        assertThrows(IllegalStateException.class, session::safetyPause);
        assertEquals(SessionState.PAUSED, session.getState());
    }

    @Test
    void testSafetyPauseIsRejectedWhenAlreadySafetyPaused() {
        session.safetyPause();

        assertThrows(IllegalStateException.class, session::safetyPause);
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
    }

    @Test
    void testSafetyPauseIsRejectedAfterTermination() {
        session.stop();
        assertThrows(IllegalStateException.class, session::safetyPause);

        ProtocolSession completed = new ProtocolSession(createProtocol());
        completed.start();
        completed.completeCurrentExercise();
        completed.completeCurrentExercise();
        completed.completeCurrentExercise();
        assertEquals(SessionState.COMPLETED, completed.getState());
        assertThrows(IllegalStateException.class, completed::safetyPause);
    }

    // AC2 – Progress preservation

    @Test
    void testSafetyPausePreservesProtocolProgress() {
        session.completeCurrentExercise();
        session.skipCurrentExercise();

        session.safetyPause();

        assertEquals(2, session.getCurrentExerciseIndex());
        assertEquals("Walking", session.getCurrentExercise().getName());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(1, session.getSkippedExerciseCount());
        assertTrue(session.isExerciseSkipped(1));
        assertEquals(3, session.getTotalExerciseCount());
    }

    @Test
    void testCannotAdvanceToNextExerciseDuringSafetyPause() {
        session.safetyPause();

        assertThrows(IllegalStateException.class, session::completeCurrentExercise);
        assertThrows(IllegalStateException.class, session::skipCurrentExercise);

        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertFalse(session.isExerciseSkipped(0));
    }

    @Test
    void testCannotModifyUpcomingExercisesDuringSafetyPause() {
        session.safetyPause();

        assertThrows(IllegalStateException.class, () -> session.addUpcomingExercise(extraExercise()));
        assertThrows(IllegalStateException.class, () -> session.removeUpcomingExercise(1));

        assertEquals(3, session.getTotalExerciseCount());
    }

    @Test
    void testOrdinaryPauseAndResumeAreRejectedDuringSafetyPause() {
        session.safetyPause();

        assertThrows(IllegalStateException.class, session::pause);
        assertThrows(IllegalStateException.class, session::resume);
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
    }

    // Termination during a safety pause

    @Test
    void testSafetyPausedProtocolCanBeStopped() {
        session.completeCurrentExercise();
        session.safetyPause();

        session.stop();

        assertEquals(SessionState.STOPPED, session.getState());
        assertFalse(session.isActive());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
    }

    @Test
    void testIsActiveReflectsProtocolState() {
        assertFalse(new ProtocolSession(createProtocol()).isActive(), "IDLE");
        assertTrue(session.isActive(), "RUNNING");

        session.pause();
        assertTrue(session.isActive(), "PAUSED");

        session.resume();
        session.safetyPause();
        assertTrue(session.isActive(), "SAFETY_PAUSED");

        session.stop();
        assertFalse(session.isActive(), "STOPPED");
    }
}
