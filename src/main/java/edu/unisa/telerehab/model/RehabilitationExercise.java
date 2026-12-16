/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

/**
 * Represents a rehabilitation exercise with its main characteristics,
 * including the anatomical district, duration or target repetitions,
 * intensity level and maximum safe heart rate.
 * 
 * This class also provides a method to validate the exercise data.
 * @author Anna
 
 */
public class RehabilitationExercise {
    
    private String name;
    private String anatomicalDistrict;
    private Integer duration; // Duration in seconds
    private Integer targetRepetitions;
    private IntensityLevel intensityLevel;
    private Integer maxSafeHeartRate; // Maximum safe heart rate in BPM
    
    /** Minimum and maximum accepted heart rate in BPM.*/
    private static final int MIN_SAFE_HEART_RATE = 40;
    private static final int MAX_SAFE_HEART_RATE = 220;
    
    /**
     * Creates a rehabilitation exercise with the specified parameters.
     *
     * @param name the name of the exercise
     * @param anatomicalDistrict the anatomical district involved
     * @param duration the exercise duration in seconds, or null if not specified
     * @param targetRepetitions the target number of repetitions, or null if not specified
     * @param intensityLevel the intensity level of the exercise (LOW, MEDIUM, HIGH)
     * @param maxSafeHeartRate the maximum safe heart rate in BPM
     */
    public RehabilitationExercise(String name, String anatomicalDistrict, Integer duration, Integer targetRepetitions, IntensityLevel intensityLevel, Integer maxSafeHeartRate) {
        this.name = name;
        this.anatomicalDistrict = anatomicalDistrict;
        this.duration = duration;
        this.targetRepetitions = targetRepetitions;
        this.intensityLevel = intensityLevel;
        this.maxSafeHeartRate = maxSafeHeartRate;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAnatomicalDistrict() {
        return anatomicalDistrict;
    }

    public void setAnatomicalDistrict(String anatomicalDistrict) {
        this.anatomicalDistrict = anatomicalDistrict;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public Integer getTargetRepetitions() {
        return targetRepetitions;
    }

    public void setTargetRepetitions(Integer targetRepetitions) {
        this.targetRepetitions = targetRepetitions;
    }

    public IntensityLevel getIntensityLevel() {
        return intensityLevel;
    }

    public void setIntensityLevel(IntensityLevel intensityLevel) {
        this.intensityLevel = intensityLevel;
    }

    public Integer getMaxSafeHeartRate() {
        return maxSafeHeartRate;
    }

    public void setMaxSafeHeartRate(Integer maxSafeHeartRate) {
        this.maxSafeHeartRate = maxSafeHeartRate;
    }

    
    /**
    * Checks whether the exercise contains valid data.
    *
    * @return true if all exercise parameters are valid
    */
   public boolean isValid() {
       return getValidationError() == null;
   }

   /**
    * Returns the first validation error found in the exercise data.
    *
    * @return the error message, or null if the exercise is valid
    */
   public String getValidationError() {

        if (name == null || name.trim().isEmpty()) {
           return "Exercise name is required.";
        }

        if (anatomicalDistrict == null ||
            anatomicalDistrict.trim().isEmpty()) {
           return "Anatomical district is required.";
        }

        if (duration == null && targetRepetitions == null) {
            return "Enter a duration or target repetitions.";
        }

        if (duration != null && targetRepetitions != null) {
            return "Specify either duration or target repetitions, not both.";
        }

        if (duration != null && duration <= 0) {
            return "Duration must be greater than zero.";
        }

        if (targetRepetitions != null && targetRepetitions <= 0) {
            return "Target repetitions must be greater than zero.";
        }

        if (intensityLevel == null) {
            return "Please select an intensity level.";
        }

        if (maxSafeHeartRate == null) {
            return "Maximum safe heart rate is required.";
        }

        if (maxSafeHeartRate < MIN_SAFE_HEART_RATE ||
                maxSafeHeartRate > MAX_SAFE_HEART_RATE) {
            return "Maximum safe heart rate must be between "
                    + MIN_SAFE_HEART_RATE + " and "
                    + MAX_SAFE_HEART_RATE + " BPM.";
        }

        return null;
    }

    @Override
    public String toString() {
        return String.format(
        "RehabilitationExercise[name=%s, anatomicalDistrict=%s, duration=%s seconds, targetRepetitions=%s, intensityLevel=%s, maxSafeHeartRate=%s BPM]",
        name, anatomicalDistrict, duration, targetRepetitions, intensityLevel, maxSafeHeartRate
        );
    }
    
}
