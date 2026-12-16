package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ExerciseSessionService;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the continuity of the telemetry simulation across the exercises
 * of a therapy protocol (support for US1.18).
 */
class ProtocolTelemetryContinuityTest {

    private static final ClinicalProfileType PROFILE = ClinicalProfileType.HYPERTENSIVE;
    private static final int FIRST_DURATION = 20;
    private static final int SECOND_DURATION = 10;
    private static final double DELTA = 1e-9;

    private final ExerciseSessionService service = new ExerciseSessionService();

    private final RehabilitationExercise warmUp = new RehabilitationExercise(
            "Warm-up Bike", "Cardio", FIRST_DURATION, null, IntensityLevel.MEDIUM, 170);
    private final RehabilitationExercise mainSet = new RehabilitationExercise(
            "Main Bike", "Cardio", SECOND_DURATION, null, IntensityLevel.HIGH, 170);

    private TelemetrySample advanceSeconds(int seconds) {
        TelemetrySample last = null;
        for (int t = 0; t < seconds; t++) {
            last = service.advanceSession(1);
        }
        return last;
    }

    @Test
    void testFirstProtocolExerciseStartsSimulation() {
        service.startProtocolExercise(warmUp, PROFILE);

        assertTrue(service.isTelemetryActive());
        assertEquals(0, service.getCurrentTelemetry().getElapsedSeconds());
        assertEquals(80.0, service.getCurrentTelemetry().getHeartRateBpm(), DELTA);
    }

    @Test
    void testSimulationStaysActiveAfterProtocolExerciseCompletion() {
        ExerciseSession first = service.startProtocolExercise(warmUp, PROFILE);

        advanceSeconds(FIRST_DURATION);

        assertTrue(first.isCompleted());
        assertFalse(service.hasActiveSession());
        assertTrue(service.isTelemetryActive(), "The simulation must continue with the next exercise");
    }

    @Test
    void testNextExerciseContinuesFromPreviousTelemetry() {
        service.startProtocolExercise(warmUp, PROFILE);
        TelemetrySample endOfFirst = advanceSeconds(FIRST_DURATION);

        ExerciseSession second = service.startProtocolExercise(mainSet, PROFILE);
        TelemetrySample startOfSecond = second.getLatestTelemetry();

        // No reinitialization: the second exercise starts from the last values of the first one
        assertEquals(endOfFirst.getElapsedSeconds(), startOfSecond.getElapsedSeconds());
        assertEquals(endOfFirst.getHeartRateBpm(), startOfSecond.getHeartRateBpm(), DELTA);
        assertEquals(endOfFirst.getSpo2Percentage(), startOfSecond.getSpo2Percentage(), DELTA);
        assertEquals(endOfFirst.getFatigueIndex(), startOfSecond.getFatigueIndex(), DELTA);
        assertEquals(0, second.getElapsedSeconds(), "Exercise progress restarts for each exercise");
        assertEquals(FIRST_DURATION, startOfSecond.getElapsedSeconds());
        assertTrue(startOfSecond.getFatigueIndex() > 0.0, "Fatigue is carried over");

        TelemetrySample next = service.advanceSession(1);
        assertEquals(FIRST_DURATION + 1, next.getElapsedSeconds(), "Telemetry time is protocol-wide");
    }

    @Test
    void testProtocolTelemetryEqualsOneContinuousSimulation() {
        PatientTelemetrySimulator reference =
                new PatientTelemetrySimulator(PROFILE, ExerciseSessionService.DEFAULT_SEED);

        service.startProtocolExercise(warmUp, PROFILE);
        for (int t = 0; t < FIRST_DURATION; t++) {
            TelemetrySample expected = reference.step(1, IntensityLevel.MEDIUM.getSimulatorIntensity(), false);
            assertEquals(expected.getHeartRateBpm(), service.advanceSession(1).getHeartRateBpm(), DELTA);
        }

        service.startProtocolExercise(mainSet, PROFILE);
        for (int t = 0; t < SECOND_DURATION; t++) {
            TelemetrySample expected = reference.step(1, IntensityLevel.HIGH.getSimulatorIntensity(), false);
            TelemetrySample actual = service.advanceSession(1);
            assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds());
            assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm(), DELTA);
            assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex(), DELTA);
        }
    }

    @Test
    void testListenerReceivesContinuousStream() {
        List<TelemetrySample> received = new ArrayList<>();
        service.addTelemetryListener(received::add);

        service.startProtocolExercise(warmUp, PROFILE);
        advanceSeconds(FIRST_DURATION);
        service.startProtocolExercise(mainSet, PROFILE);
        advanceSeconds(SECOND_DURATION);

        // baseline + 20 samples, initial sample of the second exercise + 10 samples
        assertEquals(1 + FIRST_DURATION + 1 + SECOND_DURATION, received.size());
        assertEquals(FIRST_DURATION + SECOND_DURATION,
                received.get(received.size() - 1).getElapsedSeconds());
    }

    @Test
    void testTerminateTelemetryEndsProtocolSimulation() {
        service.startProtocolExercise(warmUp, PROFILE);
        TelemetrySample last = advanceSeconds(FIRST_DURATION);

        service.terminateTelemetry();

        assertFalse(service.isTelemetryActive());
        assertSame(last, service.getCurrentTelemetry(), "The final sample must remain available");
    }

    @Test
    void testNewProtocolAfterTerminationStartsNewSimulation() {
        service.startProtocolExercise(mainSet, PROFILE);
        advanceSeconds(SECOND_DURATION);
        service.terminateTelemetry();

        service.startProtocolExercise(warmUp, PROFILE);

        assertEquals(0, service.getCurrentTelemetry().getElapsedSeconds());
        assertEquals(0.0, service.getCurrentTelemetry().getFatigueIndex(), DELTA);
    }

    @Test
    void testTerminateWithoutActiveSimulationHasNoEffect() {
        service.terminateTelemetry();

        assertFalse(service.isTelemetryActive());
        assertNull(service.getCurrentTelemetry());
    }

    @Test
    void testDifferentProfileDuringProtocolIsRejected() {
        service.startProtocolExercise(warmUp, PROFILE);
        advanceSeconds(FIRST_DURATION);
        ExerciseSession first = service.getCurrentSession();

        assertThrows(IllegalStateException.class,
                () -> service.startProtocolExercise(mainSet, ClinicalProfileType.ATHLETIC));

        assertSame(first, service.getCurrentSession());
        assertTrue(service.isTelemetryActive());
    }

    @Test
    void testMissingProfileIsStillRejectedAsInvalidInput() {
        service.startProtocolExercise(warmUp, PROFILE);
        advanceSeconds(FIRST_DURATION);

        assertThrows(IllegalArgumentException.class,
                () -> service.startProtocolExercise(mainSet, null));
    }

    @Test
    void testCannotStartProtocolExerciseWhileAnotherIsActive() {
        service.startProtocolExercise(warmUp, PROFILE);

        assertThrows(IllegalStateException.class,
                () -> service.startProtocolExercise(mainSet, PROFILE));
    }

    @Test
    void testSingleExerciseAlwaysStartsNewSimulation() {
        service.startProtocolExercise(warmUp, PROFILE);
        advanceSeconds(FIRST_DURATION);

        service.startExercise(mainSet, PROFILE);
        assertEquals(0, service.getCurrentTelemetry().getElapsedSeconds());

        advanceSeconds(SECOND_DURATION);
        assertFalse(service.isTelemetryActive(), "A single exercise terminates its simulation");
    }
}
