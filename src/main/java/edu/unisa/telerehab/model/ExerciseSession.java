package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;

/**
 * Represents the execution of a single rehabilitation exercise
 * on a simulated patient profile.
 *
 * <p>It keeps the selected exercise and patient profile, the current
 * execution state and the progress of the exercise (elapsed time and
 * completed repetitions).</p>
 */
public class ExerciseSession {

    private final RehabilitationExercise exercise;
    private final ClinicalProfileType patientProfile;

    private SessionState state;
    private int elapsedSeconds;
    private int completedRepetitions;

    /**
     * Creates a new session in the IDLE state, ready to be started.
     *
     * @param exercise       the rehabilitation exercise to execute
     * @param patientProfile the simulated patient profile
     * @throws IllegalArgumentException if the exercise is null or invalid,
     *                                  or if the patient profile is null
     */
    public ExerciseSession(RehabilitationExercise exercise, ClinicalProfileType patientProfile) {

        //Validate the session parameters
        if (exercise == null || !exercise.isValid()) {
            throw new IllegalArgumentException("Invalid rehabilitation exercise.");
        }
        if (patientProfile == null) {
            throw new IllegalArgumentException("Please select a patient profile.");
        }

        this.exercise = exercise;
        this.patientProfile = patientProfile;
        this.state = SessionState.IDLE;
        this.elapsedSeconds = 0;
        this.completedRepetitions = 0;
    }

    public RehabilitationExercise getExercise() {
        return exercise;
    }

    public ClinicalProfileType getPatientProfile() {
        return patientProfile;
    }

    public SessionState getState() {
        return state;
    }

    public int getElapsedSeconds() {
        return elapsedSeconds;
    }

    public int getCompletedRepetitions() {
        return completedRepetitions;
    }
    
    /**
     * Pauses the exercise execution without losing its progress.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void pause() {
        if (state != SessionState.RUNNING) {
            throw new IllegalStateException("The session is not running.");
        }

        state = SessionState.PAUSED;
    }    

    /**
     * Resumes a paused exercise execution from its current progress.
     *
     * @throws IllegalStateException if the session is not paused
     */
    public void resume() {
        if (state != SessionState.PAUSED) {
            throw new IllegalStateException("The session is not paused.");
        }

        state = SessionState.RUNNING;
    }

    /**
     * Checks whether the exercise is configured by duration
     * rather than by target repetitions.
     *
     * @return true if the exercise has a duration, false if it has target repetitions
     */
    public boolean isDurationBased() {
        return exercise.getDuration() != null;
    }

    /**
     * Returns the value the session must reach to be completed.
     *
     * @return the duration in seconds, or the target number of repetitions
     */
    public int getTarget() {
        return isDurationBased() ? exercise.getDuration() : exercise.getTargetRepetitions();
    }

    @Override
    public String toString() {
        return String.format(
                "ExerciseSession[exercise=%s, profile=%s, state=%s, elapsed=%d s, repetitions=%d]",
                exercise.getName(), patientProfile, state, elapsedSeconds, completedRepetitions);
    }
}
