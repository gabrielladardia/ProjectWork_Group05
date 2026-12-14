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
 * Tests pain violation detection during the recovery phase of a safety pause
 * (US2.02 - AC4, AC5 - T2.02.4).
 *
 * <p>Uses the real telemetry simulator with a fixed seed and the default detector.
 * The exercise has a high maximum safe heart rate, so that the safety pause is
 * caused by pain only. Recovery samples are generated in resting mode without
 * resetting the simulator, as happens in the Safety-Paused state.</p>
 */
class PainRecoveryDetectionTest {

    private static final long SEED = 42L;
    private static final int CRITICAL_PAIN = SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD;
    /** High enough not to be exceeded by the CARDIAC_REHAB profile: only pain can cause a violation. */
    private static final int HIGH_MAX_SAFE_HEART_RATE = 200;
    private static final int STEP_SECONDS = 1;
    /** Safety limit for the simulation loops, so a test can never run forever. */
    private static final int MAX_SIMULATED_SECONDS = 600;
    /** Recovery time observed after the pain is back within the safe range. */
    private static final int OBSERVATION_SECONDS = 60;

    private static final RehabilitationExercise EXERCISE = new RehabilitationExercise(
            "Stationary Bike", "Cardio", 600, null, IntensityLevel.HIGH, HIGH_MAX_SAFE_HEART_RATE);
    private static final int EXERCISE_INTENSITY = IntensityLevel.HIGH.getSimulatorIntensity();

    private PatientTelemetrySimulator simulator;
    private SafetyViolationDetector detector;

    @BeforeEach
    void setUp() {
        simulator = new PatientTelemetrySimulator(ClinicalProfileType.CARDIAC_REHAB, SEED);
        detector = RuleBasedSafetyViolationDetector.createDefault();
    }

    private TelemetrySample recoveryStep() {
        return simulator.step(STEP_SECONDS, EXERCISE_INTENSITY, true);
    }

    /** Exercises until the first violation, as when the automatic safety pause is triggered. */
    private TelemetrySample exerciseUntilFirstViolation() {
        for (int t = 0; t < MAX_SIMULATED_SECONDS; t++) {
            TelemetrySample sample = simulator.step(STEP_SECONDS, EXERCISE_INTENSITY, false);
            if (!detector.evaluate(sample, EXERCISE).isEmpty()) {
                return sample;
            }
        }
        fail("No safety violation occurred during the exercise");
        return null;
    }

    private static boolean isAboveThreshold(TelemetrySample sample) {
        return sample.getPainScore() > CRITICAL_PAIN;
    }

    private static boolean containsPainViolation(List<SafetyViolation> violations) {
        return violations.stream().anyMatch(v -> v.getParameter() == SafetyParameter.PAIN_SCORE);
    }

    // AC2 with real telemetry

    @Test
    void testSafetyPauseIsCausedByPainOnly() {
        TelemetrySample sample = exerciseUntilFirstViolation();

        assertEquals(List.of(new SafetyViolation(SafetyParameter.PAIN_SCORE,
                sample.getPainScore(), CRITICAL_PAIN)), detector.evaluate(sample, EXERCISE));
    }

    // AC4 – Monitoring during the safety pause

    @Test
    void testPainViolationIsReportedWhilePainIsStillAboveThreshold() {
        exerciseUntilFirstViolation();

        int violatingRecoverySamples = 0;
        TelemetrySample sample = recoveryStep();
        while (isAboveThreshold(sample)) {
            List<SafetyViolation> violations = detector.evaluate(sample, EXERCISE);

            assertEquals(List.of(new SafetyViolation(SafetyParameter.PAIN_SCORE,
                    sample.getPainScore(), CRITICAL_PAIN)), violations);
            violatingRecoverySamples++;
            assertTrue(violatingRecoverySamples < MAX_SIMULATED_SECONDS, "Pain never recovered");
            sample = recoveryStep();
        }

        assertTrue(violatingRecoverySamples > 1,
                "The pain violation must persist for several recovery samples");
    }

    @Test
    void testDetectionMatchesPainForEveryRecoverySample() {
        exerciseUntilFirstViolation();

        for (int t = 0; t < MAX_SIMULATED_SECONDS; t++) {
            TelemetrySample sample = recoveryStep();
            boolean painViolationReported = containsPainViolation(detector.evaluate(sample, EXERCISE));

            assertEquals(isAboveThreshold(sample), painViolationReported,
                    "Wrong detection at t=" + sample.getElapsedSeconds() + "s, pain=" + sample.getPainScore());
        }
    }

    // AC5 – Return within the safe range

    @Test
    void testNoViolationOncePainIsBackWithinSafeRange() {
        exerciseUntilFirstViolation();

        TelemetrySample sample = recoveryStep();
        int recoverySeconds = STEP_SECONDS;
        while (isAboveThreshold(sample)) {
            assertTrue(recoverySeconds < MAX_SIMULATED_SECONDS, "Pain never recovered");
            sample = recoveryStep();
            recoverySeconds += STEP_SECONDS;
        }

        assertEquals(CRITICAL_PAIN, sample.getPainScore(), "Pain decreases one level at a time");
        assertTrue(detector.evaluate(sample, EXERCISE).isEmpty(),
                "No violation must be reported once the pain is back within the safe range");
    }

    @Test
    void testNoViolationDuringContinuedRecovery() {
        exerciseUntilFirstViolation();
        TelemetrySample sample = recoveryStep();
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
        exerciseUntilFirstViolation();
        int seconds = 0;
        while (!detector.evaluate(recoveryStep(), EXERCISE).isEmpty()) {
            seconds += STEP_SECONDS;
            assertTrue(seconds < MAX_SIMULATED_SECONDS, "Pain never recovered");
        }
        return seconds;
    }
}
