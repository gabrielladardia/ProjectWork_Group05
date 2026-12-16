package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the maximum heart rate safety rule (US2.01 - T2.01.5).
 */
class MaxHeartRateRuleTest {

    private static final int MAX_SAFE_HEART_RATE = 140;
    private static final double NORMAL_SPO2 = 97.0;
    private static final double LOW_FATIGUE = 2.0;
    private static final int NO_PAIN = 0;

    private final MaxHeartRateRule rule = new MaxHeartRateRule();

    private static RehabilitationExercise exerciseWithMaxHeartRate(Integer maxSafeHeartRate) {
        return new RehabilitationExercise("Squat", "Lower Limb", 60, null,
                IntensityLevel.HIGH, maxSafeHeartRate);
    }

    private static TelemetrySample sampleWithHeartRate(double heartRate) {
        return new TelemetrySample(10, heartRate, NORMAL_SPO2, LOW_FATIGUE, NO_PAIN);
    }

    // AC1 – Heart rate within the safe range

    @Test
    void testHeartRateBelowThresholdIsSafe() {
        Optional<SafetyViolation> result = rule.evaluate(sampleWithHeartRate(120),
                exerciseWithMaxHeartRate(MAX_SAFE_HEART_RATE));

        assertTrue(result.isEmpty());
    }

    @Test
    void testHeartRateEqualToThresholdIsSafe() {
        Optional<SafetyViolation> result = rule.evaluate(sampleWithHeartRate(MAX_SAFE_HEART_RATE),
                exerciseWithMaxHeartRate(MAX_SAFE_HEART_RATE));

        assertTrue(result.isEmpty(), "A heart rate equal to the maximum safe value must be safe");
    }

    // AC2 – Threshold exceedance

    @Test
    void testHeartRateJustAboveThresholdIsViolation() {
        Optional<SafetyViolation> result = rule.evaluate(sampleWithHeartRate(140.1),
                exerciseWithMaxHeartRate(MAX_SAFE_HEART_RATE));

        assertTrue(result.isPresent());
    }

    @Test
    void testViolationContainsParameterValueAndThreshold() {
        SafetyViolation violation = rule.evaluate(sampleWithHeartRate(155),
                exerciseWithMaxHeartRate(MAX_SAFE_HEART_RATE)).orElseThrow();

        assertEquals(SafetyParameter.HEART_RATE, violation.getParameter());
        assertEquals(155, violation.getMeasuredValue());
        assertEquals(MAX_SAFE_HEART_RATE, violation.getThreshold());
    }

    // AC3 – Threshold comparison with the current exercise

    @Test
    void testThresholdDependsOnCurrentExercise() {
        TelemetrySample sample = sampleWithHeartRate(130);

        assertTrue(rule.evaluate(sample, exerciseWithMaxHeartRate(120)).isPresent(),
                "130 BPM exceeds the maximum of an exercise limited to 120 BPM");
        assertTrue(rule.evaluate(sample, exerciseWithMaxHeartRate(140)).isEmpty(),
                "130 BPM is safe for an exercise limited to 140 BPM");
    }

    // Invalid inputs

    @Test
    void testNullSampleIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> rule.evaluate(null, exerciseWithMaxHeartRate(MAX_SAFE_HEART_RATE)));
    }

    @Test
    void testNullExerciseIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> rule.evaluate(sampleWithHeartRate(120), null));
    }

    @Test
    void testExerciseWithoutMaxHeartRateIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> rule.evaluate(sampleWithHeartRate(120), exerciseWithMaxHeartRate(null)));
    }
}
