package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the critical pain safety rule (US2.02 - T2.02.4).
 */
class CriticalPainRuleTest {

    private static final int CRITICAL_PAIN = SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD;
    private static final double NORMAL_HEART_RATE = 100.0;
    private static final double NORMAL_SPO2 = 97.0;
    private static final double HIGH_FATIGUE = 8.0;

    private static final RehabilitationExercise EXERCISE = new RehabilitationExercise(
            "Squat", "Lower Limb", 60, null, IntensityLevel.HIGH, 140);
    private static final RehabilitationExercise OTHER_EXERCISE = new RehabilitationExercise(
            "Arm Raise", "Upper Limb", null, 10, IntensityLevel.LOW, 110);

    private final CriticalPainRule rule = new CriticalPainRule(SafetyThresholds.defaults());

    private static TelemetrySample sampleWithPain(int painScore) {
        return new TelemetrySample(10, NORMAL_HEART_RATE, NORMAL_SPO2, HIGH_FATIGUE, painScore);
    }

    // AC1 – Pain level within the safe range

    @Test
    void testPainBelowThresholdIsSafe() {
        assertTrue(rule.evaluate(sampleWithPain(CRITICAL_PAIN - 1), EXERCISE).isEmpty());
    }

    @Test
    void testNoPainIsSafe() {
        assertTrue(rule.evaluate(sampleWithPain(SafetyThresholds.MIN_PAIN_SCORE), EXERCISE).isEmpty());
    }

    @Test
    void testPainEqualToThresholdIsSafe() {
        assertTrue(rule.evaluate(sampleWithPain(CRITICAL_PAIN), EXERCISE).isEmpty(),
                "A pain score equal to the critical threshold must be safe");
    }

    // AC2 – Critical threshold exceedance

    @Test
    void testPainJustAboveThresholdIsViolation() {
        assertTrue(rule.evaluate(sampleWithPain(CRITICAL_PAIN + 1), EXERCISE).isPresent());
    }

    @Test
    void testMaximumPainIsViolation() {
        assertTrue(rule.evaluate(sampleWithPain(SafetyThresholds.MAX_PAIN_SCORE), EXERCISE).isPresent());
    }

    @Test
    void testViolationContainsParameterValueAndThreshold() {
        SafetyViolation violation = rule.evaluate(sampleWithPain(9), EXERCISE).orElseThrow();

        assertEquals(SafetyParameter.PAIN_SCORE, violation.getParameter());
        assertEquals(9, violation.getMeasuredValue());
        assertEquals(CRITICAL_PAIN, violation.getThreshold());
    }

    // AC3 – Threshold evaluation with the configured value

    @Test
    void testRuleUsesConfiguredThreshold() {
        CriticalPainRule strictRule = new CriticalPainRule(
                SafetyThresholds.defaults().withCriticalPainThreshold(5));
        TelemetrySample sample = sampleWithPain(6);

        assertEquals(5, strictRule.getCriticalPainThreshold());
        assertTrue(strictRule.evaluate(sample, EXERCISE).isPresent(),
                "Pain 6 exceeds a critical threshold of 5");
        assertTrue(rule.evaluate(sample, EXERCISE).isEmpty(),
                "Pain 6 is safe with the default critical threshold of 7");
    }

    @Test
    void testThresholdDoesNotDependOnExercise() {
        TelemetrySample sample = sampleWithPain(CRITICAL_PAIN + 1);

        assertEquals(rule.evaluate(sample, EXERCISE), rule.evaluate(sample, OTHER_EXERCISE));
    }

    // Invalid inputs

    @Test
    void testNullThresholdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CriticalPainRule(null));
    }

    @Test
    void testNullSampleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> rule.evaluate(null, EXERCISE));
    }

    @Test
    void testNullExerciseIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> rule.evaluate(sampleWithPain(3), null));
    }
}
