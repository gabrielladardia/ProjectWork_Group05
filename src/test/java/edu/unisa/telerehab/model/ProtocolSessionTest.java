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
    
    //Helper method to create a protocol with multiple exercises
    private TherapyProtocol createMultiExerciseProtocol() {
        TherapyProtocol protocol = createValidProtocol();

        RehabilitationExercise exercise = new RehabilitationExercise("Squat", "Leg", 40, null,IntensityLevel.MEDIUM, 130);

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
    
    //Checks the transition to the next exercise
    @Test
    void testAutomaticExerciseTransition() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();

        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(SessionState.RUNNING, session.getState());
        assertSame(session.getExercises().get(1), session.getCurrentExercise());
    }    
    
    //Checks that the protocol ends after the last exercise
    @Test
    void testProtocolCompletion() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();
        session.completeCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(2, session.getCurrentExerciseIndex());
        assertNull(session.getCurrentExercise());
    }
    
    //Checks that an exercise cannot be completed before starting
    @Test
    void testCompletionBeforeStart() {
        ProtocolSession session = new ProtocolSession(
                createValidProtocol()
        );

        assertThrows(IllegalStateException.class, () -> session.completeCurrentExercise());

        assertEquals(SessionState.IDLE, session.getState());
        assertEquals(-1, session.getCurrentExerciseIndex());
    }  
    
    //Checks the completion of a single-exercise protocol
    @Test
    void testSingleExerciseProtocolCompletion() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();
        session.completeCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertNull(session.getCurrentExercise());
    }
    
    //Checks that a completed protocol cannot advance further
    @Test
    void testAdvanceAfterCompletion() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class,() -> session.completeCurrentExercise());

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(1, session.getCurrentExerciseIndex());
    }    
    
    //Checks protocol progress before starting
    @Test
    void testInitialProtocolProgress() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        assertEquals(2, session.getTotalExerciseCount());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(2, session.getRemainingExerciseCount());
        assertEquals(2, session.getUpcomingExercises().size());
    }
    
    //Checks protocol progress after starting
    @Test
    void testProgressAfterStart() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();

        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(2, session.getRemainingExerciseCount());
        assertEquals(1, session.getUpcomingExercises().size());
    }
    
    //Checks progress after completing an exercise
    @Test
    void testProgressAfterExerciseCompletion() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();

        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
        assertTrue(session.getUpcomingExercises().isEmpty());
    }    
    
    //Checks progress after protocol completion
    @Test
    void testProgressAfterProtocolCompletion() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();
        session.completeCurrentExercise();

        assertEquals(2, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(0, session.getRemainingExerciseCount());
        assertTrue(session.getUpcomingExercises().isEmpty());
    }
    
    //Checks that the upcoming exercise list is protected
    @Test
    void testUpcomingExercisesEncapsulation() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.getUpcomingExercises().clear();

        assertEquals(1, session.getUpcomingExercises().size());
        assertEquals(2, session.getTotalExerciseCount());
    }    
}

