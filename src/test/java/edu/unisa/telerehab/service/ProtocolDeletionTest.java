/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.IntensityLevel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests therapy protocol deletion and preservation
 * of other stored protocols.
 * @author alisiaromano
 */
class ProtocolDeletionTest {

    private final ProtocolService service = new ProtocolService();

    //Helper method to create a valid protocol
    private TherapyProtocol createValidProtocol() {
        return service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);
    }

    @Test
    void testDeleteExistingProtocol() {

        TherapyProtocol protocol = createValidProtocol();

        assertTrue(service.deleteProtocol(protocol));
        assertFalse(service.getProtocols().contains(protocol));
    }

    @Test
    void testDeleteLastProtocol() {

        TherapyProtocol protocol = createValidProtocol();

        service.deleteProtocol(protocol);

        assertTrue(service.getProtocols().isEmpty());
    }

    @Test
    void testPreserveOtherProtocols() {

        TherapyProtocol first = createValidProtocol();

        TherapyProtocol second = service.createProtocol("Cardiac Therapy", ClinicalProfileType.CARDIAC_REHAB);

        //Add an exercise to the second protocol
        ProtocolExercise exercise = service.addExerciseToProtocol(second,
                new RehabilitationExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120));

        service.deleteProtocol(first);

        //Verify that the remaining protocol is unchanged
        assertEquals(1, service.getProtocols().size());
        assertSame(second, service.getProtocols().get(0));
        assertEquals("Cardiac Therapy", second.getName());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB, second.getTargetPatientProfile());
        assertEquals(1, second.getExercises().size());
        assertSame(exercise, second.getExercises().get(0));
    }
    
    @Test
    void testPreserveExerciseLibrary() {

        ExerciseService exerciseService = new ExerciseService();
        RehabilitationExercise exercise = exerciseService.createExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120);
        TherapyProtocol protocol = createValidProtocol();
        service.addExerciseToProtocol(protocol, exercise);
        assertTrue(service.deleteProtocol(protocol));

        //Verify that the exercise library remains unchanged
        assertEquals(1, exerciseService.getAllExercises().size());
        assertSame(exercise, exerciseService.getAllExercises().get(0));
        assertEquals("Knee Extension", exercise.getName());
        assertEquals("Knee", exercise.getAnatomicalDistrict());
        assertEquals(30, exercise.getDuration());
        assertNull(exercise.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, exercise.getIntensityLevel());
        assertEquals(120, exercise.getMaxSafeHeartRate());
    }
    
    @Test
    void testDeleteProtocolWithDuplicateName() {

        TherapyProtocol first = createValidProtocol();
        TherapyProtocol second = createValidProtocol();

        //Delete only the selected protocol
        assertTrue(service.deleteProtocol(first));

        assertEquals(1, service.getProtocols().size());
        assertSame(second, service.getProtocols().get(0));
    }

    @Test
    void testDeleteNonExistingProtocol() {

        TherapyProtocol existing = createValidProtocol();

        TherapyProtocol notStored = new TherapyProtocol("Cardiac Therapy", ClinicalProfileType.CARDIAC_REHAB);

        assertFalse(service.deleteProtocol(notStored));
        assertEquals(1, service.getProtocols().size());
        assertSame(existing, service.getProtocols().get(0));
    }

    @Test
    void testDeleteNullProtocol() {

        TherapyProtocol existing = createValidProtocol();

        assertThrows(IllegalArgumentException.class,
                () -> service.deleteProtocol(null));

        assertEquals(1, service.getProtocols().size());
        assertSame(existing, service.getProtocols().get(0));
    }
}
