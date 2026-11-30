/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the creation of rehabilitation exercises through ExerciseService,
 * verifying valid inputs and the rejection of invalid data.
 * @author Anna
 */
public class ExerciseServiceTest {

    private final ExerciseService service = new ExerciseService();

    @Test
    void testCreateValidExercise() {

        RehabilitationExercise exercise = service.createExercise(
            "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120
        );

        assertNotNull(exercise);
        assertTrue(exercise.isValid());
        assertEquals("Knee Extension", exercise.getName());
    }

    @Test
    void testCreateExerciseWithOnlyDuration() {

        RehabilitationExercise exercise = service.createExercise(
            "Knee Extension", "Knee", 20, null, IntensityLevel.MEDIUM, 120
        );

        assertNotNull(exercise);
        assertTrue(exercise.isValid());
    }

    @Test
    void testCreateExerciseWithOnlyRepetitions() {

        RehabilitationExercise exercise = service.createExercise(
            "Knee Extension", "Knee", null, 15, IntensityLevel.MEDIUM, 120
        );

        assertNotNull(exercise);
        assertTrue(exercise.isValid());
    }

    @Test
    void testCreateExerciseWithInvalidData() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                "", "Knee", 30, null, IntensityLevel.MEDIUM, 120
            );
        });
    }

    @Test
    void testCreateExerciseWithoutDurationAndRepetitions() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                "Knee Extension", "Knee", null, null, IntensityLevel.MEDIUM, 120
            );
        });
    }

    @Test
    void testCreateExerciseWithBothDurationAndRepetitions() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                "Knee Extension", "Knee", 30, 15, IntensityLevel.MEDIUM, 120
            );
        });
    }

    @Test
    void testCreateExerciseWithInvalidDuration() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                "Knee Extension", "Knee", 0, null, IntensityLevel.MEDIUM, 120
            );
        });
    }
    
    @Test
    void testCreateExerciseWithHeartRateBelowMinimum() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 10
            );
        });
    }
    
    @Test
    void testCreateExerciseWithHeartRateAboveMaximum() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 221
            );
        });
    }
}