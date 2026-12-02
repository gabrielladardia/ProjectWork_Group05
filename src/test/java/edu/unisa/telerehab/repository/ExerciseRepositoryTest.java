/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.repository;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the storage of rehabilitation exercises
 * in ExerciseRepository.
 *
 * @author Anna
 */
public class ExerciseRepositoryTest {

    private final ExerciseRepository repository =
            new ExerciseRepository();

    @Test
    void testSaveExercise() {

        RehabilitationExercise exercise =
                new RehabilitationExercise(
                        "Knee Extension", "Knee", 30, null,
                        IntensityLevel.MEDIUM, 120
                );

        repository.save(exercise);

        assertEquals(1, repository.findAll().size());
        assertSame(exercise, repository.findAll().get(0));
    }

    @Test
    void testSaveMultipleExercises() {

        RehabilitationExercise firstExercise =
                new RehabilitationExercise(
                        "Knee Extension", "Knee", 30, null,
                        IntensityLevel.MEDIUM, 120
                );

        RehabilitationExercise secondExercise =
                new RehabilitationExercise(
                        "Shoulder Rotation", "Shoulder", null, 15,
                        IntensityLevel.LOW, 100
                );

        repository.save(firstExercise);
        repository.save(secondExercise);

        assertEquals(2, repository.findAll().size());
        assertTrue(repository.findAll().contains(firstExercise));
        assertTrue(repository.findAll().contains(secondExercise));
    }

    @Test
    void testSaveNullExercise() {

        assertThrows(IllegalArgumentException.class, () -> {
            repository.save(null);
        });

        assertTrue(repository.findAll().isEmpty());
    }
}
