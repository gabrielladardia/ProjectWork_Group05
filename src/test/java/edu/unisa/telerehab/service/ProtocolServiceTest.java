package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the addition of rehabilitation exercises to a therapy protocol
 * through ProtocolService, verifying valid additions and the rejection
 * of invalid protocols and exercises.
 * @author Francesco
 */
public class ProtocolServiceTest {

    private final ProtocolService service = new ProtocolService();

    // Helper method to create a valid protocol
    private TherapyProtocol createValidProtocol() {
        return new TherapyProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);
    }

    // Helper method to create a valid exercise
    private RehabilitationExercise createValidExercise() {
        return new RehabilitationExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120);
    }

    @Test
    void testAddValidExercise() {
        TherapyProtocol protocol = createValidProtocol();
        RehabilitationExercise exercise = createValidExercise();

        ProtocolExercise added = service.addExerciseToProtocol(protocol, exercise);

        assertNotNull(added);
        assertEquals(1, protocol.getExercises().size());
        assertSame(added, protocol.getExercises().get(0));
    }

    @Test
    void testAddedExerciseCopiesData() {
        TherapyProtocol protocol = createValidProtocol();
        RehabilitationExercise exercise = createValidExercise();

        ProtocolExercise added = service.addExerciseToProtocol(protocol, exercise);

        assertSame(exercise, added.getOriginalExercise());
        assertEquals("Knee Extension", added.getName());
        assertEquals("Knee", added.getAnatomicalDistrict());
        assertEquals(30, added.getDuration());
        assertNull(added.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, added.getIntensityLevel());
        assertEquals(120, added.getMaxSafeHeartRate());
    }

    @Test
    void testAddedExerciseIsIndependentCopy() {
        TherapyProtocol protocol = createValidProtocol();
        RehabilitationExercise exercise = createValidExercise();

        ProtocolExercise added = service.addExerciseToProtocol(protocol, exercise);

        // Changes to the original exercise must not affect the protocol
        exercise.setName("Modified Exercise");
        exercise.setDuration(60);
        exercise.setIntensityLevel(IntensityLevel.HIGH);

        assertEquals("Knee Extension", added.getName());
        assertEquals(30, added.getDuration());
        assertEquals(IntensityLevel.MEDIUM, added.getIntensityLevel());
    }

    @Test
    void testExerciseOrderIsPreserved() {
        TherapyProtocol protocol = createValidProtocol();
        RehabilitationExercise first = createValidExercise();
        RehabilitationExercise second = new RehabilitationExercise(
            "Squat", "Leg", null, 15, IntensityLevel.HIGH, 140
        );

        service.addExerciseToProtocol(protocol, first);
        service.addExerciseToProtocol(protocol, second);

        assertEquals(2, protocol.getExercises().size());
        assertEquals("Knee Extension", protocol.getExercises().get(0).getName());
        assertEquals("Squat", protocol.getExercises().get(1).getName());
    }

    @Test
    void testAddSameExerciseTwice() {
        TherapyProtocol protocol = createValidProtocol();
        RehabilitationExercise exercise = createValidExercise();

        ProtocolExercise first = service.addExerciseToProtocol(protocol, exercise);
        ProtocolExercise second = service.addExerciseToProtocol(protocol, exercise);

        assertEquals(2, protocol.getExercises().size());
        assertNotSame(first, second);
    }

    @Test
    void testAddExerciseToNullProtocol() {
        RehabilitationExercise exercise = createValidExercise();

        assertThrows(IllegalArgumentException.class, () -> {
            service.addExerciseToProtocol(null, exercise);
        });
    }

    @Test
    void testAddExerciseToInvalidProtocol() {
        TherapyProtocol protocol = new TherapyProtocol("", ClinicalProfileType.CARDIAC_REHAB);
        RehabilitationExercise exercise = createValidExercise();

        assertThrows(IllegalArgumentException.class, () -> {
            service.addExerciseToProtocol(protocol, exercise);
        });

        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testAddNullExercise() {
        TherapyProtocol protocol = createValidProtocol();

        assertThrows(IllegalArgumentException.class, () -> {
            service.addExerciseToProtocol(protocol, null);
        });

        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testAddInvalidExercise() {
        TherapyProtocol protocol = createValidProtocol();
        // Invalid: both duration and target repetitions are specified
        RehabilitationExercise exercise = new RehabilitationExercise(
            "Knee Extension", "Knee", 30, 15, IntensityLevel.MEDIUM, 120
        );

        assertThrows(IllegalArgumentException.class, () -> {
            service.addExerciseToProtocol(protocol, exercise);
        });

        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testFailedAdditionKeepsExistingExercises() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise existing = service.addExerciseToProtocol(protocol, createValidExercise());

        assertThrows(IllegalArgumentException.class, () -> {
            service.addExerciseToProtocol(protocol, null);
        });

        assertEquals(1, protocol.getExercises().size());
        assertSame(existing, protocol.getExercises().get(0));
    }
    /**
     * Verifies that an exercise can be removed from a therapy protocol.
     */
    @Test
    void testRemoveExerciseFromProtocol() {
        TherapyProtocol protocol = createValidProtocol();

        ProtocolExercise exercise = service.addExerciseToProtocol(
                protocol, createValidExercise()
        );

        service.removeExerciseFromProtocol(protocol, exercise);

        assertTrue(protocol.getExercises().isEmpty());
    }

    /**
     * Verifies that removing an exercise preserves the order of the remaining
     * exercises.
     */
    @Test
    void testRemoveExercisePreservesOrder() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise first = service.addExerciseToProtocol(protocol, createValidExercise());
        ProtocolExercise second = service.addExerciseToProtocol(protocol, createValidExercise());
        ProtocolExercise third = service.addExerciseToProtocol(protocol, createValidExercise());
        service.removeExerciseFromProtocol(protocol, second);

        assertEquals(2, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(third, protocol.getExercises().get(1));
    }

    /**
     * Verifies that an exercise not contained in the protocol cannot be
     * removed.
     */
    @Test
    void testRemoveNonExistingProtocolExercise() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise existing = service.addExerciseToProtocol(protocol, createValidExercise());     
        ProtocolExercise other = new ProtocolExercise(createValidExercise());
        assertThrows(IllegalArgumentException.class, ()-> service.removeExerciseFromProtocol(protocol, other));

        assertEquals(1, protocol.getExercises().size());
        assertSame(existing, protocol.getExercises().get(0));
    }
    /**
     * Verifies that removing an exercise from a null protocol is not allowed.
     */
    @Test
    void testRemoveExerciseFromNullProtocol() {
        ProtocolExercise exercise = new ProtocolExercise(createValidExercise());

        assertThrows(IllegalArgumentException.class, ()-> service.removeExerciseFromProtocol(null, exercise));
    }
    /**
     * Verifies that removing a null exercise from a protocol is not allowed.
     */
    @Test
    void testRemoveNullProtocolExercise() {
        TherapyProtocol protocol = createValidProtocol();
        assertThrows(IllegalArgumentException.class, ()-> service.removeExerciseFromProtocol(protocol, null));
    }
    /**
     * Verifies that removing a protocol exercise does not delete the original
     * library exercise.
     */
    @Test
    void testRemoveExercisePreservesLibrary() {

        ExerciseService exerciseService = new ExerciseService();

        RehabilitationExercise original = exerciseService.createExercise(
                "Knee Extension", "Knee", 30, null,
                IntensityLevel.MEDIUM, 120
        );

        TherapyProtocol protocol = createValidProtocol();

        ProtocolExercise copy = service.addExerciseToProtocol(protocol, original);

        service.removeExerciseFromProtocol(protocol, copy);

        assertTrue(protocol.getExercises().isEmpty());

        assertEquals(1, exerciseService.getAllExercises().size());
        assertSame(original, exerciseService.getAllExercises().get(0));

        assertEquals("Knee Extension", original.getName());
        assertEquals(30, original.getDuration());
        assertTrue(original.isValid());
    }
}
