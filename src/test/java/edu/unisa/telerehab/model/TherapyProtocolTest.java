package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the creation, validation and management
 * of therapy protocols.
 * @author alisiaromano
 */
class TherapyProtocolTest {

    //Helper method to create a valid protocol
    private TherapyProtocol createValidProtocol() {
        return new TherapyProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);
    }
    
    //Helper method to create a valid protocol exercise
    private ProtocolExercise createValidProtocolExercise() {
        RehabilitationExercise exercise = new RehabilitationExercise("Knee Extension", "Knee", 30, null,IntensityLevel.MEDIUM, 120);

        return new ProtocolExercise(exercise);
    }

    @Test
    void testValidProtocol() {
        TherapyProtocol protocol = createValidProtocol();

        assertTrue(protocol.isValid());
        assertEquals("Cardiac Rehabilitation", protocol.getName());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB,
                     protocol.getTargetPatientProfile());
    }

    @Test
    void testProtocolWithoutName() {
        TherapyProtocol protocol = new TherapyProtocol(null, ClinicalProfileType.CARDIAC_REHAB);
        assertFalse(protocol.isValid());

        protocol = new TherapyProtocol("", ClinicalProfileType.CARDIAC_REHAB);
        assertFalse(protocol.isValid());

        protocol = new TherapyProtocol("   ", ClinicalProfileType.CARDIAC_REHAB);
        assertFalse(protocol.isValid());
    }

    @Test
    void testProtocolWithoutPatientProfile() {
        TherapyProtocol protocol = new TherapyProtocol(
            "Cardiac Rehabilitation", null
        );
        assertFalse(protocol.isValid());
    }

    @Test
    void testInitiallyEmptyProtocol() {
        TherapyProtocol protocol = createValidProtocol();

        assertTrue(protocol.getExercises().isEmpty());
    }
    
    @Test
    void testAddExercise() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise exercise = createValidProtocolExercise();

        protocol.addExercise(exercise);

        assertEquals(1, protocol.getExercises().size());
        assertSame(exercise, protocol.getExercises().get(0));
    }
    
    @Test
    void testExerciseOrder() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise first = createValidProtocolExercise();
        ProtocolExercise second = createValidProtocolExercise();

        protocol.addExercise(first);
        protocol.addExercise(second);

        assertEquals(2, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(second, protocol.getExercises().get(1));
    }
    
    @Test
    void testAddNullExercise() {
        TherapyProtocol protocol = createValidProtocol();

        assertThrows(IllegalArgumentException.class,
                () -> protocol.addExercise(null));

        assertTrue(protocol.getExercises().isEmpty());
    }
    
    @Test
    void testRemoveExercise() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise first = createValidProtocolExercise();
        ProtocolExercise second = createValidProtocolExercise();
        ProtocolExercise third = createValidProtocolExercise();

        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);

        assertTrue(protocol.removeExercise(second));

        assertEquals(2, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(third, protocol.getExercises().get(1));
    }
    
    @Test
    void testRemoveNonExistingExercise() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise first = createValidProtocolExercise();
        ProtocolExercise second = createValidProtocolExercise();

        protocol.addExercise(first);

        assertFalse(protocol.removeExercise(second));
        assertEquals(1, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
    }
    
    @Test
    void testExercisesListEncapsulation() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise exercise = createValidProtocolExercise();

        protocol.addExercise(exercise);

        protocol.getExercises().clear();

        assertEquals(1, protocol.getExercises().size());
        assertSame(exercise, protocol.getExercises().get(0));
    }   
    
    @Test
    void testInsertExerciseAtSpecifiedIndex() {

        TherapyProtocol protocol = createValidProtocol();

        ProtocolExercise first = createValidProtocolExercise();
        ProtocolExercise second = createValidProtocolExercise();
        ProtocolExercise inserted = createValidProtocolExercise();

        protocol.addExercise(first);
        protocol.addExercise(second);

        protocol.insertExercise(1, inserted);

        assertEquals(3, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(inserted, protocol.getExercises().get(1));
        assertSame(second, protocol.getExercises().get(2));
    }

    @Test
    void testInsertExerciseAtEnd() {

        TherapyProtocol protocol = createValidProtocol();

        ProtocolExercise first = createValidProtocolExercise();
        ProtocolExercise second = createValidProtocolExercise();

        protocol.addExercise(first);
        protocol.insertExercise(1, second);

        assertEquals(2, protocol.getExercises().size());
        assertSame(second, protocol.getExercises().get(1));
    }

    @Test
    void testInsertExerciseAtInvalidIndex() {

        TherapyProtocol protocol = createValidProtocol();
        ProtocolExercise exercise = createValidProtocolExercise();

        assertThrows(IllegalArgumentException.class, () -> protocol.insertExercise(-1, exercise));

        assertThrows(IllegalArgumentException.class, () -> protocol.insertExercise(1, exercise));

        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testInsertNullExercise() {

        TherapyProtocol protocol = createValidProtocol();

        assertThrows(IllegalArgumentException.class, () -> protocol.insertExercise(0, null));

        assertTrue(protocol.getExercises().isEmpty());
    }    
    
}

