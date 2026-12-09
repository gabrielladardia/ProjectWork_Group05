/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

import edu.unisa.medsim.ClinicalProfileType;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the skip functionality during protocol execution.
 *
 * @author gabrielladardia
 */
class ProtocolSessionSkipTest {

    //Helper method to create a protocol with two exercises
    private TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Cardiac Rehabilitation",
                ClinicalProfileType.CARDIAC_REHAB);

        RehabilitationExercise firstExercise =
                new RehabilitationExercise(
                        "Knee Extension", "Knee",
                        30, null, IntensityLevel.MEDIUM, 120);

        RehabilitationExercise secondExercise =
                new RehabilitationExercise(
                        "Squat", "Leg",
                        40, null, IntensityLevel.MEDIUM, 130);

        protocol.addExercise(
                new ProtocolExercise(firstExercise));

        protocol.addExercise(
                new ProtocolExercise(secondExercise));

        return protocol;
    }

    //Checks that skipping advances to the next exercise
    @Test
    void testSkipCurrentExercise() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        session.start();
        session.skipCurrentExercise();

        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals("Squat",
                session.getCurrentExercise().getName());

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(1, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
        assertEquals(2, session.getTotalExerciseCount());
    }

    //Checks completion when the last exercise is skipped
    @Test
    void testSkipLastExercise() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        session.start();
        session.completeCurrentExercise();
        session.skipCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertNull(session.getCurrentExercise());

        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(1, session.getSkippedExerciseCount());
        assertEquals(0, session.getRemainingExerciseCount());
    }

    //Checks that all exercises can be skipped
    @Test
    void testSkipAllExercises() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        session.start();
        session.skipCurrentExercise();
        session.skipCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(2, session.getSkippedExerciseCount());
        assertEquals(0, session.getRemainingExerciseCount());
    }

    //Checks that skipping is not allowed before starting
    @Test
    void testSkipBeforeStart() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        assertThrows(IllegalStateException.class,
                () -> session.skipCurrentExercise());

        assertEquals(SessionState.IDLE, session.getState());
        assertEquals(-1, session.getCurrentExerciseIndex());
        assertEquals(0, session.getSkippedExerciseCount());
    }

    //Checks that skipping is not allowed while paused
    @Test
    void testSkipWhilePaused() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        session.start();
        session.pause();

        assertThrows(IllegalStateException.class,
                () -> session.skipCurrentExercise());

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(0, session.getSkippedExerciseCount());
    }

    //Checks that a stopped session cannot skip exercises
    @Test
    void testSkipAfterStop() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        session.start();
        session.stop();

        assertThrows(IllegalStateException.class,
                () -> session.skipCurrentExercise());

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(0, session.getSkippedExerciseCount());
    }

    //Checks that a completed protocol cannot advance further
    @Test
    void testSkipAfterCompletion() {

        ProtocolSession session =
                new ProtocolSession(createProtocol());

        session.start();
        session.completeCurrentExercise();
        session.completeCurrentExercise();

        assertThrows(IllegalStateException.class,
                () -> session.skipCurrentExercise());

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(2, session.getCurrentExerciseIndex());
        assertEquals(0, session.getSkippedExerciseCount());
    }
}