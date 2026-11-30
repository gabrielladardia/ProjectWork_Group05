/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.IntensityLevel;

/**
 * Provides services for managing rehabilitation exercises.
 * 
 * This class contains the business logic related to exercise creation
 * and validation.
 * @author Anna
 */
public class ExerciseService {
    
    /**
     * 
     * @param name the name of the exercise
     * @param anatomicalDistrict the anatomical district involved
     * @param duration the exercise duration in seconds, or null if not specified
     * @param targetRepetitions the target number of repetitions, or null if not specified
     * @param intensityLevel the intensity level of the exercise
     * @param maxSafeHeartRate the maximum safe heart rate in BPM
     * @return the created rehabilitation exercise
     * @throws IllegalArgumentException if the exercise data is invalid
     */
    public RehabilitationExercise createExercise(
        String name,String anatomicalDistrict, Integer duration, Integer targetRepetitions, IntensityLevel intensityLevel, Integer maxSafeHeartRate) {

        RehabilitationExercise exercise = new RehabilitationExercise(
            name, anatomicalDistrict, duration, targetRepetitions, intensityLevel, maxSafeHeartRate
        );

        if (!exercise.isValid()) {
            throw new IllegalArgumentException(
                "Invalid rehabilitation exercise data."
            );
        }

        return exercise;
    }
}
