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

    public ProtocolSession(TherapyProtocol protocol) {
        this.exercises = protocol.getExercises();
        this.targetPatientProfile = protocol.getTargetPatientProfile();
        this.currentExerciseIndex = -1;
    }
    
    public List<ProtocolExercise> getExercises() {
    return new ArrayList<>(exercises);
}

    public ClinicalProfileType getTargetPatientProfile() {
        return targetPatientProfile;
    }

    public int getCurrentExerciseIndex() {
        return currentExerciseIndex;
    }

    public ProtocolExercise getCurrentExercise() {
        if (currentExerciseIndex < 0 ||
            currentExerciseIndex >= exercises.size()) {
            return null;
        }

        return exercises.get(currentExerciseIndex);
    }
}
