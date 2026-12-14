/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the integration of protocol modifications
 * with the command history.
 * @author alisiaromano
 */
class ProtocolHistoryIntegrationTest {

    private ProtocolService service;
    private TherapyProtocol protocol;
    private RehabilitationExercise walking;
    private RehabilitationExercise kneeExtension;

    @BeforeEach
    void setUp() {

        service = new ProtocolService();

        protocol = service.createProtocol("Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        walking = new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110);
        kneeExtension = new RehabilitationExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120);
        
    }

    @Test
    void testInitiallyEmptyHistory() {

        assertFalse(service.canUndo(protocol));
        assertFalse(service.canRedo(protocol));
    }

    @Test
    void testUndoAndRedoExerciseAddition() {

        ProtocolExercise added = service.addExerciseToProtocol(protocol, walking);

        assertTrue(service.canUndo(protocol));
        assertFalse(service.canRedo(protocol));

        service.undo(protocol);

        assertTrue(protocol.getExercises().isEmpty());
        assertFalse(service.canUndo(protocol));
        assertTrue(service.canRedo(protocol));

        service.redo(protocol);

        assertEquals(1, protocol.getExercises().size());
        assertSame(added, protocol.getExercises().get(0));
        assertTrue(service.canUndo(protocol));
        assertFalse(service.canRedo(protocol));
    }

    @Test
    void testUndoAndRedoExerciseRemoval() {

        ProtocolExercise added = service.addExerciseToProtocol(protocol, walking);

        assertEquals(1, protocol.getExercises().size());

        service.removeExerciseFromProtocol(protocol, added);

        assertTrue(protocol.getExercises().isEmpty());

        service.undo(protocol);

        assertEquals(1, protocol.getExercises().size());
        assertSame(added, protocol.getExercises().get(0));

        service.redo(protocol);

        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testMixedCommandOrder() {

        ProtocolExercise first = service.addExerciseToProtocol(protocol, walking);
        ProtocolExercise second = service.addExerciseToProtocol(protocol, kneeExtension);

        service.removeExerciseFromProtocol(protocol, first);

        assertEquals(List.of(second), protocol.getExercises());

        //Undo removal
        service.undo(protocol);
        assertEquals(List.of(first, second), protocol.getExercises());

        //Undo second addition
        service.undo(protocol);
        assertEquals(List.of(first), protocol.getExercises());

        //Redo second addition
        service.redo(protocol);
        assertEquals(List.of(first, second), protocol.getExercises());

        //Redo removal
        service.redo(protocol);
        assertEquals(List.of(second), protocol.getExercises());
    }

    @Test
    void testNewOperationClearsRedoHistory() {

        service.addExerciseToProtocol(protocol, walking);

        service.undo(protocol);

        assertTrue(service.canRedo(protocol));

        ProtocolExercise added = service.addExerciseToProtocol(protocol, kneeExtension);

        assertFalse(service.canRedo(protocol));
        assertTrue(service.canUndo(protocol));
        assertEquals(List.of(added), protocol.getExercises());
    }

    @Test
    void testFailedOperationPreservesHistory() {

        ProtocolExercise first = service.addExerciseToProtocol(protocol, walking);
        ProtocolExercise second = service.addExerciseToProtocol(protocol, kneeExtension);

        service.undo(protocol);

        //Attempt to remove an exercise that is not in the protocol
        assertThrows(IllegalArgumentException.class, () -> service.removeExerciseFromProtocol(protocol, second));

        assertTrue(service.canUndo(protocol));
        assertTrue(service.canRedo(protocol));
        assertEquals(List.of(first), protocol.getExercises());

        service.redo(protocol);

        assertEquals(List.of(first, second), protocol.getExercises());
    }

    @Test
    void testIndependentProtocolHistories() {

        TherapyProtocol secondProtocol = service.createProtocol("Second Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = service.addExerciseToProtocol(protocol, walking);
        ProtocolExercise second = service.addExerciseToProtocol(secondProtocol, kneeExtension);

        service.undo(secondProtocol);

        assertEquals(List.of(first), protocol.getExercises());
        assertTrue(secondProtocol.getExercises().isEmpty());

        assertTrue(service.canUndo(protocol));
        assertFalse(service.canRedo(protocol));

        assertFalse(service.canUndo(secondProtocol));
        assertTrue(service.canRedo(secondProtocol));

        service.redo(secondProtocol);

        assertEquals(List.of(first), protocol.getExercises());
        assertEquals(List.of(second), secondProtocol.getExercises());
    }

    @Test
    void testProtocolDeletionClearsHistory() {

        service.addExerciseToProtocol(protocol, walking);
        service.addExerciseToProtocol(protocol, kneeExtension);

        service.undo(protocol);

        assertTrue(service.canUndo(protocol));
        assertTrue(service.canRedo(protocol));

        assertTrue(service.deleteProtocol(protocol));

        assertFalse(service.getProtocols().contains(protocol));
        assertFalse(service.canUndo(protocol));
        assertFalse(service.canRedo(protocol));
    }
    
    @Test
    void testHistoryAvailabilityWithoutSelectedProtocol() {

    assertFalse(service.canUndo(null));
    assertFalse(service.canRedo(null));
}
    
    @Test
    void testUndoAndRedoWithNullProtocol() {

        assertThrows(IllegalArgumentException.class, () -> service.undo(null));

        assertThrows(IllegalArgumentException.class, () -> service.redo(null));
    }    
    
}