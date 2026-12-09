/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.List;
import java.util.ArrayList;

/**
 * Represents an independent protocol execution session.
 * @author alisiaromano
 */
public class ProtocolSession {
    
    private List<ProtocolExercise> exercises;
    private ClinicalProfileType targetPatientProfile;
    private int currentExerciseIndex;
    private SessionState state;
    private int completedExercises;
    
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
        this.state = SessionState.IDLE;
        this.completedExercises = 0;
        
    }
    
    public void start() {

        //Allow starting only from the IDLE state
        if (state != SessionState.IDLE) {
            throw new IllegalStateException("The session cannot be started");
        }

        //Select the first exercise and start the session
        this.currentExerciseIndex = 0;
        this.state = SessionState.RUNNING;
        
    }
    
    /**
     * Pauses the protocol execution without losing its progress.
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
     * Resumes a paused protocol execution from its current progress.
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
     * Stops an active protocol execution while preserving its progress.
     *
     * @throws IllegalStateException if the session is neither running nor paused
     */
    public void stop() {
        if (state != SessionState.RUNNING && state != SessionState.PAUSED) {
            throw new IllegalStateException("The session is not active.");
        }

        state = SessionState.STOPPED;
    }
    /*
    public void completeCurrentExercise() {

        //Allow exercise completion only while running
        if (state != SessionState.RUNNING) {
            throw new IllegalStateException("The session is not running.");
        }
        
        //Update the number of completed exercises
        completedExercises++;
        
        //Move to the next exercise
        currentExerciseIndex++;

        //Complete the protocol if no exercises remain
        if (currentExerciseIndex >= exercises.size()) {
            this.state = SessionState.COMPLETED;
        }
        
    }  */  
            /**
         * Marks the current exercise as completed
         * and advances the protocol execution.
         *
         * @throws IllegalStateException if the session is not running
         */
        public void completeCurrentExercise() {

            if (state != SessionState.RUNNING) {
                throw new IllegalStateException(
                        "The session is not running.");
            }

            completedExercises++;

            advanceToNextExercise();
        }

        /**
         * Skips the current exercise without marking it
         * as completed and advances the protocol execution.
         *
         * @throws IllegalStateException if the session is not running
         */
        public void skipCurrentExercise() {

            if (state != SessionState.RUNNING) {
                throw new IllegalStateException(
                        "The session is not running.");
            }

            advanceToNextExercise();
        }

        /**
         * Advances to the next exercise or completes
         * the protocol if no exercises remain.
         */
        private void advanceToNextExercise() {

            currentExerciseIndex++;

            if (currentExerciseIndex >= exercises.size()) {
                state = SessionState.COMPLETED;
            }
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
    
    public SessionState getState() {
        return state;
    }
    
    public int getCompletedExerciseCount() {
        return completedExercises;
    }
    
    public int getSkippedExerciseCount() {
        return Math.max(0, currentExerciseIndex) - completedExercises;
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
        if (state != SessionState.RUNNING) {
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
        if (state != SessionState.RUNNING) {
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
