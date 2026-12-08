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
    
    public void completeCurrentExercise() {

        //Allow exercise completion only while running
        if (state != SessionState.RUNNING) {
            throw new IllegalStateException("The session is not running.");
        }

        //Move to the next exercise
        currentExerciseIndex++;

        //Complete the protocol if no exercises remain
        if (currentExerciseIndex >= exercises.size()) {
            this.state = SessionState.COMPLETED;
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
    
}
