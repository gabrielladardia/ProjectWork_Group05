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
 * Tests protocol exercise skipping and telemetry continuity
 * during protocol execution.
 *
 * @author gabrielladardia
 */
class ProtocolSessionSkipServiceTest {

    private final ExerciseSessionService exerciseService =
        new ExerciseSessionService(
                ExerciseSessionService.DEFAULT_SEED,
                (sample, exercise) -> List.of());

    private final ProtocolSessionService protocolService =
            new ProtocolSessionService(exerciseService);

    //Helper method to create a protocol with two exercises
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

        return protocol;
    }

    //Verifies that skipping interrupts the current exercise
    //and starts the next one
    @Test
    void testSkipStartsNextExercise() {

        ProtocolSession session =
                protocolService.startProtocol(createProtocol());

        protocolService.advanceSession(5);

        ExerciseSession first =
                exerciseService.getCurrentSession();

        protocolService.skipCurrentExercise();

        ExerciseSession second =
                exerciseService.getCurrentSession();

        assertEquals(SessionState.STOPPED, first.getState());
        assertEquals(5, first.getElapsedSeconds());
        assertFalse(first.isCompleted());

        assertNotSame(first, second);
        assertEquals("Squat", second.getExercise().getName());
        assertEquals(SessionState.RUNNING, second.getState());
        assertEquals(0, second.getElapsedSeconds());

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(1, session.getSkippedExerciseCount());
        assertEquals(1, session.getRemainingExerciseCount());
    }

    //Verifies that skipping does not reset physiological telemetry
    @Test
    void testTelemetryContinuityAfterSkip() {

        protocolService.startProtocol(createProtocol());
        protocolService.advanceSession(5);

        TelemetrySample beforeSkip =
                exerciseService.getCurrentTelemetry();

        protocolService.skipCurrentExercise();

        TelemetrySample afterSkip =
                exerciseService.getCurrentTelemetry();

        assertTrue(exerciseService.isTelemetryActive());

        assertEquals(beforeSkip.getElapsedSeconds(),
                afterSkip.getElapsedSeconds());

        assertEquals(beforeSkip.getHeartRateBpm(),
                afterSkip.getHeartRateBpm(), 1e-9);

        assertEquals(beforeSkip.getSpo2Percentage(),
                afterSkip.getSpo2Percentage(), 1e-9);

        assertEquals(beforeSkip.getFatigueIndex(),
                afterSkip.getFatigueIndex(), 1e-9);

        assertEquals(beforeSkip.getPainScore(),
                afterSkip.getPainScore());

        protocolService.advanceSession(1);

        assertEquals(6, exerciseService.getCurrentTelemetry()
                .getElapsedSeconds());

        assertEquals(1, exerciseService.getCurrentSession()
                .getElapsedSeconds());
    }

    //Verifies protocol completion and telemetry termination
    //when the last exercise is skipped
    @Test
    void testSkipLastExerciseTerminatesTelemetry() {

        ProtocolSession session =
                protocolService.startProtocol(createProtocol());

        protocolService.advanceSession(30);
        protocolService.advanceSession(4);

        protocolService.skipCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertNull(session.getCurrentExercise());

        assertEquals(1, session.getCompletedExerciseCount());
        assertEquals(1, session.getSkippedExerciseCount());
        assertEquals(0, session.getRemainingExerciseCount());

        assertFalse(protocolService.hasActiveSession());
        assertFalse(exerciseService.hasActiveSession());
        assertFalse(exerciseService.isTelemetryActive());

        assertEquals(34, exerciseService.getCurrentTelemetry()
                .getElapsedSeconds());

        assertThrows(IllegalStateException.class,
                () -> protocolService.advanceSession(1));
    }

    //Verifies that all exercises can be skipped
    //without being counted as completed
    @Test
    void testSkipAllExercises() {

        ProtocolSession session =
                protocolService.startProtocol(createProtocol());

        protocolService.skipCurrentExercise();
        protocolService.skipCurrentExercise();

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(2, session.getSkippedExerciseCount());
        assertEquals(0, session.getRemainingExerciseCount());

        assertFalse(exerciseService.hasActiveSession());
        assertFalse(exerciseService.isTelemetryActive());
    }

    //Verifies that skipping is rejected without a running protocol
    @Test
    void testSkipWithoutRunningProtocol() {

        assertThrows(IllegalStateException.class,
                () -> protocolService.skipCurrentExercise());

        assertFalse(exerciseService.hasActiveSession());
        assertFalse(exerciseService.isTelemetryActive());
    }

    //Verifies that a completed protocol cannot skip again
    @Test
    void testSkipAfterProtocolCompletion() {

        ProtocolSession session =
                protocolService.startProtocol(createProtocol());

        protocolService.advanceSession(30);
        protocolService.advanceSession(40);

        assertThrows(IllegalStateException.class,
                () -> protocolService.skipCurrentExercise());

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(2, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());

        assertFalse(exerciseService.isTelemetryActive());
    }
}
