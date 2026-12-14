package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the low oxygen saturation safety rule (US2.03 - T2.03.4).
 */
class LowOxygenSaturationRuleTest {

    private static final double MINIMUM_SPO2 = SafetyThresholds.DEFAULT_MINIMUM_SPO2;
    private static final double NORMAL_HEART_RATE = 100.0;
    private static final double LOW_FATIGUE = 2.0;
    private static final int NO_PAIN = 0;

    private static final RehabilitationExercise EXERCISE = new RehabilitationExercise(
            "Walking", "Cardio", 300, null, IntensityLevel.MEDIUM, 140);
    private static final RehabilitationExercise OTHER_EXERCISE = new RehabilitationExercise(
            "Arm Raise", "Upper Limb", null, 10, IntensityLevel.LOW, 110);

    private final LowOxygenSaturationRule rule = new LowOxygenSaturationRule(SafetyThresholds.defaults());

    private static TelemetrySample sampleWithSpo2(double spo2) {
        return new TelemetrySample(10, NORMAL_HEART_RATE, spo2, LOW_FATIGUE, NO_PAIN);
    }

    // AC1 – Oxygen saturation within the safe range

    @Test
    void testNormalSpo2IsSafe() {
        assertTrue(rule.evaluate(sampleWithSpo2(98), EXERCISE).isEmpty());
    }

    @Test
    void testSpo2JustAboveThresholdIsSafe() {
        assertTrue(rule.evaluate(sampleWithSpo2(MINIMUM_SPO2 + 0.1), EXERCISE).isEmpty());
    }

    @Test
    void testSpo2EqualToThresholdIsSafe() {
        assertTrue(rule.evaluate(sampleWithSpo2(MINIMUM_SPO2), EXERCISE).isEmpty(),
                "An SpO2 equal to the minimum safe threshold must be safe");
    }

    // AC2 – Oxygen saturation below the threshold

    @Test
    void testSpo2JustBelowThresholdIsViolation() {
        assertTrue(rule.evaluate(sampleWithSpo2(MINIMUM_SPO2 - 0.1), EXERCISE).isPresent());
    }

    @Test
    void testSevereDesaturationIsViolation() {
        assertTrue(rule.evaluate(sampleWithSpo2(75), EXERCISE).isPresent());
    }

    @Test
    void testViolationContainsParameterValueAndThreshold() {
        SafetyViolation violation = rule.evaluate(sampleWithSpo2(87.5), EXERCISE).orElseThrow();

        assertEquals(SafetyParameter.SPO2, violation.getParameter());
        assertEquals(87.5, violation.getMeasuredValue());
        assertEquals(MINIMUM_SPO2, violation.getThreshold());
    }

    // AC3 – Threshold evaluation with the configured value

    @Test
    void testRuleUsesConfiguredThreshold() {
        LowOxygenSaturationRule tolerantRule = new LowOxygenSaturationRule(
                SafetyThresholds.defaults().withMinimumSpo2(88));
        TelemetrySample sample = sampleWithSpo2(89);

        assertEquals(88, tolerantRule.getMinimumSpo2());
        assertTrue(tolerantRule.evaluate(sample, EXERCISE).isEmpty(),
                "SpO2 89% is safe with a minimum threshold of 88%");
        assertTrue(rule.evaluate(sample, EXERCISE).isPresent(),
                "SpO2 89% is a violation with the default minimum threshold of 90%");
    }

    @Test
    void testThresholdDoesNotDependOnExercise() {
        TelemetrySample sample = sampleWithSpo2(MINIMUM_SPO2 - 1);

        assertEquals(rule.evaluate(sample, EXERCISE), rule.evaluate(sample, OTHER_EXERCISE));
    }

    // Invalid inputs

    @Test
    void testNullThresholdsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new LowOxygenSaturationRule(null));
    }

    @Test
    void testNullSampleIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> rule.evaluate(null, EXERCISE));
    }

    @Test
    void testNullExerciseIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> rule.evaluate(sampleWithSpo2(95), null));
    }
}
