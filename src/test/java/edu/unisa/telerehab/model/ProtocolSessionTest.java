/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the protocol session model
 * @author alisiaromano
 */

public class ProtocolSessionTest {
    //Helper method to create a valid protocol
    private TherapyProtocol createValidProtocol() {
        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation",ClinicalProfileType.CARDIAC_REHAB);    
            
        RehabilitationExercise exercise = new RehabilitationExercise("Knee Extension", "Knee", 30, null,IntensityLevel.MEDIUM, 120);
       
        protocol.addExercise(new ProtocolExercise(exercise));
        
        return protocol;
    }
    
    //Checks the initial state of the session
    @Test
        void testInitialSessionState() {
            TherapyProtocol protocol = createValidProtocol();
            ProtocolSession session = new ProtocolSession(protocol);

            assertEquals(SessionState.IDLE, session.getState());
            assertEquals(-1, session.getCurrentExerciseIndex());
            assertNull(session.getCurrentExercise());
            assertEquals(ClinicalProfileType.CARDIAC_REHAB,session.getTargetPatientProfile());
            assertEquals(1, session.getExercises().size());
    }
     
    //Checks that the session sequence is independent: changes to the original protocol do not affect the session
    @Test
    void testIndependentExerciseSequence() {
        TherapyProtocol protocol = createValidProtocol();
        ProtocolSession session = new ProtocolSession(protocol);
        
       //Remove the exercise from the original protocol
        protocol.removeExercise(protocol.getExercises().get(0));
        
        assertTrue(protocol.getExercises().isEmpty());
        assertEquals(1, session.getExercises().size());
    }
    
    //Checks that the internal list is protected: changes to the returned list do not affect the session
    @Test
    void testExercisesListEncapsulation() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        //Modify the returned list
        session.getExercises().clear();

        assertEquals(1, session.getExercises().size());
    }
    
    //Checks that a null protocol is rejected
    @Test
    void testNullProtocol() {
        assertThrows(IllegalArgumentException.class, () -> new ProtocolSession(null));
    }

    //Checks that an invalid protocol is rejected
    @Test
    void testInvalidProtocol() {
        TherapyProtocol protocol = new TherapyProtocol("", ClinicalProfileType.CARDIAC_REHAB);

        assertThrows(IllegalArgumentException.class,() -> new ProtocolSession(protocol));
    }

    //Checks that an empty protocol cannot be executed
    @Test
    void testEmptyProtocol() {
        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation",ClinicalProfileType.CARDIAC_REHAB);

        assertThrows(IllegalArgumentException.class,() -> new ProtocolSession(protocol));
        
    }
    
    //Checks that a protocol without a patient profile is rejected
    @Test
    void testMissingPatientProfile() {
        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation", null);

        assertThrows(IllegalArgumentException.class,() -> new ProtocolSession(protocol));
    }

    //Checks that starting selects the first exercise
    @Test
    void testStartSession() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertSame(session.getExercises().get(0),session.getCurrentExercise());
    }

    //Checks that an already running session cannot be started again
    @Test
    void testStartAlreadyRunningSession() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();

        assertThrows(IllegalStateException.class,() -> session.start());
    }
    
}

