/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

/**
 * Represents an independent exercise instance within a therapy
 * protocol, including its main characteristics and a reference
 * to the original rehabilitation exercise.
 *
 * @author alisiaromano
 */
public class ProtocolExercise {

    private final RehabilitationExercise originalExercise;

    private final String name;
    private final String anatomicalDistrict;
    private final Integer duration;
    private final Integer targetRepetitions;
    private final IntensityLevel intensityLevel;
    private final Integer maxSafeHeartRate;

    /**
     * Creates an independent copy of an exercise.
     *
     * @param exercise the original rehabilitation exercise
     * @throws IllegalArgumentException if the exercise is null or invalid
     */
    public ProtocolExercise(RehabilitationExercise exercise) {

        //Validate the exercise
        if (exercise == null || !exercise.isValid()) {
            throw new IllegalArgumentException(
                    "Invalid rehabilitation exercise."
            );
        }

        this.originalExercise = exercise;

        this.name = exercise.getName();
        this.anatomicalDistrict = exercise.getAnatomicalDistrict();
        this.duration = exercise.getDuration();
        this.targetRepetitions = exercise.getTargetRepetitions();
        this.intensityLevel = exercise.getIntensityLevel();
        this.maxSafeHeartRate = exercise.getMaxSafeHeartRate();
    }

    public RehabilitationExercise getOriginalExercise() {
        return originalExercise;
    }

    public String getName() {
        return name;
    }

    public String getAnatomicalDistrict() {
        return anatomicalDistrict;
    }

    public Integer getDuration() {
        return duration;
    }

    public Integer getTargetRepetitions() {
        return targetRepetitions;
    }

    public IntensityLevel getIntensityLevel() {
        return intensityLevel;
    }

    public Integer getMaxSafeHeartRate() {
        return maxSafeHeartRate;
    }

    /**
     * Creates an executable exercise using the protocol parameters.
     *
     * @return an independent rehabilitation exercise
     */
    public RehabilitationExercise toRehabilitationExercise() {
        return new RehabilitationExercise(
                name,
                anatomicalDistrict,
                duration,
                targetRepetitions,
                intensityLevel,
                maxSafeHeartRate
        );
    }
}