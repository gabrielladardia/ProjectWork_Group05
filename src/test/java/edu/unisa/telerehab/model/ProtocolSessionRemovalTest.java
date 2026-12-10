/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the removal of upcoming exercises during protocol execution.
 *
 * @author gabrielladardia
 */
class ProtocolSessionRemovalTest {

    //Helper method to create a protocol with three exercises
    private TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Cardiac Rehabilitation",
                ClinicalProfileType.CARDIAC_REHAB);

        protocol.addExercise(new ProtocolExercise(
                new RehabilitationExercise(
                        "Knee Extension", "Knee",
                        30, null, IntensityLevel.MEDIUM, 120)));

        protocol.addExercise(new ProtocolExercise(
                new RehabilitationExercise(
                        "Squat", "Leg",
                        40, null, IntensityLevel.HIGH, 130)));

        protocol.addExercise(new ProtocolExercise(
                new RehabilitationExercise(
                        "Walking", "Leg",
                        60, null, IntensityLevel.LOW, 110)));

        return protocol;
    }

    //Verifies the removal of an upcoming exercise
    @Test
    void testRemoveUpcomingExercise() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();

        session.removeUpcomingExercise(1);

        assertEquals(2, session.getTotalExerciseCount());
        assertEquals(1, session.getUpcomingExercises().size());

        assertEquals("Walking", session.getUpcomingExercises().get(0).getName());

        assertEquals(SessionState.RUNNING, session.getState());
    }

    //Verifies that removal preserves execution progress
    @Test
    void testRemovalPreservesProgress() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();
        session.completeCurrentExercise();

        ProtocolExercise currentExercise = session.getCurrentExercise();

        session.removeUpcomingExercise(2);

        assertSame(currentExercise, session.getCurrentExercise());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());

        assertEquals(SessionState.RUNNING, session.getState());
    }

    //Prevents removal of the current exercise
    @Test
    void testCannotRemoveCurrentExercise() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();

        assertThrows(IllegalArgumentException.class,
                () -> session.removeUpcomingExercise(0));

        assertEquals(3, session.getTotalExerciseCount());
    }

    //Prevents removal of a completed exercise
    @Test
    void testCannotRemoveCompletedExercise() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();
        session.completeCurrentExercise();

        assertThrows(IllegalArgumentException.class,
                () -> session.removeUpcomingExercise(0));

        assertEquals(3, session.getTotalExerciseCount());
        assertEquals(1, session.getCompletedExerciseCount());
    }

    //Prevents removal using an invalid position
    @Test
    void testInvalidRemovalPosition() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();

        assertThrows(IllegalArgumentException.class,
                () -> session.removeUpcomingExercise(-1));

        assertThrows(IllegalArgumentException.class,
                () -> session.removeUpcomingExercise(3));

        assertEquals(3, session.getTotalExerciseCount());
    }

    //Verifies that removal does not change the original protocol
    @Test
    void testOriginalProtocolRemainsUnchanged() {

        TherapyProtocol protocol = createProtocol();

        ProtocolSession session = new ProtocolSession(protocol);

        session.start();
        session.removeUpcomingExercise(1);

        assertEquals(3, protocol.getExercises().size());
        assertEquals(2, session.getTotalExerciseCount());

        assertEquals("Squat",
                protocol.getExercises().get(1).getName());
    }

    //Verifies that all upcoming exercises can be removed
    @Test
    void testRemoveAllUpcomingExercises() {

        ProtocolSession session
                = new ProtocolSession(createProtocol());

        session.start();

        session.removeUpcomingExercise(2);
        session.removeUpcomingExercise(1);

        assertTrue(session.getUpcomingExercises().isEmpty());
        assertEquals(1, session.getTotalExerciseCount());
        assertEquals(SessionState.RUNNING, session.getState());

        session.completeCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
    }

    //Prevents removal before starting the protocol
    @Test
    void testCannotRemoveBeforeStart() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        assertThrows(IllegalStateException.class,
                () -> session.removeUpcomingExercise(1));
    }

    //Prevents removal after stopping the protocol
    @Test
    void testCannotRemoveAfterStop() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();
        session.stop();

        assertThrows(IllegalStateException.class,
                () -> session.removeUpcomingExercise(1));
    }

    //Prevents removal after protocol completion
    @Test
    void testCannotRemoveAfterCompletion() {

        ProtocolSession session = new ProtocolSession(createProtocol());

        session.start();

        session.completeCurrentExercise();
        session.completeCurrentExercise();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class,
                () -> session.removeUpcomingExercise(1));
    }
}
