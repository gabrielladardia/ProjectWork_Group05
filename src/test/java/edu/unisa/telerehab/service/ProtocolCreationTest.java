/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.repository.ProtocolRepository;
import edu.unisa.telerehab.repository.InMemoryProtocolRepository;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests therapy protocol creation, validation and storage.
 * @author alisiaromano
 */
class ProtocolCreationTest {

    private final ProtocolService service = new ProtocolService();

    @Test
    void testCreateValidProtocol() {
        TherapyProtocol protocol = service.createProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);
        
        assertNotNull(protocol);
        assertEquals("Cardiac Rehabilitation", protocol.getName());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB,protocol.getTargetPatientProfile());
    }

    @Test
    void testCreatedProtocolIsEmpty() {
        TherapyProtocol protocol = service.createProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);
        
        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testCreatedProtocolIsStored() {
        TherapyProtocol protocol = service.createProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);
        
        assertEquals(1, service.getProtocols().size());
        assertSame(protocol, service.getProtocols().get(0));
    }

    @Test
    void testCreateProtocolWithHypertensiveProfile() {
        TherapyProtocol protocol = service.createProtocol("Hypertension Rehabilitation", ClinicalProfileType.HYPERTENSIVE);

        assertNotNull(protocol);
        assertEquals("Hypertension Rehabilitation", protocol.getName());
        assertEquals(ClinicalProfileType.HYPERTENSIVE, protocol.getTargetPatientProfile());
        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testCreateProtocolWithNullName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createProtocol(null, ClinicalProfileType.ATHLETIC));
    }

    @Test
    void testCreateProtocolWithEmptyName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createProtocol("", ClinicalProfileType.ATHLETIC));
    }

    @Test
    void testCreateProtocolWithBlankName() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createProtocol("   ", ClinicalProfileType.ATHLETIC));
    }

    @Test
    void testCreateProtocolWithNullProfile() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createProtocol("Rehabilitation Protocol", null));
    }

    @Test
    void testCreateProtocolsWithSameName() {
        TherapyProtocol first = service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);

        TherapyProtocol second = service.createProtocol("Knee Rehabilitation", ClinicalProfileType.ATHLETIC);

        assertEquals(2, service.getProtocols().size());
        assertNotSame(first, second);
    }

    @Test
    void testInvalidProtocolIsNotStored() {
        TherapyProtocol existing = service.createProtocol(
                "Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);

        assertThrows(IllegalArgumentException.class,
                () -> service.createProtocol("", ClinicalProfileType.ATHLETIC));

        assertEquals(1, service.getProtocols().size());
        assertSame(existing, service.getProtocols().get(0));
    }

    @Test
    void testSharedRepository() {
        ProtocolRepository repository = new InMemoryProtocolRepository();
        ProtocolService firstService = new ProtocolService(repository);
        ProtocolService secondService = new ProtocolService(repository);

        TherapyProtocol protocol = firstService.createProtocol(
                "Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB
        );

        assertEquals(1, secondService.getProtocols().size());
        assertSame(protocol, secondService.getProtocols().get(0));
    }
}
