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
 * Tests heart rate violation detection during the recovery phase of a safety pause
 * (US2.01 - AC4, AC5 - T2.01.6).
 *
 * <p>Uses the real telemetry simulator with a fixed seed: the patient exercises until the
 * heart rate exceeds the maximum safe value, then recovery samples are generated
 * (resting mode) without resetting the simulator, as happens in the Safety-Paused state.</p>
 */
class HeartRateRecoveryDetectionTest {

    private static final long SEED = 42L;
    private static final int MAX_SAFE_HEART_RATE = 140;
    private static final int STEP_SECONDS = 1;
    /** Exercise time long enough to bring the heart rate well above the threshold. */
    private static final int LONG_EXERCISE_SECONDS = 30;
    /** Safety limit for the simulation loops, so a test can never run forever. */
    private static final int MAX_SIMULATED_SECONDS = 300;
    /** Recovery time observed after the heart rate is back within the safe range. */
    private static final int OBSERVATION_SECONDS = 60;

    private static final RehabilitationExercise EXERCISE = new RehabilitationExercise(
            "Stationary Bike", "Cardio", 300, null, IntensityLevel.HIGH, MAX_SAFE_HEART_RATE);
    private static final int EXERCISE_INTENSITY = IntensityLevel.HIGH.getSimulatorIntensity();

    private PatientTelemetrySimulator simulator;
    private SafetyViolationDetector detector;

    @BeforeEach
    void setUp() {
        simulator = new PatientTelemetrySimulator(ClinicalProfileType.CARDIAC_REHAB, SEED);
        detector = RuleBasedSafetyViolationDetector.createDefault();
    }

    private TelemetrySample exerciseStep() {
        return simulator.step(STEP_SECONDS, EXERCISE_INTENSITY, false);
    }

    private TelemetrySample recoveryStep() {
        return simulator.step(STEP_SECONDS, EXERCISE_INTENSITY, true);
    }

    /** Exercises until the first heart rate violation, as when the automatic safety pause is triggered. */
    private TelemetrySample exerciseUntilFirstViolation() {
        for (int t = 0; t < MAX_SIMULATED_SECONDS; t++) {
            TelemetrySample sample = exerciseStep();
            if (!detector.evaluate(sample, EXERCISE).isEmpty()) {
                return sample;
            }
        }
        fail("The heart rate never exceeded the maximum safe value");
        return null;
    }

    private static boolean isAboveThreshold(TelemetrySample sample) {
        return sample.getHeartRateBpm() > MAX_SAFE_HEART_RATE;
    }

    // AC4 – Monitoring during the safety pause

    @Test
    void testViolationIsReportedWhileHeartRateIsStillAboveThreshold() {
        TelemetrySample sample = null;
        for (int t = 0; t < LONG_EXERCISE_SECONDS; t++) {
            sample = exerciseStep();
        }
        assertTrue(isAboveThreshold(sample), "Precondition: heart rate above the threshold");

        int violatingRecoverySamples = 0;
        sample = recoveryStep();
        while (isAboveThreshold(sample)) {
            List<SafetyViolation> violations = detector.evaluate(sample, EXERCISE);

            assertEquals(List.of(new SafetyViolation(SafetyParameter.HEART_RATE,
                    sample.getHeartRateBpm(), MAX_SAFE_HEART_RATE)), violations);
            violatingRecoverySamples++;
            assertTrue(violatingRecoverySamples < MAX_SIMULATED_SECONDS, "Recovery takes too long");
            sample = recoveryStep();
        }

        assertTrue(violatingRecoverySamples > 1,
                "The violation must persist for several recovery samples");
    }

    @Test
    void testDetectionMatchesHeartRateForEveryRecoverySample() {
        exerciseUntilFirstViolation();

        for (int t = 0; t < MAX_SIMULATED_SECONDS; t++) {
            TelemetrySample sample = recoveryStep();
            boolean violationReported = !detector.evaluate(sample, EXERCISE).isEmpty();

            assertEquals(isAboveThreshold(sample), violationReported,
                    "Wrong detection at t=" + sample.getElapsedSeconds() + "s, HR=" + sample.getHeartRateBpm());
        }
    }

    @Test
    void testRecoverySamplesContinueTheSameSimulation() {
        TelemetrySample violationSample = exerciseUntilFirstViolation();
        TelemetrySample recoverySample = recoveryStep();

        assertEquals(violationSample.getElapsedSeconds() + STEP_SECONDS, recoverySample.getElapsedSeconds(),
                "Recovery telemetry must continue the simulation without resetting it");
    }

    // AC5 – Return within the safe range

    @Test
    void testNoViolationOnceHeartRateIsBackWithinSafeRange() {
        exerciseUntilFirstViolation();

        TelemetrySample sample = recoveryStep();
        int recoverySeconds = STEP_SECONDS;
        while (isAboveThreshold(sample)) {
            assertTrue(recoverySeconds < MAX_SIMULATED_SECONDS, "Heart rate never recovered");
            sample = recoveryStep();
            recoverySeconds += STEP_SECONDS;
        }

        assertTrue(detector.evaluate(sample, EXERCISE).isEmpty(),
                "No violation must be reported once the heart rate is back within the safe range");
    }

    @Test
    void testNoViolationDuringContinuedRecovery() {
        TelemetrySample sample = null;
        for (int t = 0; t < LONG_EXERCISE_SECONDS; t++) {
            sample = exerciseStep();
        }
        while (isAboveThreshold(sample)) {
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
        for (int t = 0; t < LONG_EXERCISE_SECONDS; t++) {
            exerciseStep();
        }
        int seconds = 0;
        while (!detector.evaluate(recoveryStep(), EXERCISE).isEmpty()) {
            seconds += STEP_SECONDS;
            assertTrue(seconds < MAX_SIMULATED_SECONDS, "Heart rate never recovered");
        }
        return seconds;
    }
}
