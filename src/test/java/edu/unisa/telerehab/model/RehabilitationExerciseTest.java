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

    // Helper method to create a valid exercise
    private RehabilitationExercise createValidExercise() {
        return new RehabilitationExercise(
            "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120
        );
    }

    @Test
    void testValidExercise() {
        RehabilitationExercise exercise = createValidExercise();
        assertTrue(exercise.isValid());
    }

    @Test
    void testExerciseWithOnlyDuration() {
        RehabilitationExercise exercise = createValidExercise();
        assertTrue(exercise.isValid());
    }

    @Test
    void testExerciseWithOnlyRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);
        exercise.setTargetRepetitions(15);
        assertTrue(exercise.isValid());
    }

    @Test
    void testExerciseWithBothDurationAndRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setTargetRepetitions(15);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithoutDurationAndRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithInvalidDuration() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setDuration(0);
        assertFalse(exercise.isValid());

        exercise.setDuration(-10);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithInvalidRepetitions() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);

        exercise.setTargetRepetitions(0);
        assertFalse(exercise.isValid());

        exercise.setTargetRepetitions(-5);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithoutName() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setName(null);
        assertFalse(exercise.isValid());

        exercise.setName("   ");
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithoutAnatomicalDistrict() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setAnatomicalDistrict(null);
        assertFalse(exercise.isValid());

        exercise.setAnatomicalDistrict("   ");
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithoutIntensityLevel() {
        RehabilitationExercise exercise = createValidExercise();
        exercise.setIntensityLevel(null);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithoutMaxSafeHeartRate() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(null);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithHeartRateBelowMinimum() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(39);
        assertFalse(exercise.isValid());
    }

    @Test
    void testExerciseWithMinimumHeartRate() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(40);
        assertTrue(exercise.isValid());
    }

    @Test
    void testExerciseWithMaximumHeartRate() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(220);
        assertTrue(exercise.isValid());
    }

    @Test
    void testExerciseWithHeartRateAboveMaximum() {
        RehabilitationExercise exercise = createValidExercise();

        exercise.setMaxSafeHeartRate(221);
        assertFalse(exercise.isValid());
    }
}
