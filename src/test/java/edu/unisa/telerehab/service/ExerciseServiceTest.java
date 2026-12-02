/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.repository.ExerciseRepository;
import org.junit.jupiter.api.Test;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.medsim.ClinicalProfileType;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the management of rehabilitation exercises through ExerciseService,
 * including creation, validation, storage, retrieval, update and deletion.
 *
 * @author Anna
 */
public class ExerciseServiceTest {

    private final ExerciseService service = new ExerciseService();

    /**
     * Verifies the creation of a valid duration-based exercise.
     */
    @Test
    void testCreateExerciseWithOnlyDuration() {

        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 20, null,
                IntensityLevel.MEDIUM, 120
        );

        assertNotNull(exercise);
        assertTrue(exercise.isValid());
        assertEquals("Knee Extension", exercise.getName());
        assertEquals("Knee", exercise.getAnatomicalDistrict());
        assertEquals(20, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, exercise.getIntensityLevel());
        assertEquals(120, exercise.getMaxSafeHeartRate());
    }

    /**
     * Verifies the creation of a valid repetition-based exercise.
     */
    @Test
    void testCreateExerciseWithOnlyRepetitions() {

        RehabilitationExercise exercise = service.createExercise(
                "Shoulder Rotation", "Shoulder", null, 15,
                IntensityLevel.LOW, 100
        );

        assertNotNull(exercise);
        assertTrue(exercise.isValid());
        assertEquals("Shoulder Rotation", exercise.getName());
        assertEquals("Shoulder", exercise.getAnatomicalDistrict());
        assertNull(exercise.getDuration());
        assertEquals(15, exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.LOW, exercise.getIntensityLevel());
        assertEquals(100, exercise.getMaxSafeHeartRate());
    }

    /**
     * Verifies that an exercise with an empty name
     * cannot be created.
     */
    @Test
    void testCreateExerciseWithoutName() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                    "", "Knee", 30, null,
                    IntensityLevel.MEDIUM, 120
            );
        });
    }
    
    /**
     * Verifies that duration and target repetitions
     * cannot be specified at the same time.
     */
    @Test
    void testCreateExerciseWithoutDurationAndRepetitions() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                    "Knee Extension", "Knee", null, null, IntensityLevel.MEDIUM, 120
            );
        });
    }

    /**
     * Verifies that duration and target repetitions
     * cannot be specified at the same time.
     */    
    @Test
    void testCreateExerciseWithBothDurationAndRepetitions() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                    "Knee Extension", "Knee", 30, 15, IntensityLevel.MEDIUM, 120
            );
        });
    }
    
    /**
     * Verifies that an exercise with zero duration
     * cannot be created.
     */
    @Test
    void testCreateExerciseWithInvalidDuration() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                    "Knee Extension", "Knee", 0, null, IntensityLevel.MEDIUM, 120
            );
        });
    }

    /**
     * Verifies that an exercise with a maximum safe heart rate
     * below the minimum accepted value cannot be created.
     */    
    @Test
    void testCreateExerciseWithHeartRateBelowMinimum() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.createExercise(
                    "Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 10
            );
        });
    }
    
    /**
     * Verifies that an exercise with a maximum safe heart rate
     * above the maximum accepted value cannot be created.
     */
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
    
    /**
     * Verifies that an update with an invalid maximum heart rate is rejected
     * and all original parameters remain unchanged.
     */
    @Test
    void testUpdateExerciseWithInvalidHeartRate() {

        // Arrange: create a valid exercise.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        // Act and Assert: reject an invalid update.
        assertThrows(IllegalArgumentException.class, () -> {
            service.updateExercise(
                    exercise, "Knee Flexion", "Leg", 45, null,
                    IntensityLevel.HIGH, 300
            );
        });

        // Assert: verify that the original values are preserved.
        assertEquals("Knee Extension", exercise.getName());
        assertEquals("Knee", exercise.getAnatomicalDistrict());
        assertEquals(30, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, exercise.getIntensityLevel());
        assertEquals(120, exercise.getMaxSafeHeartRate());
    }

    /**
     * Verifies that an exercise cannot be updated with both duration and target
     * repetitions.
     */
    @Test
    void testUpdateExerciseWithBothModes() {

        // Arrange: create a valid duration-based exercise.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        // Act and Assert: reject an update containing both modes.
        assertThrows(IllegalArgumentException.class, () -> {
            service.updateExercise(
                    exercise, "Knee Extension", "Knee", 45, 15,
                    IntensityLevel.MEDIUM, 120
            );
        });

        // Assert: verify that the original mode is preserved.
        assertEquals(30, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertTrue(exercise.isValid());
    }

    /**
     * Verifies that updating a library exercise does not affect existing
     * protocol exercise copies. New copies must use the updated parameters.
     */
    @Test
    void testUpdateExercisePreservesProtocolCopy() {

        // Arrange: create an exercise and its protocol copy.
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        ProtocolExercise existingCopy = new ProtocolExercise(exercise);

        // Act: update the original library exercise.
        service.updateExercise(
                exercise, "Knee Flexion", "Leg", null, 15,
                IntensityLevel.HIGH, 140
        );

        // Assert: verify that the existing copy remains unchanged.
        assertEquals("Knee Extension", existingCopy.getName());
        assertEquals("Knee", existingCopy.getAnatomicalDistrict());
        assertEquals(30, existingCopy.getDuration());
        assertNull(existingCopy.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, existingCopy.getIntensityLevel());
        assertEquals(120, existingCopy.getMaxSafeHeartRate());

        // Verify that a new copy uses the updated parameters.
        ProtocolExercise newCopy = new ProtocolExercise(exercise);

        assertEquals("Knee Flexion", newCopy.getName());
        assertEquals("Leg", newCopy.getAnatomicalDistrict());
        assertNull(newCopy.getDuration());
        assertEquals(15, newCopy.getTargetRepetitions());
        assertEquals(IntensityLevel.HIGH, newCopy.getIntensityLevel());
        assertEquals(140, newCopy.getMaxSafeHeartRate());
    }

    /**
     * Verifies that an unused exercise can be deleted and is no longer
     * available in the library.
     */
    @Test
    void testDeleteUnusedExercise() {
        ProtocolService protocolService = new ProtocolService();
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );
        // Verify that the exercise is initially stored.
        assertTrue(service.getAllExercises().contains(exercise));

        assertDoesNotThrow(()
                -> service.deleteExercise(exercise, protocolService)
        );

        // Verify that the exercise was removed from the library.
        assertFalse(service.getAllExercises().contains(exercise));
        assertTrue(service.getAllExercises().isEmpty());

        // Verify that the same exercise cannot be deleted again.
        assertThrows(IllegalArgumentException.class, ()
                -> service.deleteExercise(exercise, protocolService)
        );
    }
    /**
     * Verifies that an exercise used in a therapy protocol cannot be deleted.
     */
    @Test
    void testDeleteExerciseUsedInProtocol() {

        ProtocolService protocolService = new ProtocolService();

        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        TherapyProtocol protocol = protocolService.createProtocol(
                "Rehabilitation Protocol",
                ClinicalProfileType.CARDIAC_REHAB
        );

        protocolService.addExerciseToProtocol(protocol, exercise);

        assertThrows(IllegalStateException.class, ()
                -> service.deleteExercise(exercise, protocolService)
        );

        // Verify that the protocol remains unchanged.
        assertEquals(1, protocol.getExercises().size());
        assertSame(exercise,protocol.getExercises().get(0).getOriginalExercise());
        // Verify that the exercise remains in the library.
        assertTrue(service.getAllExercises().contains(exercise));
        assertEquals(1, service.getAllExercises().size());
    }

    /**
     * Verifies that an exercise not stored in the library cannot be deleted.
     */
    @Test
    void testDeleteNonExistingExercise() {

        ProtocolService protocolService = new ProtocolService();

        RehabilitationExercise exercise = new RehabilitationExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        assertThrows(IllegalArgumentException.class, ()
                -> service.deleteExercise(exercise, protocolService)
        );
    }
    
    /**
     * Verifies that deleting a null exercise is not allowed.
     */
    @Test
    void testDeleteNullExercise() {

        ProtocolService protocolService = new ProtocolService();

        assertThrows(IllegalArgumentException.class, ()
                -> service.deleteExercise(null, protocolService)
        );
    }
    
    /**
     * Verifies that an exercise used in a protocol remains protected from
     * deletion after an update.
     */
    @Test
    void testDeleteModifiedExerciseUsedInProtocol() {

        ProtocolService protocolService = new ProtocolService();

        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        TherapyProtocol protocol = protocolService.createProtocol(
                "Rehabilitation Protocol",
                ClinicalProfileType.CARDIAC_REHAB
        );

        protocolService.addExerciseToProtocol(protocol, exercise);

        // Update the original library exercise.
        service.updateExercise(
                exercise, "Knee Flexion", "Leg", 45, null,
                IntensityLevel.HIGH, 140
        );

        // Deletion must still be prevented.
        assertThrows(IllegalStateException.class, ()
                -> service.deleteExercise(exercise, protocolService)
        );
    }
    
    /**
     * Verifies that an empty exercise library returns no exercises.
     */
    @Test
    void testGetAllExercisesWhenEmpty() {

        assertTrue(service.getAllExercises().isEmpty());
    }
    
    
    /**
     * Verifies that all stored exercises are retrieved
     * from the exercise library.
     */
    @Test
    void testGetAllExercisesWithMultipleExercises() {

        RehabilitationExercise exercise1 = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        RehabilitationExercise exercise2 = service.createExercise(
                "Shoulder Rotation", "Shoulder", null, 15,
                IntensityLevel.LOW, 100
        );

        assertEquals(2, service.getAllExercises().size());

        assertTrue(service.getAllExercises().contains(exercise1));
        assertTrue(service.getAllExercises().contains(exercise2));
    }


    /**
     * Verifies that a retrieved duration-based exercise
     * preserves all its original parameters.
     */
    @Test
    void testGetAllExercisesPreservesDurationExerciseDetails() {

        service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        RehabilitationExercise exercise =
                service.getAllExercises().get(0);

        assertEquals("Knee Extension", exercise.getName());
        assertEquals("Knee", exercise.getAnatomicalDistrict());
        assertEquals(30, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, exercise.getIntensityLevel());
        assertEquals(120, exercise.getMaxSafeHeartRate());
    }
    

    /**
     * Verifies that a retrieved repetition-based exercise
     * preserves all its original parameters.
     */
    @Test
    void testGetAllExercisesPreservesRepetitionExerciseDetails() {

        service.createExercise(
                "Shoulder Rotation", "Shoulder", null, 15,
                IntensityLevel.LOW, 100
        );

        RehabilitationExercise exercise =
                service.getAllExercises().get(0);

        assertEquals("Shoulder Rotation", exercise.getName());
        assertEquals("Shoulder", exercise.getAnatomicalDistrict());
        assertNull(exercise.getDuration());
        assertEquals(15, exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.LOW, exercise.getIntensityLevel());
        assertEquals(100, exercise.getMaxSafeHeartRate());
    }
    
    /**
     * Verifies that deleting an exercise does not affect the other exercises
     * stored in the library.
     */
    @Test
    void testDeleteExercisePreservesOtherExercises() {
        ProtocolService protocolService = new ProtocolService();
        RehabilitationExercise exercise1 = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );
        RehabilitationExercise exercise2 = service.createExercise(
                "Arm Flexion", "Arm", null, 15,
                IntensityLevel.LOW, 110
        );
        RehabilitationExercise exercise3 = service.createExercise(
                "Leg Stretch", "Leg", 45, null,
                IntensityLevel.MEDIUM, 130
        );
        // Delete only the first exercise.
        service.deleteExercise(exercise1, protocolService);

        // Verify the remaining exercises.
        assertEquals(2, service.getAllExercises().size());
        assertFalse(service.getAllExercises().contains(exercise1));
        assertSame(exercise2, service.getAllExercises().get(0));
        assertSame(exercise3, service.getAllExercises().get(1));

        // Verify that the remaining exercises are unchanged.
        assertEquals("Arm Flexion", exercise2.getName());
        assertEquals(15, exercise2.getTargetRepetitions());
        assertEquals("Leg Stretch", exercise3.getName());
        assertEquals(45, exercise3.getDuration());
    }
    /**
     * Verifies that deletion is rejected when the protocol service is not
     * available.
     */
    @Test
    void testDeleteExerciseWithNullProtocolService() {
        RehabilitationExercise exercise = service.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );
        assertThrows(IllegalArgumentException.class, () -> service.deleteExercise(exercise, null));
        assertTrue(service.getAllExercises().contains(exercise));
    }
}
