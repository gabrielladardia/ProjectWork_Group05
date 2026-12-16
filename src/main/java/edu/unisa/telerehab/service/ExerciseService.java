/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.repository.ExerciseRepository;
import java.util.List;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.TherapyProtocol;

/**
 * Provides services for managing rehabilitation exercises.
 * 
 * This class contains the business logic related to exercise creation
 * and validation.
 * @author Anna
 */
public class ExerciseService {

    private final ExerciseRepository repository;

    /**
     * Creates an exercise service with a new repository.
     */
    public ExerciseService() {
        this(new ExerciseRepository());
    }

    /**
     * Creates an exercise service using the provided repository.
     *
     * @param repository the repository used to store exercises
     */
    public ExerciseService(ExerciseRepository repository) {
        this.repository = repository;
    }

    /**
     *
     * @param name the name of the exercise
     * @param anatomicalDistrict the anatomical district involved
     * @param duration the exercise duration in seconds, or null if not
     * specified
     * @param targetRepetitions the target number of repetitions, or null if not
     * specified
     * @param intensityLevel the intensity level of the exercise
     * @param maxSafeHeartRate the maximum safe heart rate in BPM
     * @return the created rehabilitation exercise
     * @throws IllegalArgumentException if the exercise data is invalid
     */

    public RehabilitationExercise createExercise(
            String name, String anatomicalDistrict, Integer duration, Integer targetRepetitions, IntensityLevel intensityLevel, Integer maxSafeHeartRate) {

        RehabilitationExercise exercise = new RehabilitationExercise(
                name, anatomicalDistrict, duration, targetRepetitions, intensityLevel, maxSafeHeartRate
        );

        String validationError = exercise.getValidationError();
        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }
        
        repository.save(exercise);
        return exercise;
    }

    /**
     * Updates an existing rehabilitation exercise. The original exercise
     * remains unchanged if the new data is invalid.
     *
     * @throws IllegalArgumentException if the exercise or new data is invalid
     */
    public void updateExercise(
            RehabilitationExercise exercise,
            String name,
            String anatomicalDistrict,
            Integer duration,
            Integer targetRepetitions,
            IntensityLevel intensityLevel,
            Integer maxSafeHeartRate) {

        // Check that the exercise to update exists.
        if (exercise == null) {
            throw new IllegalArgumentException(
                    "Exercise cannot be null."
            );
        }
        // Create a temporary exercise with the new parameters
        // without modifying the original exercise.
        RehabilitationExercise updatedExercise = new RehabilitationExercise(
                name, anatomicalDistrict, duration, targetRepetitions, intensityLevel, maxSafeHeartRate
        );

        // Reuse the existing validation method.
        // If the new data is invalid, stop the operation.
        if (!updatedExercise.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid rehabilitation exercise data."
            );
        }
        // Update the original exercise only after successful validation.
        exercise.setName(name);
        exercise.setAnatomicalDistrict(anatomicalDistrict);
        exercise.setDuration(duration);
        exercise.setTargetRepetitions(targetRepetitions);
        exercise.setIntensityLevel(intensityLevel);
        exercise.setMaxSafeHeartRate(maxSafeHeartRate);
    }
    
    /**
     * Retrieves all rehabilitation exercises from the exercise library.
     *
     * @return the list of stored rehabilitation exercises
     */
    public List<RehabilitationExercise> getAllExercises() {
        return repository.findAll();
    }
        /**
     * Checks whether a rehabilitation exercise is used
     * in at least one therapy protocol.
     *
     * @param exercise the exercise to check
     * @param protocolService the shared protocol service
     * @return true if the exercise is used in a protocol
     */
    private boolean isExerciseUsedInProtocols(
            RehabilitationExercise exercise,
            ProtocolService protocolService) {

        for (TherapyProtocol protocol : protocolService.getProtocols()) {

            for (ProtocolExercise protocolExercise : protocol.getExercises()) {

                if (protocolExercise.getOriginalExercise() == exercise) {
                    return true;
                }
            }
        }

        return false;
    }
     /**
     * Deletes a rehabilitation exercise from the library
     * only if it is not used in any therapy protocol.
     *
     * @param exercise the exercise to delete
     * @param protocolService the shared protocol service
     * @throws IllegalArgumentException if the exercise or service
     * is null, or the exercise is not found
     * @throws IllegalStateException if the exercise is used
     * in a therapy protocol
     */
    public void deleteExercise(
            RehabilitationExercise exercise,
            ProtocolService protocolService) {

        // Check that the required objects are available.
        if (exercise == null || protocolService == null) {
            throw new IllegalArgumentException(
                    "Exercise and protocol service are required."
            );
        }

        // Prevent deletion if the exercise is used in a protocol.
        if (isExerciseUsedInProtocols(exercise, protocolService)) {
            throw new IllegalStateException(
                    "Cannot delete an exercise used in a therapy protocol."
            );
        }

        // Remove the exercise from the library.
        if (!repository.delete(exercise)) {
            throw new IllegalArgumentException(
                    "Exercise not found in the library."
            );
        }
    }
    
}
