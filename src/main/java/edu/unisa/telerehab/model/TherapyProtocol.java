package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a therapy protocol containing an ordered
 * sequence of rehabilitation exercises.
 *
 * @author alisiaromano
 */
public class TherapyProtocol {

    private final String name;
    private final ClinicalProfileType targetPatientProfile;
    private final List<ProtocolExercise> exercises;

    /**
     * Creates a therapy protocol with an empty exercise sequence.
     *
     * @param name the protocol name
     * @param targetPatientProfile the target patient profile
     */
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

    /**
     * Returns a copy of the protocol's exercise list.
     *
     * @return a copy of the ordered exercise list
     */
    public List<ProtocolExercise> getExercises() {
        return new ArrayList<>(exercises);
    }

    /**
     * Checks whether the therapy protocol is valid.
     *
     * @return true if the protocol is valid, false otherwise
     */
    public boolean isValid() {
        return name != null && !name.trim().isEmpty() && targetPatientProfile != null;
    }

    /**
     * Adds an exercise to the protocol's exercise sequence.
     *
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
     * Inserts an existing protocol exercise at the specified position.
     *
     * @param index the insertion position
     * @param exercise the protocol exercise to insert
     * @throws IllegalArgumentException if the exercise is null or the index is invalid
     */
    public void insertExercise(int index, ProtocolExercise exercise) {

        if (exercise == null) {
            throw new IllegalArgumentException("Invalid protocol exercise.");
        }

        if (index < 0 || index > exercises.size()) {
            throw new IllegalArgumentException("Invalid insertion index.");
        }

        exercises.add(index, exercise);
    }

    /**
     * Removes an exercise from the protocol.
     *
     * @param exercise the protocol exercise to remove
     * @return true if the exercise was removed, false otherwise
     */
    public boolean removeExercise(ProtocolExercise exercise) {
        return exercises.remove(exercise);
    }
}