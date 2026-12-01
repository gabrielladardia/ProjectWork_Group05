/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.repository.ExerciseRepository;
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
    @Test
    void testUpdateExerciseWithValidData() {
        // Arrange: create an exercise with valid initial data.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );
        // Act: update the exercise with new valid parameters.
        service.updateExercise(
                exercise, "Knee Flexion", "Knee", 45, null,
                IntensityLevel.LOW, 130
        );
        // Assert: verify that the exercise contains the new values.
        assertEquals("Knee Flexion", exercise.getName());
        assertEquals("Knee", exercise.getAnatomicalDistrict());
        assertEquals(45, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.LOW, exercise.getIntensityLevel());
        assertEquals(130, exercise.getMaxSafeHeartRate());

        //Verify that the updated exercise is still valid.
        assertTrue(exercise.isValid());
    }

    /**
     * Verifies that invalid modifications are rejected and that all original
     * exercise parameters are preserved.
     */
    @Test
    void testUpdateExerciseWithInvalidData() {
        // Arrange: create an exercise with valid initial data.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );
        // Act and Assert: attempt to update the exercise
        // with an invalid negative duration.
        // An IllegalArgumentException is expected.
        assertThrows(IllegalArgumentException.class, () -> {
            service.updateExercise(
                    exercise, "Knee Flexion", "Leg", -45, null,
                    IntensityLevel.HIGH, 150
            );
        });
        // Assert: verify that no original parameter was modified.
        assertEquals("Knee Extension", exercise.getName());
        assertEquals("Knee", exercise.getAnatomicalDistrict());
        assertEquals(30, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, exercise.getIntensityLevel());
        assertEquals(120, exercise.getMaxSafeHeartRate());

        // Verify that the original exercise remains valid.
        assertTrue(exercise.isValid());
    }

    /**
     * Verifies that a duration-based exercise can be converted into a
     * repetition-based exercise.
     */
    @Test
    void testUpdateExerciseFromDurationToRepetitions() {

        // Arrange: create a duration-based exercise.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );
        // Act: replace the duration with a target number
        // of repetitions.
        service.updateExercise(
                exercise, "Knee Extension", "Knee", null, 15,
                IntensityLevel.MEDIUM, 120
        );
        // Assert: verify that the previous duration is removed
        // and the new target repetitions are correctly stored.
        assertNull(exercise.getDuration());
        assertEquals(15, exercise.getTargetRepetitions());

        // Verify that the exercise satisfies the validation rules.
        assertTrue(exercise.isValid());
    }
    /**
     * Verifies that a repetition-based exercise can be converted into a
     * duration-based exercise.
     */
    @Test
    void testUpdateExerciseFromRepetitionsToDuration() {

        // Arrange: create a repetition-based exercise.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", null, 15,
                IntensityLevel.MEDIUM, 120
        );

        // Act: replace the repetitions with a duration.
        service.updateExercise(
                exercise, "Knee Extension", "Knee", 45, null,
                IntensityLevel.MEDIUM, 120
        );

        // Assert: verify the new duration and the removal
        // of the previous target repetitions.
        assertEquals(45, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertTrue(exercise.isValid());
    }
    /**
     * Verifies that updating a null exercise is not allowed.
     */
    @Test
    void testUpdateNullExercise() {

        // Arrange: no exercise is selected.
        RehabilitationExercise exercise = null;

        // Act and Assert: verify that attempting to update
        // a null exercise throws an exception.
        assertThrows(IllegalArgumentException.class, () -> {
            service.updateExercise(
                    exercise, "Knee Flexion", "Knee", 45, null,
                    IntensityLevel.MEDIUM, 120
            );
        });
    }
    /**
     * Verifies that a valid exercise is stored in the repository.
     */
    @Test
    void testValidExerciseIsStored() {

        ExerciseRepository repository = new ExerciseRepository();
        ExerciseService exerciseService = new ExerciseService(repository);

        RehabilitationExercise exercise = exerciseService.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        assertEquals(1, repository.findAll().size());
        assertSame(exercise, repository.findAll().get(0));
    }

    /**
     * Verifies that invalid exercises are not stored.
     */
    @Test
    void testInvalidExerciseIsNotStored() {

        ExerciseRepository repository = new ExerciseRepository();
        ExerciseService exerciseService = new ExerciseService(repository);

        assertThrows(IllegalArgumentException.class, () -> {
            exerciseService.createExercise(
                    "", "Knee", 30, null,
                    IntensityLevel.MEDIUM, 120
            );
        });

        assertTrue(repository.findAll().isEmpty());
    }
}
