/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.List;

/**
 * Tests upcoming exercise removal during protocol execution.
 *
 * @author gabrielladardia
 */
class ProtocolSessionRemovalServiceTest {

    private final ExerciseSessionService exerciseService =
        new ExerciseSessionService(
                ExerciseSessionService.DEFAULT_SEED,
                (sample, exercise) -> List.of());
    private final ProtocolSessionService protocolService = new ProtocolSessionService(exerciseService);

    //Helper method to create a protocol with three exercises
    private TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Squat", "Leg", 40, null, IntensityLevel.HIGH, 130)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110)));

        return protocol;
    }

    //Verifies that a removed exercise is not executed
    @Test
    void testExecutionAfterRemoval() {

        TherapyProtocol protocol = createProtocol();
        ProtocolSession session = protocolService.startProtocol(protocol);

        protocolService.removeUpcomingExercise(1);
        protocolService.advanceSession(30);

        assertEquals("Walking", exerciseService.getCurrentSession().getExercise().getName());
        assertEquals(2, session.getTotalExerciseCount());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());

        protocolService.advanceSession(60);

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(2, session.getCompletedExerciseCount());
        assertFalse(exerciseService.isTelemetryActive());
        assertEquals(3, protocol.getExercises().size());
    }

    //Verifies that removal preserves the current exercise and telemetry
    @Test
    void testRemovalPreservesCurrentExecution() {

        ProtocolSession session = protocolService.startProtocol(createProtocol());
        protocolService.advanceSession(5);

        ExerciseSession currentExercise = exerciseService.getCurrentSession();
        TelemetrySample beforeRemoval = exerciseService.getCurrentTelemetry();

        protocolService.removeUpcomingExercise(1);

        TelemetrySample afterRemoval = exerciseService.getCurrentTelemetry();

        assertSame(currentExercise, exerciseService.getCurrentSession());
        assertSame(beforeRemoval, afterRemoval);
        assertEquals(5, currentExercise.getElapsedSeconds());
        assertEquals(SessionState.RUNNING, session.getState());
        assertTrue(exerciseService.isTelemetryActive());

        protocolService.advanceSession(1);

        assertEquals(6, currentExercise.getElapsedSeconds());
        assertEquals(6, exerciseService.getCurrentTelemetry().getElapsedSeconds());
    }

    //Verifies completion after removing all upcoming exercises
    @Test
    void testRemoveAllUpcomingExercises() {

        ProtocolSession session = protocolService.startProtocol(createProtocol());

        protocolService.removeUpcomingExercise(2);
        protocolService.removeUpcomingExercise(1);

        assertEquals(1, session.getTotalExerciseCount());
        assertTrue(exerciseService.isTelemetryActive());
        assertEquals(SessionState.RUNNING, session.getState());

        protocolService.advanceSession(30);

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertFalse(exerciseService.isTelemetryActive());
    }

    //Prevents removal without a running protocol
    @Test
    void testRemovalWithoutRunningProtocol() {

        assertThrows(IllegalStateException.class, () -> protocolService.removeUpcomingExercise(1));
    }

    //Prevents removal of the current exercise
    @Test
    void testCannotRemoveCurrentExercise() {

        ProtocolSession session = protocolService.startProtocol(createProtocol());

        assertThrows(IllegalArgumentException.class, () -> protocolService.removeUpcomingExercise(0));

        assertEquals(3, session.getTotalExerciseCount());
        assertTrue(exerciseService.isTelemetryActive());
    }
}
