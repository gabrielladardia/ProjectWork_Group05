/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import java.util.HashSet;

/**
 * Represents an independent protocol execution session.
 *
 * <p>State-dependent behavior is delegated to the current {@link ProtocolState}
 * (State pattern), which is the single source of truth for the protocol state.
 * The protocol can be safety-paused when its current exercise is suspended
 * because of a safety violation: in that state its position and progress are
 * preserved and it cannot advance to the next exercise.</p>
 *
 * @author alisiaromano
 */

public class ProtocolSession {
    
    private List<ProtocolExercise> exercises;
    private ClinicalProfileType targetPatientProfile;
    private int currentExerciseIndex;
    /** Current state object responsible for state-dependent behavior. */
    private ProtocolState currentState;
    private int completedExercises;
    private final Set<Integer> skippedExerciseIndexes = new HashSet<>();
    
    public ProtocolSession(TherapyProtocol protocol) {

        //Validate the selected protocol
        if (protocol == null || !protocol.isValid()) {
            throw new IllegalArgumentException("Invalid therapy protocol.");
        }

        //Create a sequence independent of the original protocol
        this.exercises = protocol.getExercises();

        //Prevent the execution of empty protocols
        if (exercises.isEmpty()) {
            throw new IllegalArgumentException("The protocol contains no exercises.");
            
        }

        this.targetPatientProfile = protocol.getTargetPatientProfile();

        //No exercise is selected until the session starts
        this.currentExerciseIndex = -1;
        this.currentState = new ProtocolIdleState();
        this.completedExercises = 0;
        
    }
    
    public void start() {

        //Allowed only from the IDLE state
        currentState = currentState.start();

        //Select the first exercise
        this.currentExerciseIndex = 0;
    }
    
    /**
     * Pauses the protocol execution without losing its progress.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void pause() {
        currentState = currentState.pause();
    }
    
    /**
     * Resumes a paused protocol execution from its current progress.
     * A safety-paused protocol cannot be resumed with this operation.
     *
     * @throws IllegalStateException if the session is not paused
     */
    public void resume() {
        currentState = currentState.resume();
    }

    /**
     * Suspends the protocol because a safety violation was detected during
     * its current exercise. The current exercise position, the completed and
     * skipped exercises are preserved, and the protocol cannot advance to the
     * next exercise until the safety pause ends.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void safetyPause() {
        currentState = currentState.safetyPause();
    }

    /**
     * Resumes a safety-paused protocol after explicit clinical confirmation,
     * from its preserved position and progress. It must be invoked by the
     * service only after a successful safety validation of the current exercise.
     *
     * @throws IllegalStateException if the session is not safety-paused
     */
    public void resumeAfterSafetyConfirmation() {
        currentState = currentState.resumeAfterSafetyConfirmation();
    }

    /**
     * Stops an active protocol execution while preserving its progress.
     *
     * @throws IllegalStateException if the session is not running, paused or safety-paused
     */
    public void stop() {
        currentState = currentState.stop();
    }

    /**
     * Marks the current exercise as completed
     * and advances the protocol execution.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void completeCurrentExercise() {
        currentState = currentState.advanceToNextExercise(this);
        completedExercises++;
    }

    /**
     * Skips the current exercise without marking it
     * as completed and advances the protocol execution.
     *
     * @throws IllegalStateException if the session is not running
     */
    public void skipCurrentExercise() {
        int skippedIndex = currentExerciseIndex;
        currentState = currentState.advanceToNextExercise(this);
        skippedExerciseIndexes.add(skippedIndex);
    }

    /**
     * Moves to the next exercise of the sequence.
     * Called by the running state when the protocol advances.
     *
     * @return true if an exercise remains to be executed,
     *         false if the protocol has no more exercises
     */
    boolean moveToNextExercise() {
        currentExerciseIndex++;
        return currentExerciseIndex < exercises.size();
    }

    /**
     * Checks whether the protocol is still in progress.
     *
     * @return true if the protocol is running, paused or safety-paused
     */
    public boolean isActive() {
        return currentState.isActive();
    }

    public List<ProtocolExercise> getExercises() {
        //Return a copy to protect the internal list
        return new ArrayList<>(exercises);
    }

    public ClinicalProfileType getTargetPatientProfile() {
        return targetPatientProfile;
    }

    public int getCurrentExerciseIndex() {
        return currentExerciseIndex;
    }

    public ProtocolExercise getCurrentExercise() {
        
        //Return null if the index is outside the valid range
        if (currentExerciseIndex < 0 ||
            currentExerciseIndex >= exercises.size()) {
            return null;
        }

        return exercises.get(currentExerciseIndex);
    }
    
    /**
     * Returns the protocol state identifier derived from the current state object.
     *
     * @return the current protocol state
     */
    public SessionState getState() {
        return currentState.getType();
    }
    
    public int getCompletedExerciseCount() {
        return completedExercises;
    }
    
    public int getSkippedExerciseCount() {
        return skippedExerciseIndexes.size();
    }
    public boolean isExerciseSkipped(int index) {
        return skippedExerciseIndexes.contains(index);
    }
    
    public int getTotalExerciseCount() {
        return exercises.size();
    }  
    
    public int getRemainingExerciseCount() {
        return exercises.size() - Math.max(0, currentExerciseIndex);
    }   
    
    public List<ProtocolExercise> getUpcomingExercises() {

        int startIndex = Math.min(currentExerciseIndex + 1, exercises.size());

        //Return a copy of the upcoming exercises
        return new ArrayList<>(exercises.subList(startIndex, exercises.size()));
    }  
    
    public void addUpcomingExercise(RehabilitationExercise exercise, int position) {

        //Allow insertion only during protocol execution
        if (!currentState.canModifyUpcomingExercises()) {
            throw new IllegalStateException("The protocol is not running.");
        }

        //Allow insertion only after the current exercise
        if (position <= currentExerciseIndex || position > exercises.size()) {
            throw new IllegalArgumentException("Invalid insertion position.");
        }

        //Insert an independent exercise instance
        exercises.add(position, new ProtocolExercise(exercise));
    }
    
    public void addUpcomingExercise(RehabilitationExercise exercise) {
        addUpcomingExercise(exercise, exercises.size());
    }  
    /**
    * Removes an upcoming exercise from the current protocol session without
     * affecting the original therapy protocol.
     *
     * @param position the index of the exercise to remove
     * @throws IllegalStateException if the protocol is not running
     * @throws IllegalArgumentException if the position is invalid
     */
    public void removeUpcomingExercise(int position) {

        //Allow removal only during protocol execution
        if (!currentState.canModifyUpcomingExercises()) {
            throw new IllegalStateException(
                    "The protocol is not running.");
        }

        //Prevent removal of current or previous exercises
        if (position <= currentExerciseIndex
                || position >= exercises.size()) {

            throw new IllegalArgumentException(
                    "Invalid removal position.");
        }

        //Remove only the selected upcoming exercise
        exercises.remove(position);
    }

}