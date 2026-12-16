package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the integration of the telemetry simulation engine
 * into the exercise execution (US1.13).
 */
class TelemetryIntegrationTest {

    private static final int DURATION_SECONDS = 60;
    private static final double DELTA = 1e-9;

    private final ExerciseSessionService service =
        new ExerciseSessionService(
                ExerciseSessionService.DEFAULT_SEED,
                (sample, exercise) -> List.of());

    private RehabilitationExercise exercise(IntensityLevel intensity) {
        return new RehabilitationExercise("Stationary Bike", "Cardio",
                DURATION_SECONDS, null, intensity, 160);
    }

    private TelemetrySample advanceSeconds(ExerciseSessionService sessionService, int seconds) {
        TelemetrySample last = null;
        for (int t = 0; t < seconds; t++) {
            last = sessionService.advanceSession(1);
        }
        return last;
    }

    private void assertSameTelemetry(TelemetrySample expected, TelemetrySample actual) {
        assertEquals(expected.getElapsedSeconds(), actual.getElapsedSeconds());
        assertEquals(expected.getHeartRateBpm(), actual.getHeartRateBpm(), DELTA);
        assertEquals(expected.getSpo2Percentage(), actual.getSpo2Percentage(), DELTA);
        assertEquals(expected.getFatigueIndex(), actual.getFatigueIndex(), DELTA);
        assertEquals(expected.getPainScore(), actual.getPainScore());
    }

    // ---------- AC1 – Telemetry simulation activation ----------

    @Test
    void testNoTelemetryBeforeStart() {
        assertFalse(service.isTelemetryActive());
        assertNull(service.getCurrentTelemetry());
    }

    @Test
    void testSimulationIsActivatedWithSelectedProfile() {
        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.HYPERTENSIVE);
        TelemetrySample initial = service.getCurrentTelemetry();

