package edu.unisa.telerehab.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the safety violation model (US2.01 - T2.01.1).
 */
class SafetyViolationTest {

    @Test
    void testViolationStoresParameterValueAndThreshold() {
        SafetyViolation violation = new SafetyViolation(SafetyParameter.HEART_RATE, 155.4, 140);

        assertEquals(SafetyParameter.HEART_RATE, violation.getParameter());
        assertEquals(155.4, violation.getMeasuredValue());
        assertEquals(140, violation.getThreshold());
    }

    @Test
    void testDescriptionContainsParameterValueAndThreshold() {
        SafetyViolation heartRate = new SafetyViolation(SafetyParameter.HEART_RATE, 155, 140);
        SafetyViolation spo2 = new SafetyViolation(SafetyParameter.SPO2, 87.46, 90);

        assertEquals("Heart rate: 155 BPM (safety threshold: 140 BPM)", heartRate.getDescription());
        assertEquals("SpO\u2082: 87.5% (safety threshold: 90%)", spo2.getDescription());
        assertEquals("Pain score: 8/10 (safety threshold: 7/10)",
                new SafetyViolation(SafetyParameter.PAIN_SCORE, 8, 7).getDescription());
    }

    @Test
    void testNullParameterIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new SafetyViolation(null, 155, 140));
    }

    @Test
    void testNonFiniteValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new SafetyViolation(SafetyParameter.PAIN_SCORE, Double.NaN, 7));
        assertThrows(IllegalArgumentException.class,
                () -> new SafetyViolation(SafetyParameter.PAIN_SCORE, 8, Double.POSITIVE_INFINITY));
    }

    @Test
    void testViolationsWithSameDataAreEqual() {
        SafetyViolation first = new SafetyViolation(SafetyParameter.PAIN_SCORE, 8, 7);
        SafetyViolation second = new SafetyViolation(SafetyParameter.PAIN_SCORE, 8, 7);
        SafetyViolation different = new SafetyViolation(SafetyParameter.PAIN_SCORE, 9, 7);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, different);
    }
}
