package edu.unisa.telerehab.service.safety;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the configuration of the safety thresholds (US2.02 - T2.02.1).
 */
class SafetyThresholdsTest {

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
}
