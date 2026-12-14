package edu.unisa.telerehab.service.safety;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the configuration of the safety thresholds (US2.02 - T2.02.1, US2.03 - T2.03.1).
 */
class SafetyThresholdsTest {

    // Critical pain threshold (US2.02)

    @Test
    void testDefaultCriticalPainThreshold() {
        assertEquals(SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD,
                SafetyThresholds.defaults().getCriticalPainThreshold());
    }

    @Test
    void testDefaultThresholdIsWithinPainScale() {
        int threshold = SafetyThresholds.defaults().getCriticalPainThreshold();

        assertTrue(threshold >= SafetyThresholds.MIN_PAIN_SCORE);
        assertTrue(threshold <= SafetyThresholds.MAX_PAIN_SCORE);
    }

    @Test
    void testCustomCriticalPainThreshold() {
        SafetyThresholds thresholds = SafetyThresholds.defaults().withCriticalPainThreshold(5);

        assertEquals(5, thresholds.getCriticalPainThreshold());
    }

    @Test
    void testLimitValuesOfPainScaleAreAccepted() {
        assertEquals(SafetyThresholds.MIN_PAIN_SCORE, SafetyThresholds.defaults()
                .withCriticalPainThreshold(SafetyThresholds.MIN_PAIN_SCORE).getCriticalPainThreshold());
        assertEquals(SafetyThresholds.MAX_PAIN_SCORE, SafetyThresholds.defaults()
                .withCriticalPainThreshold(SafetyThresholds.MAX_PAIN_SCORE).getCriticalPainThreshold());
    }

    @Test
    void testValuesOutsidePainScaleAreRejected() {
        SafetyThresholds thresholds = SafetyThresholds.defaults();

        assertThrows(IllegalArgumentException.class,
                () -> thresholds.withCriticalPainThreshold(SafetyThresholds.MIN_PAIN_SCORE - 1));
        assertThrows(IllegalArgumentException.class,
                () -> thresholds.withCriticalPainThreshold(SafetyThresholds.MAX_PAIN_SCORE + 1));
    }

    @Test
    void testThresholdsAreImmutable() {
        SafetyThresholds original = SafetyThresholds.defaults();

        SafetyThresholds modified = original.withCriticalPainThreshold(5);

        assertNotSame(original, modified);
        assertEquals(SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD, original.getCriticalPainThreshold());
    }

    // Minimum SpO2 (US2.03)

    @Test
    void testDefaultMinimumSpo2() {
        assertEquals(SafetyThresholds.DEFAULT_MINIMUM_SPO2, SafetyThresholds.defaults().getMinimumSpo2());
    }

    @Test
    void testDefaultMinimumSpo2IsValidPercentage() {
        double minimumSpo2 = SafetyThresholds.defaults().getMinimumSpo2();

        assertTrue(minimumSpo2 >= SafetyThresholds.MIN_PERCENTAGE);
        assertTrue(minimumSpo2 <= SafetyThresholds.MAX_PERCENTAGE);
    }

    @Test
    void testCustomMinimumSpo2() {
        SafetyThresholds thresholds = SafetyThresholds.defaults().withMinimumSpo2(88.5);

        assertEquals(88.5, thresholds.getMinimumSpo2());
    }

    @Test
    void testLimitValuesOfPercentageAreAccepted() {
        assertEquals(SafetyThresholds.MIN_PERCENTAGE, SafetyThresholds.defaults()
                .withMinimumSpo2(SafetyThresholds.MIN_PERCENTAGE).getMinimumSpo2());
        assertEquals(SafetyThresholds.MAX_PERCENTAGE, SafetyThresholds.defaults()
                .withMinimumSpo2(SafetyThresholds.MAX_PERCENTAGE).getMinimumSpo2());
    }

    @Test
    void testInvalidPercentagesAreRejected() {
        SafetyThresholds thresholds = SafetyThresholds.defaults();

        assertThrows(IllegalArgumentException.class, () -> thresholds.withMinimumSpo2(-0.1));
        assertThrows(IllegalArgumentException.class, () -> thresholds.withMinimumSpo2(100.1));
        assertThrows(IllegalArgumentException.class, () -> thresholds.withMinimumSpo2(Double.NaN));
    }

    @Test
    void testChangingOneThresholdKeepsTheOther() {
        SafetyThresholds thresholds = SafetyThresholds.defaults()
                .withMinimumSpo2(88)
                .withCriticalPainThreshold(5);

        assertEquals(88, thresholds.getMinimumSpo2());
        assertEquals(5, thresholds.getCriticalPainThreshold());
    }

    @Test
    void testMinimumSpo2ChangeDoesNotModifyOriginal() {
        SafetyThresholds original = SafetyThresholds.defaults();

        original.withMinimumSpo2(85);

        assertEquals(SafetyThresholds.DEFAULT_MINIMUM_SPO2, original.getMinimumSpo2());
    }
}