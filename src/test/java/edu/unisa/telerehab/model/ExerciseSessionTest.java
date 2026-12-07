package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SessionState;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the exercise session model: creation, start, progress tracking
 * and completion, for both duration-based and repetition-based exercises (US1.12).
 */
class ExerciseSessionTest {

    private static final int DURATION_SECONDS = 60;
    private static final int TARGET_REPETITIONS = 15;

    private RehabilitationExercise durationExercise() {
        return new RehabilitationExercise("Stationary Bike", "Cardio",
                DURATION_SECONDS, null, IntensityLevel.MEDIUM, 150);
    }

    private RehabilitationExercise repetitionExercise() {
        return new RehabilitationExercise("Squat", "Lower Limb",
                null, TARGET_REPETITIONS, IntensityLevel.LOW, 140);
    }

    private ExerciseSession startedSession(RehabilitationExercise exercise) {
        ExerciseSession session = new ExerciseSession(exercise, ClinicalProfileType.HYPERTENSIVE);
        session.start();
        return session;
    }

    private void advanceSeconds(ExerciseSession session, int seconds) {
        for (int t = 0; t < seconds; t++) {
            session.advance(1);
        }
    }

    // ---------- Creation (AC1) ----------

    @Test
    void testNewSessionIsIdleWithNoProgress() {
        RehabilitationExercise exercise = durationExercise();
        ExerciseSession session = new ExerciseSession(exercise, ClinicalProfileType.ATHLETIC);

        assertSame(exercise, session.getExercise());
        assertEquals(ClinicalProfileType.ATHLETIC, session.getPatientProfile());
        assertEquals(SessionState.IDLE, session.getState());
        assertEquals(0, session.getElapsedSeconds());
        assertEquals(0, session.getCompletedRepetitions());
        assertFalse(session.isActive());
        assertFalse(session.isCompleted());
    }

