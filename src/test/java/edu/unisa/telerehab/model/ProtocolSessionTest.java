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
    
    //Helper method to create an exercise for insertion tests
    private RehabilitationExercise createExerciseToAdd() {
        return new RehabilitationExercise("Walking", "Leg", 60, null,IntensityLevel.LOW, 110);
    }
    
    //Checks the initial state and progress of the session
    @Test
    void testInitialSessionState() {
        ProtocolSession session = new ProtocolSession(
                createMultiExerciseProtocol()
        );

        assertEquals(SessionState.IDLE, session.getState());
        assertEquals(-1, session.getCurrentExerciseIndex());
        assertNull(session.getCurrentExercise());
        assertEquals(ClinicalProfileType.CARDIAC_REHAB,session.getTargetPatientProfile());

        assertEquals(2, session.getExercises().size());
        assertEquals(2, session.getTotalExerciseCount());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(2, session.getRemainingExerciseCount());
        assertEquals(2, session.getUpcomingExercises().size());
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
    
    //Checks session state and progress after starting
    @Test
    void testStartSession() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertSame(session.getExercises().get(0),session.getCurrentExercise());

        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(2, session.getRemainingExerciseCount());
        assertEquals(1, session.getUpcomingExercises().size());
    }
    

    //Checks that an already running session cannot be started again
    @Test
    void testStartAlreadyRunningSession() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();

        assertThrows(IllegalStateException.class,() -> session.start());
    }
    
    //Checks that pausing preserves the current exercise and protocol progress
    @Test
    void testPauseSession() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();

        ProtocolExercise current = session.getCurrentExercise();

        session.pause();

        assertEquals(SessionState.PAUSED, session.getState());
        assertSame(current, session.getCurrentExercise());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
    }
    
    //Checks that a session cannot be paused before starting
    @Test
    void testPauseBeforeStart() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        assertThrows(IllegalStateException.class, () -> session.pause());

        assertEquals(SessionState.IDLE, session.getState());
    }    

    //Checks that an already paused session cannot be paused again
    @Test
    void testPauseAlreadyPausedSession() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();
        session.pause();

        assertThrows(IllegalStateException.class, () -> session.pause());

        assertEquals(SessionState.PAUSED, session.getState());
    }
    
    //Checks that a completed session cannot be paused
    @Test
    void testPauseAfterCompletion() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class, () -> session.pause());

        assertEquals(SessionState.COMPLETED, session.getState());
    }
    
    //Checks that a paused protocol cannot advance
    @Test
    void testAdvanceWhilePaused() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.pause();

        assertThrows(IllegalStateException.class, () -> session.completeCurrentExercise());

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(0, session.getCompletedExerciseCount());
    }    

    //Checks that resuming preserves the current exercise and protocol progress
    @Test
    void testResumeSession() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();
        session.pause();

        ProtocolExercise current = session.getCurrentExercise();

        session.resume();

        assertEquals(SessionState.RUNNING, session.getState());
        assertSame(current, session.getCurrentExercise());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
    }

    //Checks that a session cannot be resumed before starting
    @Test
    void testResumeBeforeStart() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        assertThrows(IllegalStateException.class, () -> session.resume());

        assertEquals(SessionState.IDLE, session.getState());
    }

    //Checks that a running session cannot be resumed
    @Test
    void testResumeWhileRunning() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();

        assertThrows(IllegalStateException.class, () -> session.resume());

        assertEquals(SessionState.RUNNING, session.getState());
    }

    //Checks that a completed session cannot be resumed
    @Test
    void testResumeAfterCompletion() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class, () -> session.resume());

        assertEquals(SessionState.COMPLETED, session.getState());
    }

    //Checks that protocol execution can advance after resuming
    @Test
    void testAdvanceAfterResume() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.pause();
        session.resume();
        session.completeCurrentExercise();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
    }

    //Checks that stopping a running protocol preserves its progress
    @Test
    void testStopWhileRunning() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();

        ProtocolExercise current = session.getCurrentExercise();

        session.stop();

        assertEquals(SessionState.STOPPED, session.getState());
        assertSame(current, session.getCurrentExercise());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
    }

    //Checks that a paused protocol can be stopped
    @Test
    void testStopWhilePaused() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.pause();
        session.stop();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(0, session.getCompletedExerciseCount());
    }

    //Checks that a session cannot be stopped before starting
    @Test
    void testStopBeforeStart() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        assertThrows(IllegalStateException.class, () -> session.stop());

        assertEquals(SessionState.IDLE, session.getState());
    }

    //Checks that a completed session cannot be stopped
    @Test
    void testStopAfterCompletion() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        session.start();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class, () -> session.stop());

        assertEquals(SessionState.COMPLETED, session.getState());
    }

    //Checks that a stopped protocol cannot continue its execution
    @Test
    void testStoppedSessionCannotContinue() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.stop();

        assertThrows(IllegalStateException.class, () -> session.start());
        assertThrows(IllegalStateException.class, () -> session.pause());
        assertThrows(IllegalStateException.class, () -> session.resume());
        assertThrows(IllegalStateException.class, () -> session.stop());
        assertThrows(IllegalStateException.class, () -> session.completeCurrentExercise());

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(0, session.getCompletedExerciseCount());
    }

    //Checks exercise transition and progress update
    @Test
    void testAutomaticExerciseTransition() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();

        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(SessionState.RUNNING, session.getState());
        assertSame(session.getExercises().get(1),session.getCurrentExercise());

        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
        assertTrue(session.getUpcomingExercises().isEmpty());
    }
    
    //Checks protocol completion and final progress
    @Test
    void testProtocolCompletion() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.completeCurrentExercise();
        session.completeCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(2, session.getCurrentExerciseIndex());
        assertNull(session.getCurrentExercise());

        assertEquals(2, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(0, session.getRemainingExerciseCount());
        assertTrue(session.getUpcomingExercises().isEmpty());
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
     
    //Checks that the upcoming exercise list is protected
    @Test
    void testUpcomingExercisesEncapsulation() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());

        session.start();
        session.getUpcomingExercises().clear();

        assertEquals(1, session.getUpcomingExercises().size());
        assertEquals(2, session.getTotalExerciseCount());
    }    
    
    //Checks default insertion and original protocol independence
    @Test
    void testAddUpcomingExerciseAtEnd() {
        TherapyProtocol protocol = createMultiExerciseProtocol();
        ProtocolSession session = new ProtocolSession(protocol);

        session.start();
        session.addUpcomingExercise(createExerciseToAdd());

        assertEquals(3, session.getTotalExerciseCount());
        assertEquals("Walking", session.getExercises().get(2).getName());
        assertEquals(2, protocol.getExercises().size());
    }

    //Checks insertion at a specific upcoming position
    @Test
    void testAddUpcomingExerciseAtPosition() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());
        session.start();

        session.addUpcomingExercise(createExerciseToAdd(), 1);

        assertEquals(3, session.getTotalExerciseCount());
        assertEquals("Knee Extension", session.getCurrentExercise().getName());
        assertEquals("Walking", session.getExercises().get(1).getName());
        assertEquals("Squat", session.getExercises().get(2).getName());
    }    
    
    //Checks that invalid insertion positions are rejected
    @Test
    void testInvalidInsertionPositions() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());
        session.start();
        session.completeCurrentExercise();

        RehabilitationExercise exercise = createExerciseToAdd();

        assertThrows(IllegalArgumentException.class, () -> session.addUpcomingExercise(exercise, 0));

        assertThrows(IllegalArgumentException.class, () -> session.addUpcomingExercise(exercise, 1));

        assertThrows(IllegalArgumentException.class, () -> session.addUpcomingExercise(exercise, 3));

        assertEquals(2, session.getTotalExerciseCount());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
    }
    
    
    //Checks that insertion preserves progress and execution order
    @Test
    void testProgressPreservationAfterInsertion() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());
        session.start();
        session.completeCurrentExercise();

        ProtocolExercise current = session.getCurrentExercise();

        session.addUpcomingExercise(createExerciseToAdd());

        assertSame(current, session.getCurrentExercise());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(SessionState.RUNNING, session.getState());

        session.completeCurrentExercise();

        assertEquals("Walking", session.getCurrentExercise().getName());
    }  
    
    //Checks that a null exercise cannot be added
    @Test
    void testAddInvalidExercise() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());
        session.start();

        assertThrows(IllegalArgumentException.class,() -> session.addUpcomingExercise(null));
        assertEquals(2, session.getTotalExerciseCount());
        
    }   
    
    //Checks that each insertion creates an independent instance
    @Test
    void testIndependentAddedExerciseInstances() {
        ProtocolSession session = new ProtocolSession(createMultiExerciseProtocol());
        session.start();

        RehabilitationExercise exercise = createExerciseToAdd();

        session.addUpcomingExercise(exercise);
        session.addUpcomingExercise(exercise);

        assertNotSame(session.getExercises().get(2),session.getExercises().get(3));
        
    }
    
    //Checks that insertion is allowed only while running
    @Test
    void testAddExerciseWhenNotRunning() {
        ProtocolSession session = new ProtocolSession(createValidProtocol());

        assertThrows(IllegalStateException.class, () -> session.addUpcomingExercise(createExerciseToAdd()));

        session.start();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class, () -> session.addUpcomingExercise(createExerciseToAdd()));
        assertEquals(1, session.getTotalExerciseCount());
        
    }    
}

