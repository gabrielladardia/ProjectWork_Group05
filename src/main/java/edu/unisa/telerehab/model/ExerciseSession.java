package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;

/**
 * Represents the execution of a single rehabilitation exercise
 * on a simulated patient profile.
 *
 * <p>It keeps the selected exercise and patient profile, the current
 * execution state and the progress of the exercise (elapsed time and
 * completed repetitions).</p>
 */
public class ExerciseSession {

    /** Simulated time (in seconds) needed by the patient to complete one repetition. */
    public static final int SECONDS_PER_REPETITION = 3;

    private final RehabilitationExercise exercise;
    private final ClinicalProfileType patientProfile;

    private SessionState state;
    private int elapsedSeconds;
    private int completedRepetitions;

    /** Latest physiological telemetry generated for this session. */
    private TelemetrySample latestTelemetry;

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
     * Stops an active exercise execution while preserving its progress.
     *
     * @throws IllegalStateException if the session is not active
     */
    public void stop() {
        if (!isActive()) {
            throw new IllegalStateException("The session is not active.");
        }

        state = SessionState.STOPPED;
    }    
    /**
     * Skips the running exercise without marking it as completed.
     */
    public void skip() {

        if (state != SessionState.RUNNING) {
            throw new IllegalStateException("The session is not running.");
        }

        state = SessionState.SKIPPED;
    }

    /**
     * Starts the execution of the exercise.
     *
     * @throws IllegalStateException if the session is not in the IDLE state
     */
    public void start() {
        if (state != SessionState.IDLE) {
            throw new IllegalStateException("The session has already been started.");
        }
        state = SessionState.RUNNING;
    }

    /**
     * Advances the execution of the exercise by the given amount of time.
     * Updates the elapsed time and, for repetition-based exercises,
     * the simulated number of completed repetitions. When the configured
     * duration or target repetitions are reached, the session is completed.
     *
     * @param deltaSeconds the time step in seconds (must be greater than zero)
     * @throws IllegalArgumentException if deltaSeconds is not positive
     * @throws IllegalStateException    if the session is not running
     */
    public void advance(int deltaSeconds) {
        if (deltaSeconds <= 0) {
            throw new IllegalArgumentException("Time step must be greater than zero.");
        }
        if (state != SessionState.RUNNING) {
            throw new IllegalStateException("The session is not running.");
        }

        elapsedSeconds += deltaSeconds;

        //Simulate the repetitions from the elapsed time
        if (!isDurationBased()) {
            completedRepetitions = elapsedSeconds / SECONDS_PER_REPETITION;
        }

        //Complete the session when the target is reached
        if (getProgress() >= getTarget()) {
            complete();
        }
    }

    /**
     * Marks the session as completed. The progress is limited to the target,
     * so that a time step larger than the remaining time does not exceed it.
     */
    private void complete() {
        if (isDurationBased()) {
            elapsedSeconds = getTarget();
        } else {
            completedRepetitions = getTarget();
            elapsedSeconds = getTarget() * SECONDS_PER_REPETITION;
        }
        state = SessionState.COMPLETED;
    }

    /**
     * Checks whether the session has been completed.
     *
     * @return true if the configured duration or target repetitions have been reached
     */
    public boolean isCompleted() {
        return state == SessionState.COMPLETED;
    }

    /**
     * Returns the current progress, measured in the same unit as {@link #getTarget()}.
     *
     * @return the elapsed seconds for duration-based exercises,
     *         or the completed repetitions for repetition-based exercises
     */
    public int getProgress() {
        return isDurationBased() ? elapsedSeconds : completedRepetitions;
    }

    /**
     * Checks whether the session is currently active (running or paused).
     *
     * @return true if the session is running or paused
     */
    public boolean isActive() {
        return state == SessionState.RUNNING || state == SessionState.PAUSED;
    }

    /**
     * Returns the latest telemetry sample generated for this session.
     *
     * @return the latest telemetry sample, or null if none has been generated yet
     */
    public TelemetrySample getLatestTelemetry() {
        return latestTelemetry;
    }

    /**
     * Stores the latest telemetry sample generated for this session.
     *
     * @param sample the new telemetry sample
     * @throws IllegalArgumentException if the sample is null
     */
    public void updateTelemetry(TelemetrySample sample) {
        if (sample == null) {
            throw new IllegalArgumentException("Invalid telemetry sample.");
        }
        latestTelemetry = sample;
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
