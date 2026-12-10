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

/**
 * Tests standalone exercise skipping and telemetry termination.
 *
 * @author gabrielladardia
 */
class ExerciseSessionSkipTest {

    private final ExerciseSessionService service = new ExerciseSessionService();

    private RehabilitationExercise createExercise() {
        return new RehabilitationExercise("Squat", "Leg", 30, null, IntensityLevel.HIGH, 130);
    }

    @Test
    void testSkipRunningExercise() {

        ExerciseSession session = service.startExercise(createExercise(), ClinicalProfileType.ATHLETIC);

        service.advanceSession(5);

        TelemetrySample beforeSkip = service.getCurrentTelemetry();

        service.skipExercise();

        assertEquals(SessionState.SKIPPED, session.getState());
        assertEquals(5, session.getElapsedSeconds());
        assertFalse(session.isCompleted());
        assertFalse(service.hasActiveSession());
        assertFalse(service.isTelemetryActive());
        assertSame(beforeSkip, service.getCurrentTelemetry());

        assertThrows(IllegalStateException.class, () -> service.advanceSession(1));
    }

    @Test
    void testCannotSkipBeforeStart() {

        assertThrows(IllegalStateException.class, () -> service.skipExercise());
    }

    @Test
    void testCannotSkipPausedExercise() {

        ExerciseSession session = service.startExercise(createExercise(), ClinicalProfileType.ATHLETIC);

        service.pauseSession();

        assertThrows(IllegalStateException.class, () -> service.skipExercise());
        assertEquals(SessionState.PAUSED, session.getState());
        assertTrue(service.isTelemetryActive());
    }

    @Test
    void testCannotSkipCompletedExercise() {

        ExerciseSession session = service.startExercise(createExercise(), ClinicalProfileType.ATHLETIC);

        service.advanceSession(30);

        assertThrows(IllegalStateException.class, () -> service.skipExercise());
        assertEquals(SessionState.COMPLETED, session.getState());
    }

    @Test
    void testStartNewExerciseAfterSkip() {

        ExerciseSession first = service.startExercise(createExercise(), ClinicalProfileType.ATHLETIC);

        service.advanceSession(5);
        service.skipExercise();

        ExerciseSession second = service.startExercise(createExercise(), ClinicalProfileType.ATHLETIC);

        assertNotSame(first, second);
        assertEquals(SessionState.SKIPPED, first.getState());
        assertEquals(SessionState.RUNNING, second.getState());
        assertEquals(0, second.getElapsedSeconds());
        assertEquals(0, service.getCurrentTelemetry().getElapsedSeconds());
        assertTrue(service.isTelemetryActive());
    }

    @Test
    void testStartProtocolAfterSingleExerciseSkip() {

        RehabilitationExercise exercise = createExercise();

        service.startExercise(exercise, ClinicalProfileType.ATHLETIC);
        service.advanceSession(5);
        service.skipExercise();

        TherapyProtocol protocol = new TherapyProtocol("Test Protocol", ClinicalProfileType.ATHLETIC);

        protocol.addExercise(new ProtocolExercise(exercise));

        ProtocolSessionService protocolService = new ProtocolSessionService(service);
        ProtocolSession session = protocolService.startProtocol(protocol);

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals("Squat", session.getCurrentExercise().getName());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(0, session.getSkippedExerciseCount());
        assertEquals(1, session.getTotalExerciseCount());
        assertEquals(0, service.getCurrentSession().getElapsedSeconds());
    }

    @Test
    void testCannotUseStandaloneSkipDuringProtocol() {

        ExerciseSession session = service.startProtocolExercise(createExercise(), ClinicalProfileType.ATHLETIC);

        assertThrows(IllegalStateException.class, () -> service.skipExercise());
        assertEquals(SessionState.RUNNING, session.getState());
        assertTrue(service.isTelemetryActive());
    }
}