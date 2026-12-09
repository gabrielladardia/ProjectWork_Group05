package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SessionState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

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
        assertSame(exercise, session.getExercise());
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
}
