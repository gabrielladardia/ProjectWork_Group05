/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.repository;

import edu.unisa.telerehab.model.RehabilitationExercise;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores rehabilitation exercises.
 *
 * This repository uses an in-memory list to store exercises.
 * @author Anna
 */
public class ExerciseRepository {
    
    private final List<RehabilitationExercise> exercises = new ArrayList<>();
    
    /**
     * Saves a rehabilitation exercise in the repository.
     * 
     * @param exercise the rehabilitation exercise to save
     * @throws IllegalArgumentException if the exercise is null
     */
    public void save(RehabilitationExercise exercise) {

        if (exercise == null) {
            throw new IllegalArgumentException(
                "Exercise cannot be null."
            );
        }

        exercises.add(exercise);
    }
    /**
     * Removes a rehabilitation exercise from the repository.
     *
     * @param exercise the exercise to remove
     * @return true if the exercise was removed, false otherwise
     */
    public boolean delete(RehabilitationExercise exercise) {
        return exercises.remove(exercise);
    }
}
