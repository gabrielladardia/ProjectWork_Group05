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
        
        //Create a sequence independent of the original protocol
        this.exercises = protocol.getExercises();
        this.targetPatientProfile = protocol.getTargetPatientProfile();
        
        //No exercise is selected until the session starts
        this.currentExerciseIndex = -1;
        this.state = SessionState.IDLE;
        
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