    @Test
    void testSessionWithoutPatientProfileIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ExerciseSession(durationExercise(), null));
    }

    @Test
    void testSessionWithoutExerciseIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new ExerciseSession(null, ClinicalProfileType.ATHLETIC));
    }

    @Test
    void testSessionWithInvalidExerciseIsRejected() {
        RehabilitationExercise invalid = new RehabilitationExercise("", "Cardio",
                DURATION_SECONDS, null, IntensityLevel.MEDIUM, 150);

        assertThrows(IllegalArgumentException.class,
                () -> new ExerciseSession(invalid, ClinicalProfileType.ATHLETIC));
    }

    @Test
    void testSessionCanUseEveryPatientProfile() {
        for (ClinicalProfileType profile : ClinicalProfileType.values()) {
            ExerciseSession session = new ExerciseSession(durationExercise(), profile);
            assertEquals(profile, session.getPatientProfile());
        }
    }

    @Test
    void testTargetOfDurationBasedExercise() {
        ExerciseSession session = new ExerciseSession(durationExercise(), ClinicalProfileType.ATHLETIC);

        assertTrue(session.isDurationBased());
        assertEquals(DURATION_SECONDS, session.getTarget());
    }

    @Test
    void testTargetOfRepetitionBasedExercise() {
        ExerciseSession session = new ExerciseSession(repetitionExercise(), ClinicalProfileType.ATHLETIC);

        assertFalse(session.isDurationBased());
        assertEquals(TARGET_REPETITIONS, session.getTarget());
    }

    // ---------- Start (AC2) ----------

    @Test
    void testStartMovesSessionToRunning() {
        ExerciseSession session = startedSession(durationExercise());

        assertEquals(SessionState.RUNNING, session.getState());
        assertTrue(session.isActive());
    }

    @Test
    void testSessionCannotBeStartedTwice() {
        ExerciseSession session = startedSession(durationExercise());

        assertThrows(IllegalStateException.class, session::start);
    }

    // ---------- Progress tracking (AC3) ----------

    @Test
    void testCannotAdvanceBeforeStart() {
        ExerciseSession session = new ExerciseSession(durationExercise(), ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> session.advance(1));
        assertEquals(0, session.getElapsedSeconds());
    }

    @Test
    void testTimeStepMustBePositive() {
        ExerciseSession session = startedSession(durationExercise());

        assertThrows(IllegalArgumentException.class, () -> session.advance(0));
        assertThrows(IllegalArgumentException.class, () -> session.advance(-1));
        assertEquals(0, session.getElapsedSeconds());
    }

    @Test
    void testDurationBasedProgressTracksElapsedTime() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, 25);

        assertEquals(25, session.getElapsedSeconds());
        assertEquals(25, session.getProgress());
        assertEquals(0, session.getCompletedRepetitions());
        assertEquals(SessionState.RUNNING, session.getState());
    }

    @Test
    void testRepetitionsAreSimulatedFromElapsedTime() {
        ExerciseSession session = startedSession(repetitionExercise());
        int secondsPerRepetition = ExerciseSession.SECONDS_PER_REPETITION;

        session.advance(secondsPerRepetition - 1);
        assertEquals(0, session.getCompletedRepetitions(), "No repetition before the first period");

        session.advance(1);
        assertEquals(1, session.getCompletedRepetitions(), "One repetition after one full period");

        session.advance(secondsPerRepetition * 3);
        assertEquals(4, session.getCompletedRepetitions());
        assertEquals(4, session.getProgress());
    }

    @Test
    void testRepetitionsDoNotDependOnTimeStepSize() {
        ExerciseSession stepByStep = startedSession(repetitionExercise());
        ExerciseSession singleStep = startedSession(repetitionExercise());

        advanceSeconds(stepByStep, 20);
        singleStep.advance(20);

        assertEquals(stepByStep.getCompletedRepetitions(), singleStep.getCompletedRepetitions());
    }

    // ---------- Completion (AC4) ----------

    @Test
    void testDurationBasedSessionIsNotCompletedBeforeTarget() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, DURATION_SECONDS - 1);

        assertFalse(session.isCompleted());
        assertEquals(SessionState.RUNNING, session.getState());
    }

    @Test
    void testDurationBasedSessionCompletesWhenDurationExpires() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, DURATION_SECONDS);

        assertTrue(session.isCompleted());
        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(DURATION_SECONDS, session.getElapsedSeconds());
        assertFalse(session.isActive());
    }

    @Test
    void testRepetitionBasedSessionCompletesWhenTargetIsReached() {
        ExerciseSession session = startedSession(repetitionExercise());
        int secondsToComplete = TARGET_REPETITIONS * ExerciseSession.SECONDS_PER_REPETITION;

        advanceSeconds(session, secondsToComplete - 1);
        assertFalse(session.isCompleted());
        assertEquals(TARGET_REPETITIONS - 1, session.getCompletedRepetitions());

        session.advance(1);
        assertTrue(session.isCompleted());
        assertEquals(TARGET_REPETITIONS, session.getCompletedRepetitions());
    }

    @Test
    void testProgressDoesNotExceedTargetWithLargeTimeStep() {
        ExerciseSession durationSession = startedSession(durationExercise());
        ExerciseSession repetitionSession = startedSession(repetitionExercise());

        durationSession.advance(DURATION_SECONDS * 2);
        repetitionSession.advance(1000);

        assertTrue(durationSession.isCompleted());
        assertEquals(DURATION_SECONDS, durationSession.getProgress());
        assertTrue(repetitionSession.isCompleted());
        assertEquals(TARGET_REPETITIONS, repetitionSession.getProgress());
    }

    @Test
    void testNoProgressAfterCompletion() {
        ExerciseSession session = startedSession(durationExercise());
        advanceSeconds(session, DURATION_SECONDS);

        assertThrows(IllegalStateException.class, () -> session.advance(1));
        assertEquals(DURATION_SECONDS, session.getElapsedSeconds());
        assertEquals(SessionState.COMPLETED, session.getState());
    }
}