        assertTrue(service.isTelemetryActive());
        assertEquals(0, initial.getElapsedSeconds());
        assertEquals(80.0, initial.getHeartRateBpm(), DELTA);   // HYPERTENSIVE baseline
        assertEquals(98.0, initial.getSpo2Percentage(), DELTA);
    }

    @Test
    void testDifferentProfileGivesDifferentBaselines() {
        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.PULMONARY_COPD);
        TelemetrySample initial = service.getCurrentTelemetry();

        assertEquals(78.0, initial.getHeartRateBpm(), DELTA);   // PULMONARY_COPD baseline
        assertEquals(95.0, initial.getSpo2Percentage(), DELTA);
    }

    @Test
    void testNoSimulationAfterRejectedStart() {
        assertThrows(IllegalArgumentException.class,
                () -> service.startExercise(exercise(IntensityLevel.MEDIUM), null));

        assertFalse(service.isTelemetryActive());
        assertNull(service.getCurrentTelemetry());
    }

    // ---------- AC2 – Exercise parameter integration ----------

    @Test
    void testTelemetryUsesSelectedProfileAndPrescribedIntensity() {
        PatientTelemetrySimulator reference = new PatientTelemetrySimulator(
                ClinicalProfileType.CARDIAC_REHAB, ExerciseSessionService.DEFAULT_SEED);
        int highIntensity = IntensityLevel.HIGH.getSimulatorIntensity();

        service.startExercise(exercise(IntensityLevel.HIGH), ClinicalProfileType.CARDIAC_REHAB);

        for (int t = 0; t < 30; t++) {
            TelemetrySample expected = reference.step(1, highIntensity, false);
            TelemetrySample actual = service.advanceSession(1);
            assertSameTelemetry(expected, actual);
        }
    }

    @Test
    void testHigherIntensityProducesHigherHeartRate() {
        ExerciseSessionService lowService = new ExerciseSessionService();
        ExerciseSessionService highService = new ExerciseSessionService();
        lowService.startExercise(exercise(IntensityLevel.LOW), ClinicalProfileType.ATHLETIC);
        highService.startExercise(exercise(IntensityLevel.HIGH), ClinicalProfileType.ATHLETIC);

        TelemetrySample low = advanceSeconds(lowService, 30);
        TelemetrySample high = advanceSeconds(highService, 30);

        assertTrue(high.getHeartRateBpm() > low.getHeartRateBpm());
        assertTrue(high.getFatigueIndex() > low.getFatigueIndex());
    }

    @Test
    void testTelemetryTimeMatchesExerciseProgress() {
        ExerciseSession session = service.startExercise(
                exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);

        for (int t = 1; t <= 20; t++) {
            TelemetrySample sample = service.advanceSession(1);
            assertEquals(session.getElapsedSeconds(), sample.getElapsedSeconds());
        }
    }

    @Test
    void testLargeStepIsLimitedToExecutedTime() {
        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);

        TelemetrySample sample = service.advanceSession(DURATION_SECONDS * 2);

        assertEquals(DURATION_SECONDS, sample.getElapsedSeconds());
    }

    // ---------- AC3 – Real-time telemetry generation ----------

    @Test
    void testNewSampleIsGeneratedAtEachStep() {
        ExerciseSession session = service.startExercise(
                exercise(IntensityLevel.HIGH), ClinicalProfileType.HYPERTENSIVE);
        TelemetrySample previous = service.getCurrentTelemetry();

        TelemetrySample sample = service.advanceSession(1);

        assertNotSame(previous, sample);
        assertEquals(1, sample.getElapsedSeconds());
        assertSame(sample, session.getLatestTelemetry());
        assertSame(sample, service.getCurrentTelemetry());
    }

    @Test
    void testAllPhysiologicalParametersAreUpdated() {
        service.startExercise(exercise(IntensityLevel.HIGH), ClinicalProfileType.HYPERTENSIVE);
        TelemetrySample initial = service.getCurrentTelemetry();

        TelemetrySample last = advanceSeconds(service, DURATION_SECONDS);

        assertTrue(last.getHeartRateBpm() > initial.getHeartRateBpm(), "Heart rate should rise");
        assertTrue(last.getSpo2Percentage() < initial.getSpo2Percentage(), "SpO2 should drop slightly");
        assertTrue(last.getFatigueIndex() > initial.getFatigueIndex(), "Fatigue should increase");
        assertTrue(last.getPainScore() > initial.getPainScore(), "Pain should appear above the fatigue threshold");
    }

    @Test
    void testSameSeedProducesSameTelemetry() {
        ExerciseSessionService first = new ExerciseSessionService(7L);
        ExerciseSessionService second = new ExerciseSessionService(7L);
        first.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.FRAGILE_ELDERLY);
        second.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.FRAGILE_ELDERLY);

        assertSameTelemetry(advanceSeconds(first, 40), advanceSeconds(second, 40));
    }

    // ---------- AC4 – Telemetry data availability ----------

    @Test
    void testListenerReceivesEverySample() {
        List<TelemetrySample> received = new ArrayList<>();
        service.addTelemetryListener(received::add);

        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);
        TelemetrySample last = advanceSeconds(service, 10);

        assertEquals(11, received.size(), "Baseline sample + one sample per second");
        assertEquals(0, received.get(0).getElapsedSeconds());
        assertSame(last, received.get(received.size() - 1));
    }

    @Test
    void testListenerRegisteredTwiceIsNotifiedOnce() {
        List<TelemetrySample> received = new ArrayList<>();
        TelemetryListener listener = received::add;
        service.addTelemetryListener(listener);
        service.addTelemetryListener(listener);

        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);
        service.advanceSession(1);

        assertEquals(2, received.size());
    }

    @Test
    void testRemovedListenerIsNotNotified() {
        List<TelemetrySample> received = new ArrayList<>();
        TelemetryListener listener = received::add;
        service.addTelemetryListener(listener);
        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);

        service.removeTelemetryListener(listener);
        service.advanceSession(1);

        assertEquals(1, received.size());
    }

    @Test
    void testNullListenerIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.addTelemetryListener(null));
    }

    // ---------- AC5 – Telemetry simulation termination ----------

    @Test
    void testSimulationIsTerminatedWhenExerciseIsCompleted() {
        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);

        advanceSeconds(service, DURATION_SECONDS - 1);
        assertTrue(service.isTelemetryActive());

        TelemetrySample last = service.advanceSession(1);
        assertFalse(service.isTelemetryActive());
        assertSame(last, service.getCurrentTelemetry(), "The final sample must remain available");
    }

    @Test
    void testNoTelemetryAfterTermination() {
        List<TelemetrySample> received = new ArrayList<>();
        service.addTelemetryListener(received::add);
        service.startExercise(exercise(IntensityLevel.MEDIUM), ClinicalProfileType.ATHLETIC);
        TelemetrySample last = advanceSeconds(service, DURATION_SECONDS);
        int samplesAtCompletion = received.size();

        assertThrows(IllegalStateException.class, () -> service.advanceSession(1));

        assertEquals(samplesAtCompletion, received.size());
        assertSame(last, service.getCurrentTelemetry());
    }

    @Test
    void testNewExerciseStartsNewSimulation() {
        service.startExercise(exercise(IntensityLevel.HIGH), ClinicalProfileType.HYPERTENSIVE);
        advanceSeconds(service, DURATION_SECONDS);

        service.startExercise(exercise(IntensityLevel.LOW), ClinicalProfileType.ATHLETIC);
        TelemetrySample initial = service.getCurrentTelemetry();

        assertTrue(service.isTelemetryActive());
        assertEquals(0, initial.getElapsedSeconds());
        assertEquals(58.0, initial.getHeartRateBpm(), DELTA);   // ATHLETIC baseline
        assertEquals(0.0, initial.getFatigueIndex(), DELTA);
    }
}
