package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a therapy protocol containing an ordered
 * sequence of rehabilitation exercises.
 * @author alisiaromano
 */
public class TherapyProtocol {

    private String name;
    private ClinicalProfileType targetPatientProfile;
    private List<ProtocolExercise> exercises;

    public TherapyProtocol(String name, ClinicalProfileType targetPatientProfile) {
        this.name = name;
        this.targetPatientProfile = targetPatientProfile;
        this.exercises = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public ClinicalProfileType getTargetPatientProfile() {
        return targetPatientProfile;
    }

    public List<ProtocolExercise> getExercises() {
        return new ArrayList<>(exercises);
    }

    /**
     * Checks whether the therapy protocol is valid.
     * @return true if the protocol is valid, false otherwise
     */
    public boolean isValid() {
        //Check protocol name
        if (name == null || name.trim().isEmpty()) {
            return false;
        }

        //Check target patient profile
        if (targetPatientProfile == null) {
            return false;
        }

        return true;
    }

    /**
     * Adds an exercise to the protocol's exercise sequence.
     * @param exercise the protocol exercise to add
     * @throws IllegalArgumentException if the exercise is null
     */
    public void addExercise(ProtocolExercise exercise) {
        if (exercise == null) {
            throw new IllegalArgumentException("Invalid protocol exercise.");
        }
        exercises.add(exercise);
    }

    /**
     * Removes an exercise from the protocol.
     * @param exercise the protocol exercise to remove
     * @return true if the exercise was removed, false otherwise
     */
    public boolean removeExercise(ProtocolExercise exercise) {
        return exercises.remove(exercise);
    }
}