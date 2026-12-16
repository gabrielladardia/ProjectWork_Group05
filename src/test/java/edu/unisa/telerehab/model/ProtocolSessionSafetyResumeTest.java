package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the confirmed resumption of a safety-paused protocol session
 * (State pattern) - US2.06, T2.06.8.
 *
 * @author Francesco
 */
class ProtocolSessionSafetyResumeTest {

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

    @BeforeEach
    void setUp() {
        session = new ProtocolSession(createProtocol());
        session.start();
    }

    @Test
    void testConfirmedResumptionReturnsToRunning() {
        session.safetyPause();

        session.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, session.getState());
        assertTrue(session.isActive());
    }

    @Test
    void testConfirmedResumptionPreservesProgress() {
        session.completeCurrentExercise();
        session.safetyPause();

        session.resumeAfterSafetyConfirmation();

        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals("Squat", session.getCurrentExercise().getName());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
    }

    @Test
    void testConfirmedResumptionIsRejectedWhenNotSafetyPaused() {
        assertThrows(IllegalStateException.class, session::resumeAfterSafetyConfirmation,
                "RUNNING");

        session.pause();
        assertThrows(IllegalStateException.class, session::resumeAfterSafetyConfirmation,
                "PAUSED: the ordinary resume must be used");
        assertEquals(SessionState.PAUSED, session.getState());

        ProtocolSession idle = new ProtocolSession(createProtocol());
        assertThrows(IllegalStateException.class, idle::resumeAfterSafetyConfirmation, "IDLE");
    }

    @Test
    void testConfirmedResumptionIsRejectedAfterStop() {
        session.safetyPause();
        session.stop();

        assertThrows(IllegalStateException.class, session::resumeAfterSafetyConfirmation);
        assertEquals(SessionState.STOPPED, session.getState());
    }

    @Test
    void testOrdinaryResumeRemainsUnavailableInSafetyPause() {
        session.safetyPause();

        assertThrows(IllegalStateException.class, session::resume);
        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
    }

    @Test
    void testResumedProtocolCanAdvanceAndBeModifiedAgain() {
        session.safetyPause();
        session.resumeAfterSafetyConfirmation();

        session.addUpcomingExercise(new RehabilitationExercise(
                "Arm Raise", "Arm", null, 10, IntensityLevel.LOW, 110));
        session.completeCurrentExercise();
        session.skipCurrentExercise();

        assertEquals(4, session.getTotalExerciseCount());
        assertEquals(2, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(1, session.getSkippedExerciseCount());
    }

    @Test
    void testResumedProtocolCanBeSafetyPausedAgain() {
        session.safetyPause();
        session.resumeAfterSafetyConfirmation();

        session.safetyPause();

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
    }
}
