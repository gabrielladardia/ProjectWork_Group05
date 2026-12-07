package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;

/**
 * Provides services for executing a single rehabilitation exercise.
 *
 * <p>Only one exercise session can be active at a time.</p>
 */
public class ExerciseSessionService {

    private ExerciseSession currentSession;

    /**
     * Creates and starts a new session for the selected exercise and patient profile.
     *
     * @param exercise       the rehabilitation exercise to execute
     * @param patientProfile the simulated patient profile
     * @return the started exercise session
     * @throws IllegalArgumentException if the exercise is null or invalid,
     *                                  or if no patient profile is selected
     * @throws IllegalStateException    if another session is still active
     */
    public ExerciseSession startExercise(RehabilitationExercise exercise,
                                         ClinicalProfileType patientProfile) {

        //Prevent two sessions from running at the same time
        if (hasActiveSession()) {
            throw new IllegalStateException("Another exercise session is already active.");
        }

        //Create the session (validates exercise and profile) and start it
        ExerciseSession session = new ExerciseSession(exercise, patientProfile);
        session.start();

        currentSession = session;
        return session;
    }

    /**
     * Advances the current session by the given amount of time.
     * Called periodically while the exercise is running.
     *
     * @param deltaSeconds the time step in seconds (must be greater than zero)
     * @throws IllegalStateException if no session is running
     */
    public void advanceSession(int deltaSeconds) {
        if (currentSession == null) {
            throw new IllegalStateException("No exercise session has been started.");
        }
        currentSession.advance(deltaSeconds);
    }

    /**
     * Returns the last started session.
     *
     * @return the current session, or null if no session has been started
     */
    public ExerciseSession getCurrentSession() {
        return currentSession;
    }

    /**
     * Checks whether a session is currently running or paused.
     *
     * @return true if there is an active session
     */
    public boolean hasActiveSession() {
        return currentSession != null && currentSession.isActive();
    }
}
