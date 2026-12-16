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

        assertNotSame(exercise, session.getExercise());

        assertEquals(exercise.getName(),
                session.getExercise().getName());
        assertEquals(exercise.getAnatomicalDistrict(),
                session.getExercise().getAnatomicalDistrict());
        assertEquals(exercise.getDuration(),
                session.getExercise().getDuration());
        assertEquals(exercise.getTargetRepetitions(),
                session.getExercise().getTargetRepetitions());
        assertEquals(exercise.getIntensityLevel(),
                session.getExercise().getIntensityLevel());
        assertEquals(exercise.getMaxSafeHeartRate(),
                session.getExercise().getMaxSafeHeartRate());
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

    // ---------- Pause ----------

    //Checks that pausing preserves the exercise progress
    @Test
    void testPauseSession() {
        ExerciseSession session = startedSession(repetitionExercise());
        int seconds = ExerciseSession.SECONDS_PER_REPETITION * 2;

        advanceSeconds(session, seconds);
        session.pause();

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(seconds, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertTrue(session.isActive());
    }

    //Checks that a session cannot be paused before starting
    @Test
    void testPauseBeforeStart() {
        ExerciseSession session = new ExerciseSession(
                durationExercise(), ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> session.pause());

        assertEquals(SessionState.IDLE, session.getState());
    }

    //Checks that an already paused session cannot be paused again
    @Test
    void testPauseAlreadyPausedSession() {
        ExerciseSession session = startedSession(durationExercise());

        session.pause();

        assertThrows(IllegalStateException.class, () -> session.pause());

        assertEquals(SessionState.PAUSED, session.getState());
    }

    //Checks that a completed session cannot be paused
    @Test
    void testPauseAfterCompletion() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, DURATION_SECONDS);

        assertThrows(IllegalStateException.class, () -> session.pause());

        assertEquals(SessionState.COMPLETED, session.getState());
    }

    //Checks that exercise execution cannot advance while paused
    @Test
    void testAdvanceWhilePaused() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, 10);
        session.pause();

        assertThrows(IllegalStateException.class, () -> session.advance(1));

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
    }
  
    // ---------- Resume ----------

    //Checks that resuming preserves the exercise progress
    @Test
    void testResumeSession() {
        ExerciseSession session = startedSession(repetitionExercise());
        int seconds = ExerciseSession.SECONDS_PER_REPETITION * 2;

        advanceSeconds(session, seconds);
        session.pause();
        session.resume();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(seconds, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertTrue(session.isActive());
    }

    //Checks that a session cannot be resumed before starting
    @Test
    void testResumeBeforeStart() {
        ExerciseSession session = new ExerciseSession(
                durationExercise(), ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> session.resume());

        assertEquals(SessionState.IDLE, session.getState());
    }

    //Checks that a running session cannot be resumed
    @Test
    void testResumeWhileRunning() {
        ExerciseSession session = startedSession(durationExercise());

        assertThrows(IllegalStateException.class, () -> session.resume());

        assertEquals(SessionState.RUNNING, session.getState());
    }

    //Checks that a completed session cannot be resumed
    @Test
    void testResumeAfterCompletion() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, DURATION_SECONDS);

        assertThrows(IllegalStateException.class, () -> session.resume());

        assertEquals(SessionState.COMPLETED, session.getState());
    }

    //Checks that exercise execution can advance after resuming
    @Test
    void testAdvanceAfterResume() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, 10);
        session.pause();
        session.resume();
        advanceSeconds(session, 5);

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(15, session.getElapsedSeconds());
    }

    // ---------- Stop ----------

    //Checks that stopping a running exercise preserves its progress
    @Test
    void testStopWhileRunning() {
        ExerciseSession session = startedSession(repetitionExercise());
        int seconds = ExerciseSession.SECONDS_PER_REPETITION * 2;

        advanceSeconds(session, seconds);
        session.stop();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(seconds, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertFalse(session.isActive());
        assertFalse(session.isCompleted());
    }

    //Checks that a paused exercise can be stopped
    @Test
    void testStopWhilePaused() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, 10);
        session.pause();
        session.stop();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertFalse(session.isActive());
    }

    //Checks that a session cannot be stopped before starting
    @Test
    void testStopBeforeStart() {
        ExerciseSession session = new ExerciseSession(
                durationExercise(), ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> session.stop());

        assertEquals(SessionState.IDLE, session.getState());
    }

    //Checks that a completed session cannot be stopped
    @Test
    void testStopAfterCompletion() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, DURATION_SECONDS);

        assertThrows(IllegalStateException.class, () -> session.stop());

        assertEquals(SessionState.COMPLETED, session.getState());
    }

    //Checks that a stopped exercise cannot continue its execution
    @Test
    void testStoppedSessionCannotContinue() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, 10);
        session.stop();

        assertThrows(IllegalStateException.class, () -> session.start());
        assertThrows(IllegalStateException.class, () -> session.pause());
        assertThrows(IllegalStateException.class, () -> session.resume());
        assertThrows(IllegalStateException.class, () -> session.stop());
        assertThrows(IllegalStateException.class, () -> session.advance(1));

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
    }

    // Checks that a skipped exercise cannot continue its execution.
    @Test
    void testSkippedSessionCannotContinue() {
        ExerciseSession session = startedSession(durationExercise());

        advanceSeconds(session, 10);
        session.skip();

        assertThrows(IllegalStateException.class, session::start);
        assertThrows(IllegalStateException.class, session::pause);
        assertThrows(IllegalStateException.class, session::resume);
        assertThrows(IllegalStateException.class, session::stop);
        assertThrows(IllegalStateException.class, session::skip);
        assertThrows(IllegalStateException.class,
                () -> session.advance(1));

        assertEquals(SessionState.SKIPPED, session.getState());
        assertEquals(10, session.getElapsedSeconds());
        assertFalse(session.isActive());
        assertFalse(session.isCompleted());
    }   
    
    @Test
    void testSafetyPausePreservesProgress() {
        ExerciseSession session = startedSession(repetitionExercise());

        session.advance(7);
        session.safetyPause();

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(7, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertEquals(2, session.getProgress());
        assertTrue(session.isActive());
        assertFalse(session.isCompleted());
    } 
    
    @Test
    void testSafetyPausedSessionCannotContinue() {
        ExerciseSession session = startedSession(repetitionExercise());

        session.advance(7);
        session.safetyPause();

        assertThrows(IllegalStateException.class, session::start);
        assertThrows(IllegalStateException.class, session::pause);
        assertThrows(IllegalStateException.class, session::resume);
        assertThrows(IllegalStateException.class, session::skip);
        assertThrows(IllegalStateException.class, session::safetyPause);
        assertThrows(IllegalStateException.class,
                () -> session.advance(1));

        assertEquals(SessionState.SAFETY_PAUSED, session.getState());
        assertEquals(7, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertTrue(session.isActive());
    }
    
    @Test
    void testStopSafetyPausedSession() {
        ExerciseSession session = startedSession(repetitionExercise());

        session.advance(7);
        session.safetyPause();
        session.stop();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(7, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertFalse(session.isActive());
        assertFalse(session.isCompleted());
    }    

    @Test
    void testSafetyPauseRequiresRunningState() {
        ExerciseSession idle = new ExerciseSession(
                durationExercise(), ClinicalProfileType.ATHLETIC);

        ExerciseSession paused = startedSession(durationExercise());
        paused.pause();

        ExerciseSession stopped = startedSession(durationExercise());
        stopped.stop();

        ExerciseSession completed = startedSession(durationExercise());
        completed.advance(DURATION_SECONDS);

        ExerciseSession skipped = startedSession(durationExercise());
        skipped.skip();

        assertThrows(IllegalStateException.class, idle::safetyPause);
        assertThrows(IllegalStateException.class, paused::safetyPause);
        assertThrows(IllegalStateException.class, stopped::safetyPause);
        assertThrows(IllegalStateException.class, completed::safetyPause);
        assertThrows(IllegalStateException.class, skipped::safetyPause);

        assertEquals(SessionState.IDLE, idle.getState());
        assertEquals(SessionState.PAUSED, paused.getState());
        assertEquals(SessionState.STOPPED, stopped.getState());
        assertEquals(SessionState.COMPLETED, completed.getState());
        assertEquals(SessionState.SKIPPED, skipped.getState());
    }   
    
    /**
     * Verifies that confirmed safety resumption preserves
     * elapsed time and completed repetitions.
     */
    @Test
    void testConfirmedSafetyResumePreservesProgress() {

        ExerciseSession session =
                startedSession(repetitionExercise());

        session.advance(7);
        session.safetyPause();

        session.resumeAfterSafetyConfirmation();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(7, session.getElapsedSeconds());
        assertEquals(2, session.getCompletedRepetitions());
        assertTrue(session.isActive());

        session.advance(2);

        assertEquals(9, session.getElapsedSeconds());
        assertEquals(3, session.getCompletedRepetitions());
    }

    /**
     * Verifies that confirmed safety resumption is rejected
     * in every state other than SAFETY_PAUSED.
     */
    @Test
    void testConfirmedResumeRequiresSafetyPausedState() {

        ExerciseSession idle = new ExerciseSession(
                durationExercise(), ClinicalProfileType.ATHLETIC);

        ExerciseSession running = startedSession(durationExercise());

        ExerciseSession paused = startedSession(durationExercise());
        paused.pause();

        ExerciseSession stopped = startedSession(durationExercise());
        stopped.stop();

        ExerciseSession completed = startedSession(durationExercise());
        completed.advance(DURATION_SECONDS);

        ExerciseSession skipped = startedSession(durationExercise());
        skipped.skip();

        for (ExerciseSession session : new ExerciseSession[]{
                idle, running, paused, stopped, completed, skipped}) {

            SessionState previousState = session.getState();

            assertThrows(IllegalStateException.class,
                    session::resumeAfterSafetyConfirmation);

            assertEquals(previousState, session.getState());
        }
    }  
    
    @Test
    void testSessionPreservesExerciseParametersAfterLibraryEdit() {
        RehabilitationExercise exercise = durationExercise();
        ExerciseSession session = startedSession(exercise);

        session.advance(5);

        exercise.setDuration(3);
        exercise.setIntensityLevel(IntensityLevel.HIGH);
        exercise.setMaxSafeHeartRate(100);

        assertEquals(DURATION_SECONDS, session.getTarget());
        assertEquals(IntensityLevel.MEDIUM,
                session.getExercise().getIntensityLevel());
        assertEquals(150,
                session.getExercise().getMaxSafeHeartRate());

        session.advance(1);

        assertEquals(6, session.getElapsedSeconds());
        assertEquals(SessionState.RUNNING, session.getState());
    }    
}
