/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.IntensityLevel;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the retrieval of therapy protocols,
 * their details and associated exercises.
 * @author alisiaromano
 */

class ProtocolRetrievalTest {

    private final ProtocolService service = new ProtocolService();

    @Test
    void testRetrieveEmptyProtocolList() {

        //No protocols have been created
        assertTrue(service.getProtocols().isEmpty());
    }

    @Test
    void testRetrieveAllProtocols() {

        //Create two different protocols
        TherapyProtocol first = service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);

        TherapyProtocol second = service.createProtocol("Cardiac Therapy", ClinicalProfileType.CARDIAC_REHAB);

        //Verify that both protocols can be retrieved
        List<TherapyProtocol> protocols = service.getProtocols();

        assertEquals(2, protocols.size());
        assertTrue(protocols.contains(first));
        assertTrue(protocols.contains(second));
    }

    @Test
    void testRetrieveProtocolDetails() {

        service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);

        //Retrieve the stored protocol
        TherapyProtocol protocol = service.getProtocols().get(0);

        assertEquals("Knee Rehabilitation", protocol.getName());
        assertEquals(ClinicalProfileType.ATHLETIC,
                protocol.getTargetPatientProfile());
    }

    @Test
    void testRetrieveProtocolExercises() {

        TherapyProtocol protocol = service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);

        //Add exercises with different execution parameters
        service.addExerciseToProtocol(protocol,new RehabilitationExercise("Knee Extension", "Knee", 30, null,IntensityLevel.MEDIUM, 120));

        service.addExerciseToProtocol(protocol, new RehabilitationExercise("Leg Raise", "Leg", null, 10,IntensityLevel.LOW, 100));

        //Retrieve the exercises from the stored protocol
        List<ProtocolExercise> exercises =
                service.getProtocols().get(0).getExercises();

        assertEquals(2, exercises.size());

        //Verify the first exercise and its parameters
        ProtocolExercise first = exercises.get(0);

        assertEquals("Knee Extension", first.getName());
        assertEquals("Knee", first.getAnatomicalDistrict());
        assertEquals(30, first.getDuration());
        assertNull(first.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, first.getIntensityLevel());
        assertEquals(120, first.getMaxSafeHeartRate());

        //Verify the second exercise and its parameters
        ProtocolExercise second = exercises.get(1);

        assertEquals("Leg Raise", second.getName());
        assertEquals("Leg", second.getAnatomicalDistrict());
        assertNull(second.getDuration());
        assertEquals(10, second.getTargetRepetitions());
        assertEquals(IntensityLevel.LOW, second.getIntensityLevel());
        assertEquals(100, second.getMaxSafeHeartRate());
    }

    @Test
    void testRetrieveExercisesFromCorrectProtocol() {

        TherapyProtocol first = service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);

        service.createProtocol("Cardiac Therapy", ClinicalProfileType.CARDIAC_REHAB);

        //Add an exercise only to the first protocol
        service.addExerciseToProtocol(first, new RehabilitationExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120));

        List<TherapyProtocol> protocols = service.getProtocols();

        //Verify that each protocol retains its own exercises
        assertEquals(1, protocols.get(0).getExercises().size());
        assertTrue(protocols.get(1).getExercises().isEmpty());
    }
}
