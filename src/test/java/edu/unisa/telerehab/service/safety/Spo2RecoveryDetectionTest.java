package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests SpO2 violation detection during the recovery phase of a safety pause
 * (US2.03 - AC4, AC5 - T2.03.4).
 *
 * <p>Uses the real telemetry simulator with a fixed seed and the PULMONARY_COPD profile,
 * the only profile whose oxygen saturation drops below 90% under high intensity.
 * The exercise has a high maximum safe heart rate, so that only SpO2 can cause the
 * safety pause. Recovery samples are generated in resting mode without resetting the
 * simulator, as happens in the Safety-Paused state.</p>
 */
class Spo2RecoveryDetectionTest {

    private static final long SEED = 42L;
    private static final double MINIMUM_SPO2 = SafetyThresholds.DEFAULT_MINIMUM_SPO2;
    /** High enough not to be exceeded by the PULMONARY_COPD profile: heart rate never causes a violation. */
    private static final int HIGH_MAX_SAFE_HEART_RATE = 200;
    private static final int STEP_SECONDS = 1;
    /** Exercise time that brings SpO2 well below the threshold, before pain becomes critical. */
    private static final int LONG_EXERCISE_SECONDS = 40;
    /** Safety limit for the simulation loops, so a test can never run forever. */
    private static final int MAX_SIMULATED_SECONDS = 300;
    /** Recovery time observed after SpO2 is back within the safe range. */
    private static final int OBSERVATION_SECONDS = 60;

    private static final RehabilitationExercise EXERCISE = new RehabilitationExercise(
            "Treadmill Walking", "Cardio", 600, null, IntensityLevel.HIGH, HIGH_MAX_SAFE_HEART_RATE);
    private static final int EXERCISE_INTENSITY = IntensityLevel.HIGH.getSimulatorIntensity();

    private PatientTelemetrySimulator simulator;
    private SafetyViolationDetector detector;

    @BeforeEach
    void setUp() {
        simulator = new PatientTelemetrySimulator(ClinicalProfileType.PULMONARY_COPD, SEED);
        detector = RuleBasedSafetyViolationDetector.createDefault();
    }

    private TelemetrySample exerciseStep() {
        return simulator.step(STEP_SECONDS, EXERCISE_INTENSITY, false);
    }

    private TelemetrySample recoveryStep() {
        return simulator.step(STEP_SECONDS, EXERCISE_INTENSITY, true);
    }

    /** Exercises until the first violation, as when the automatic safety pause is triggered. */
    private TelemetrySample exerciseUntilFirstViolation() {
        for (int t = 0; t < MAX_SIMULATED_SECONDS; t++) {
            TelemetrySample sample = exerciseStep();
            if (!detector.evaluate(sample, EXERCISE).isEmpty()) {
                return sample;
            }
        }
        fail("No safety violation occurred during the exercise");
        return null;
    }

    private TelemetrySample exerciseFor(int seconds) {
        TelemetrySample sample = null;
        for (int t = 0; t < seconds; t++) {
            sample = exerciseStep();
        }
        return sample;
    }

    private static boolean isBelowThreshold(TelemetrySample sample) {
        return sample.getSpo2Percentage() < MINIMUM_SPO2;
    }

    private static boolean containsSpo2Violation(List<SafetyViolation> violations) {
        return violations.stream().anyMatch(v -> v.getParameter() == SafetyParameter.SPO2);
    }

    // AC2 with real telemetry

    @Test
    void testSafetyPauseIsCausedBySpo2Only() {
        TelemetrySample sample = exerciseUntilFirstViolation();

        assertEquals(List.of(new SafetyViolation(SafetyParameter.SPO2,
                sample.getSpo2Percentage(), MINIMUM_SPO2)), detector.evaluate(sample, EXERCISE));
    }

    // AC4 – Monitoring during the safety pause

    @Test
    void testSpo2ViolationIsReportedWhileSpo2IsStillBelowThreshold() {
        TelemetrySample sample = exerciseFor(LONG_EXERCISE_SECONDS);
        assertTrue(isBelowThreshold(sample), "Precondition: SpO2 below the threshold");

        int violatingRecoverySamples = 0;
        sample = recoveryStep();
        while (isBelowThreshold(sample)) {
            List<SafetyViolation> violations = detector.evaluate(sample, EXERCISE);

            assertEquals(List.of(new SafetyViolation(SafetyParameter.SPO2,
                    sample.getSpo2Percentage(), MINIMUM_SPO2)), violations);
            violatingRecoverySamples++;
            assertTrue(violatingRecoverySamples < MAX_SIMULATED_SECONDS, "SpO2 never recovered");
            sample = recoveryStep();
        }

        assertTrue(violatingRecoverySamples > 1,
                "The SpO2 violation must persist for several recovery samples");
    }

    @Test
    void testDetectionMatchesSpo2ForEveryRecoverySample() {
        exerciseFor(LONG_EXERCISE_SECONDS);

        for (int t = 0; t < MAX_SIMULATED_SECONDS; t++) {
            TelemetrySample sample = recoveryStep();
            boolean spo2ViolationReported = containsSpo2Violation(detector.evaluate(sample, EXERCISE));

            assertEquals(isBelowThreshold(sample), spo2ViolationReported,
                    "Wrong detection at t=" + sample.getElapsedSeconds() + "s, SpO2=" + sample.getSpo2Percentage());
        }
    }

    // AC5 – Return within the safe range

    @Test
    void testNoViolationOnceSpo2IsBackWithinSafeRange() {
        exerciseUntilFirstViolation();

        TelemetrySample sample = recoveryStep();
        int recoverySeconds = STEP_SECONDS;
        while (isBelowThreshold(sample)) {
            assertTrue(recoverySeconds < MAX_SIMULATED_SECONDS, "SpO2 never recovered");
            sample = recoveryStep();
            recoverySeconds += STEP_SECONDS;
        }

        assertTrue(detector.evaluate(sample, EXERCISE).isEmpty(),
                "No violation must be reported once SpO2 is back within the safe range");
    }

    @Test
    void testNoViolationDuringContinuedRecovery() {
        TelemetrySample sample = exerciseFor(LONG_EXERCISE_SECONDS);
        while (isBelowThreshold(sample)) {
            sample = recoveryStep();
        }

        for (int t = 0; t < OBSERVATION_SECONDS; t++) {
            sample = recoveryStep();
            assertTrue(detector.evaluate(sample, EXERCISE).isEmpty(),
                    "Unexpected violation during recovery at t=" + sample.getElapsedSeconds() + "s");
        }
    }

    @Test
    void testRecoveryDetectionIsReproducibleWithSameSeed() {
        assertEquals(recoveryTimeWithNewSimulator(), recoveryTimeWithNewSimulator(),
                "The same seed must give the same recovery time");
    }

    private int recoveryTimeWithNewSimulator() {
        setUp();
        exerciseFor(LONG_EXERCISE_SECONDS);
        int seconds = 0;
        while (!detector.evaluate(recoveryStep(), EXERCISE).isEmpty()) {
            seconds += STEP_SECONDS;
            assertTrue(seconds < MAX_SIMULATED_SECONDS, "SpO2 never recovered");
        }
        return seconds;
    }
}
