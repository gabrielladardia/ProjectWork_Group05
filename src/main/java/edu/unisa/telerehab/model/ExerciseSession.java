package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;

/**
 * Represents the execution of a single rehabilitation exercise
 * on a simulated patient profile.
 *
 * <p>Acts as the Context of the State Pattern, delegating
 * state-dependent behavior to the current {@link ExerciseState}.</p>
 *
 * <p>Maintains the selected exercise, patient profile,
 * execution progress and latest physiological telemetry.
 * The current state object is the single source of truth
 * for the execution state.</p>
 */

public class ExerciseSession {

    /** Simulated time (in seconds) needed by the patient to complete one repetition. */
    public static final int SECONDS_PER_REPETITION = 3;

    private final RehabilitationExercise exercise;
    private final ClinicalProfileType patientProfile;

    /** Current state object responsible for state-dependent behavior. */
    private ExerciseState currentState;
    
    private int elapsedSeconds;
    private int completedRepetitions;

    /** Latest physiological telemetry generated for this session. */
    private TelemetrySample latestTelemetry;

    /**
     * Creates a new session in the IDLE state using
     * an independent copy of the exercise parameters.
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

        // Create an independent copy of the exercise parameters.
        this.exercise = new RehabilitationExercise(
            exercise.getName(),
            exercise.getAnatomicalDistrict(),
            exercise.getDuration(),
            exercise.getTargetRepetitions(),
            exercise.getIntensityLevel(),
            exercise.getMaxSafeHeartRate()
        );
        this.patientProfile = patientProfile;
        this.currentState = new IdleState();
        this.elapsedSeconds = 0;
        this.completedRepetitions = 0;
    }

    public RehabilitationExercise getExercise() {
        return exercise;
    }

    public ClinicalProfileType getPatientProfile() {
        return patientProfile;
    }

    /**
     * Returns the execution state identifier derived from
     * the current state object.
     *
     * @return the current session state
     */    
    public SessionState getState() {
        return currentState.getType();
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
        currentState = currentState.pause();
    }   

    /**
     * Suspends exercise execution due to a safety violation
     * without losing the current progress.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void safetyPause() {
        currentState = currentState.safetyPause();
    }

    /**
     * Resumes an ordinarily paused exercise execution
     * from its current progress.
     *
     * @throws IllegalStateException if the session is not
     *         in the PAUSED state
     */
    public void resume() {
        currentState = currentState.resume();
    }
    
    /**
     * Resumes a safety-paused exercise without losing its progress.
     * Must be invoked by the service after safety validation
     * and explicit clinical confirmation.
     *
     * @throws IllegalStateException if the session is not safety-paused
     */
    public void resumeAfterSafetyConfirmation() {
        currentState = currentState.resumeAfterSafetyConfirmation();
    }    
    
    /**
     * Stops an active exercise execution while preserving its progress.
     *
     * @throws IllegalStateException if the session is not active
     */
    public void stop() {
        currentState = currentState.stop();
    }
    
    /**
     * Skips the running exercise without marking it as completed.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void skip() {
        currentState = currentState.skip();
    }

    /**
     * Starts the execution of the exercise.
     *
     * @throws IllegalStateException if the session is not in the IDLE state
     */
    public void start() {
        currentState = currentState.start();
    }

    /**
     * Advances the execution of the exercise by the given amount
     * of time, delegating the operation to the current state.
     *
     * <p>Updates the elapsed time and, for repetition-based
     * exercises, the number of completed repetitions.
     * The session transitions to COMPLETED when the configured
     * target is reached.</p>
     *
     * @param deltaSeconds the time step in seconds (must be greater than zero)
     * @throws IllegalArgumentException if deltaSeconds is not positive
     * @throws IllegalStateException if the session is not running
     */
    public void advance(int deltaSeconds) {
        if (deltaSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Time step must be greater than zero.");
        }
        
        currentState = currentState.advance(this, deltaSeconds);
    }

    /**
     * Updates exercise progress while the session is running.
     * Called internally by RunningState.
     *
     * @param deltaSeconds the time step in seconds
     * @return true if the configured target has been reached
     */
    boolean advanceProgress(int deltaSeconds) {
        elapsedSeconds += deltaSeconds;

        // Simulate repetitions from elapsed time.
        if (!isDurationBased()) {
            completedRepetitions =
                    elapsedSeconds / SECONDS_PER_REPETITION;
        }

        // Limit progress when the target is reached.
        if (getProgress() >= getTarget()) {
            limitProgressToTarget();
            return true;
        }

        return false;
    }

    /**
     * Limits exercise progress to the configured target.
     */
    private void limitProgressToTarget() {
        if (isDurationBased()) {
            elapsedSeconds = getTarget();
        } else {
            completedRepetitions = getTarget();
            elapsedSeconds =
                    getTarget() * SECONDS_PER_REPETITION;
        }
    }
    
    /**
     * Checks whether the session is in the COMPLETED state.
     *
     * @return true if the session has completed its execution
     */
    public boolean isCompleted() {
        return getState() == SessionState.COMPLETED;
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
     * Checks whether the session is currently active.
     *
     * @return true if the session is running, paused or safety-paused
     */
    public boolean isActive() {
        return currentState.isActive();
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
    
    /**
     * Returns the remaining exercise execution time in seconds.
     *
     * @return the remaining execution time
     */
    public int getRemainingExecutionSeconds() {
        int targetSeconds = getTarget();

        if (!isDurationBased()) {
            targetSeconds *= SECONDS_PER_REPETITION;
        }

        return Math.max(0, targetSeconds - elapsedSeconds);
    }   

    @Override
    public String toString() {
        return String.format(
                "ExerciseSession[exercise=%s, profile=%s, state=%s, elapsed=%d s, repetitions=%d]",
                exercise.getName(), patientProfile, getState(),
                elapsedSeconds, completedRepetitions);
    }
}
