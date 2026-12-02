/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the validation of rehabilitation exercise attributes,
 * including duration, repetitions, intensity level and heart rate.
 * @author Anna
 */
class RehabilitationExerciseTest {

    // Helper method to create a valid duration-based exercise
    private RehabilitationExercise createValidExercise() {
        return new RehabilitationExercise(
            "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120
        );
    }

    /**
     * Verifies that an exercise with only duration is valid.
     */
    @Test
    void testExerciseWithOnlyDuration() {
        RehabilitationExercise exercise = createValidExercise();
        assertTrue(exercise.isValid());
    }
    
    /**
     * Verifies that an exercise with only target repetitions is valid.
     */
    @Test
    void testExerciseWithOnlyRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);
        exercise.setTargetRepetitions(15);
        assertTrue(exercise.isValid());
    }
    
    /**
     * Verifies that duration and target repetitions
     * cannot be specified at the same time.
     */
    @Test
    void testExerciseWithBothDurationAndRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setTargetRepetitions(15);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that an exercise must have either
     * duration or target repetitions.
     */
    @Test
    void testExerciseWithoutDurationAndRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that zero and negative duration values are invalid.
     */
    @Test
    void testExerciseWithInvalidDuration() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setDuration(0);
        assertFalse(exercise.isValid());

        exercise.setDuration(-10);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that zero and negative repetition values are invalid.
     */
    @Test
    void testExerciseWithInvalidRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);

        exercise.setTargetRepetitions(0);
        assertFalse(exercise.isValid());

        exercise.setTargetRepetitions(-5);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that null and blank exercise names are invalid.
     */
    @Test
    void testExerciseWithoutName() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setName(null);
        assertFalse(exercise.isValid());

        exercise.setName("   ");
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that null and blank anatomical districts are invalid.
     */
    @Test
    void testExerciseWithoutAnatomicalDistrict() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setAnatomicalDistrict(null);
        assertFalse(exercise.isValid());

        exercise.setAnatomicalDistrict("   ");
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that an intensity level is required.
     */
    @Test
    void testExerciseWithoutIntensityLevel() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setIntensityLevel(null);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that a maximum safe heart rate is required.
     */
    @Test
    void testExerciseWithoutMaxSafeHeartRate() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(null);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that heart rate values below the minimum
     * accepted value are invalid.
     */
    @Test
    void testExerciseWithHeartRateBelowMinimum() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(39);
        assertFalse(exercise.isValid());
    }
    
    /**
     * Verifies that the minimum accepted heart rate is valid.
     */
    @Test
    void testExerciseWithMinimumHeartRate() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(40);
        assertTrue(exercise.isValid());
    }
    
    /**
     * Verifies that the maximum accepted heart rate is valid.
     */
    @Test
    void testExerciseWithMaximumHeartRate() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(220);
        assertTrue(exercise.isValid());
    }
    
    /**
     * Verifies that heart rate values above the maximum
     * accepted value are invalid.
     */
    @Test
    void testExerciseWithHeartRateAboveMaximum() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(221);
        assertFalse(exercise.isValid());
    }
}
