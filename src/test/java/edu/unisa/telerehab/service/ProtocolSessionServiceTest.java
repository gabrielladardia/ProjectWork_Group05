/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import edu.unisa.medsim.TelemetrySample;
import java.util.List;

/**
 * Tests the integration of protocol and exercise executionxs
 * @author alisiaromano
 */
public class ProtocolSessionServiceTest {

    private final ExerciseSessionService exerciseService =
        new ExerciseSessionService(
                ExerciseSessionService.DEFAULT_SEED,
                (sample, exercise) -> List.of());

    private final ProtocolSessionService service = new ProtocolSessionService(exerciseService);

    //Helper method to create a protocol with two exercises
    private TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation",ClinicalProfileType.CARDIAC_REHAB);

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Knee Extension", "Knee",30, null, IntensityLevel.MEDIUM, 120)));

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Squat", "Leg",40, null, IntensityLevel.MEDIUM, 130)));

        return protocol;
    }

    @Test
    void testStartProtocol() {

        ProtocolSession session = service.startProtocol(createProtocol());
        ExerciseSession exercise = exerciseService.getCurrentSession();

        assertSame(session, service.getCurrentSession());
        assertTrue(service.hasActiveSession());
        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(SessionState.RUNNING, exercise.getState());
        assertEquals("Knee Extension", exercise.getExercise().getName());
        assertEquals(session.getTargetPatientProfile(),exercise.getPatientProfile());
    }

    @Test
    void testCannotStartAnotherProtocol() {

        ProtocolSession session = service.startProtocol(createProtocol());
        
        assertThrows(IllegalStateException.class, () -> service.startProtocol(createProtocol()));
        assertSame(session, service.getCurrentSession());
    }

    @Test
    void testCannotStartProtocolDuringSingleExercise() {

        RehabilitationExercise exercise = new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110);

        ExerciseSession singleSession = exerciseService.startExercise(exercise, ClinicalProfileType.CARDIAC_REHAB);

        assertThrows(IllegalStateException.class, () -> service.startProtocol(createProtocol()));
        assertSame(singleSession, exerciseService.getCurrentSession());
        assertNull(service.getCurrentSession());
    }

    @Test
    void testAutomaticExerciseTransition() {

        ProtocolSession session = service.startProtocol(createProtocol());
        ExerciseSession first = exerciseService.getCurrentSession();

        //Complete the first exercise
        service.advanceSession(30);

        ExerciseSession second = exerciseService.getCurrentSession();

        assertTrue(first.isCompleted());
        assertNotSame(first, second);
        assertEquals("Squat", second.getExercise().getName());
        assertEquals(SessionState.RUNNING, second.getState());
        assertEquals(1, session.getCurrentExerciseIndex());
        assertEquals(1, session.getCompletedExerciseCount());

        //Verify telemetry continuity between exercises
        TelemetrySample lastSample = first.getLatestTelemetry();
        TelemetrySample nextSample = second.getLatestTelemetry();

        assertTrue(exerciseService.isTelemetryActive());
        assertEquals(30, nextSample.getElapsedSeconds());
        assertEquals(lastSample.getHeartRateBpm(), nextSample.getHeartRateBpm(), 1e-9);
        assertEquals(lastSample.getSpo2Percentage(), nextSample.getSpo2Percentage(), 1e-9);
        assertEquals(lastSample.getFatigueIndex(), nextSample.getFatigueIndex(), 1e-9);

    }
    
    @Test
    void testProtocolCompletion() {

        ProtocolSession session = service.startProtocol(createProtocol());

        service.advanceSession(30);
        service.advanceSession(40);

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(2, session.getCompletedExerciseCount());
        assertFalse(service.hasActiveSession());
        assertFalse(exerciseService.hasActiveSession());

        //Verify telemetry termination at protocol completion
        assertFalse(exerciseService.isTelemetryActive());
        assertEquals(70, exerciseService.getCurrentTelemetry().getElapsedSeconds());
    }

    @Test
    void testExecutionAfterUpcomingExerciseAddition() {

        TherapyProtocol protocol = createProtocol();
        ProtocolSession session = service.startProtocol(protocol);

        RehabilitationExercise exercise = new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110);

        //Insert the exercise immediately after the current one
        service.addUpcomingExercise(exercise, 1);

        service.advanceSession(30);

        assertEquals("Walking", exerciseService.getCurrentSession().getExercise().getName());

        service.advanceSession(60);

        assertEquals("Squat", exerciseService.getCurrentSession().getExercise().getName());

        service.advanceSession(40);

        assertEquals(SessionState.COMPLETED, session.getState());
        assertEquals(3, session.getCompletedExerciseCount());
        assertEquals(2, protocol.getExercises().size());
    }
    
    // ---------- Pause ----------

    //Checks that pausing a protocol preserves exercise progress and telemetry
    @Test
    void testPauseProtocol() {

        ProtocolSession session = service.startProtocol(createProtocol());
        ExerciseSession exercise = exerciseService.getCurrentSession();

        service.advanceSession(10);
        TelemetrySample lastSample = exerciseService.getCurrentTelemetry();

        service.pauseSession();

        assertEquals(SessionState.PAUSED, session.getState());
        assertEquals(SessionState.PAUSED, exercise.getState());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(0, session.getCompletedExerciseCount());
        assertEquals(10, exercise.getElapsedSeconds());
        assertTrue(exerciseService.isTelemetryActive());

        assertThrows(IllegalStateException.class,
                () -> service.advanceSession(1));

        assertSame(lastSample, exerciseService.getCurrentTelemetry());
        assertEquals(10, exercise.getElapsedSeconds());
    }
    
    // ---------- Resume ----------

    //Checks that resuming a protocol restores synchronized execution
    @Test
    void testResumeProtocol() {

        ProtocolSession session = service.startProtocol(createProtocol());
        ExerciseSession exercise = exerciseService.getCurrentSession();

        service.advanceSession(10);
        service.pauseSession();

        TelemetrySample lastSample = exerciseService.getCurrentTelemetry();

        service.resumeSession();

        assertEquals(SessionState.RUNNING, session.getState());
        assertEquals(SessionState.RUNNING, exercise.getState());
        assertSame(exercise, exerciseService.getCurrentSession());
        assertEquals(0, session.getCurrentExerciseIndex());
        assertEquals(10, exercise.getElapsedSeconds());
        assertSame(lastSample, exerciseService.getCurrentTelemetry());

        service.advanceSession(5);

        assertEquals(15, exercise.getElapsedSeconds());
        assertEquals(15, exerciseService.getCurrentTelemetry().getElapsedSeconds());
    }

    // ---------- Stop ----------

    //Checks that stopping a protocol terminates execution and telemetry
    @Test
    void testStopProtocol() {

        ProtocolSession session = service.startProtocol(createProtocol());
        ExerciseSession exercise = exerciseService.getCurrentSession();

        service.advanceSession(10);
        service.stopSession();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(SessionState.STOPPED, exercise.getState());
        assertFalse(service.hasActiveSession());
        assertFalse(exerciseService.hasActiveSession());
        assertFalse(exerciseService.isTelemetryActive());

        assertThrows(IllegalStateException.class,
                () -> service.advanceSession(30));

        assertEquals(0, session.getCurrentExerciseIndex());
        assertSame(exercise, exerciseService.getCurrentSession());
    }

    //Checks that a paused protocol can be stopped
    @Test
    void testStopPausedProtocol() {

        ProtocolSession session = service.startProtocol(createProtocol());
        ExerciseSession exercise = exerciseService.getCurrentSession();

        service.pauseSession();
        service.stopSession();

        assertEquals(SessionState.STOPPED, session.getState());
        assertEquals(SessionState.STOPPED, exercise.getState());
        assertFalse(exerciseService.isTelemetryActive());
    }

    /**
     * Verifies that an exercise cannot be added
     * when no protocol session has started.
     */
    @Test
    void testCannotAddUpcomingExerciseWithoutSession() {

        RehabilitationExercise exercise = new RehabilitationExercise(
                "Walking", "Leg", 60, null, IntensityLevel.LOW, 110);

        assertThrows(IllegalStateException.class, () -> service.addUpcomingExercise(exercise, 1));
    }

    /**
     * Verifies that an exercise cannot be added
     * while the protocol is paused.
     */
    @Test
    void testCannotAddUpcomingExerciseWhilePaused() {

        ProtocolSession session = service.startProtocol(createProtocol());

        RehabilitationExercise exercise = new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110);

        service.pauseSession();

        assertThrows(IllegalStateException.class, () -> service.addUpcomingExercise(exercise, 1));

        assertEquals(2, session.getTotalExerciseCount());
    }    

}