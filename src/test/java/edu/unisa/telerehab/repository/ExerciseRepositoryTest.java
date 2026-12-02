/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.repository;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

/**
 * Tests the storage and retrieval of rehabilitation exercises
 * in ExerciseRepository, including invalid inputs and
 * the independence of the returned list.
 *
 * @author Anna
 */
public class ExerciseRepositoryTest {

    private final ExerciseRepository repository =
            new ExerciseRepository();

    /**
     * Verifies that a newly created repository
     * contains no rehabilitation exercises.
     */
    @Test
    void testFindAllWhenEmpty() {

        assertTrue(repository.findAll().isEmpty());
    }  
    
    /**
     * Verifies that a rehabilitation exercise is correctly
     * stored and retrieved from the repository.
     */    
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

    /**
     * Verifies that multiple rehabilitation exercises
     * can be stored and retrieved from the repository.
     */    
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

    /**
     * Verifies that null exercises cannot be stored
     * and that the repository remains empty.
     */    
    @Test
    void testSaveNullExercise() {

        assertThrows(IllegalArgumentException.class, () -> {
            repository.save(null);
        });

        assertTrue(repository.findAll().isEmpty());
    }
    

    /**
     * Verifies that modifying the retrieved list
     * does not affect the repository.
     */
    @Test
    void testFindAllReturnsIndependentList() {

        RehabilitationExercise exercise =
                new RehabilitationExercise(
                        "Knee Extension", "Knee", 30, null,
                        IntensityLevel.MEDIUM, 120
                );

        repository.save(exercise);

        // Retrieve and clear the returned list
        List<RehabilitationExercise> retrievedExercises =
                repository.findAll();

        retrievedExercises.clear();

        // Verify that the repository remains unchanged
        assertEquals(1, repository.findAll().size());
        assertSame(exercise, repository.findAll().get(0));
    }
    
}
