package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the rule-based safety violation detector (US2.01 - T2.01.5, US2.02 - T2.02.3, US2.03 - T2.03.3).
 */
class RuleBasedSafetyViolationDetectorTest {

    private static final int MAX_SAFE_HEART_RATE = 140;
    private static final int TEST_PAIN_THRESHOLD = 7;

    private static final RehabilitationExercise EXERCISE = new RehabilitationExercise(
            "Squat", "Lower Limb", 60, null, IntensityLevel.HIGH, MAX_SAFE_HEART_RATE);

    private static final TelemetrySample SAFE_SAMPLE = new TelemetrySample(10, 120, 97, 2, 0);
    private static final TelemetrySample HIGH_HEART_RATE_SAMPLE = new TelemetrySample(10, 155, 97, 2, 0);
    private static final TelemetrySample HIGH_HEART_RATE_AND_PAIN_SAMPLE = new TelemetrySample(10, 155, 97, 8, 9);

    /** Test rule on the pain score, used to check simultaneous violations. */
    private static final SafetyRule TEST_PAIN_RULE = (sample, exercise) ->
            sample.getPainScore() > TEST_PAIN_THRESHOLD
                    ? Optional.of(new SafetyViolation(SafetyParameter.PAIN_SCORE,
                            sample.getPainScore(), TEST_PAIN_THRESHOLD))
                    : Optional.empty();

    // Default configuration

    @Test
    void testDefaultDetectorContainsHeartRateRule() {
        RuleBasedSafetyViolationDetector detector = RuleBasedSafetyViolationDetector.createDefault();

        assertTrue(detector.getRules().stream().anyMatch(rule -> rule instanceof MaxHeartRateRule));
    }

    @Test
    void testDefaultDetectorContainsPainRule() {
        RuleBasedSafetyViolationDetector detector = RuleBasedSafetyViolationDetector.createDefault();

        assertTrue(detector.getRules().stream().anyMatch(rule -> rule instanceof CriticalPainRule));
    }

    @Test
    void testDefaultDetectorUsesDefaultPainThreshold() {
        CriticalPainRule painRule = findPainRule(RuleBasedSafetyViolationDetector.createDefault());

        assertEquals(SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD, painRule.getCriticalPainThreshold());
    }

    @Test
    void testDefaultDetectorUsesConfiguredPainThreshold() {
        SafetyThresholds thresholds = SafetyThresholds.defaults().withCriticalPainThreshold(5);

        CriticalPainRule painRule = findPainRule(RuleBasedSafetyViolationDetector.createDefault(thresholds));

        assertEquals(5, painRule.getCriticalPainThreshold());
    }

    @Test
    void testNullThresholdsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> RuleBasedSafetyViolationDetector.createDefault(null));
    }

    @Test
    void testDefaultDetectorContainsOxygenSaturationRule() {
        RuleBasedSafetyViolationDetector detector = RuleBasedSafetyViolationDetector.createDefault();

        assertTrue(detector.getRules().stream().anyMatch(rule -> rule instanceof LowOxygenSaturationRule));
    }

    @Test
    void testDefaultDetectorUsesDefaultMinimumSpo2() {
        LowOxygenSaturationRule spo2Rule = findSpo2Rule(RuleBasedSafetyViolationDetector.createDefault());

        assertEquals(SafetyThresholds.DEFAULT_MINIMUM_SPO2, spo2Rule.getMinimumSpo2());
    }

    @Test
    void testDefaultDetectorUsesConfiguredMinimumSpo2() {
        SafetyThresholds thresholds = SafetyThresholds.defaults().withMinimumSpo2(88);

        LowOxygenSaturationRule spo2Rule = findSpo2Rule(RuleBasedSafetyViolationDetector.createDefault(thresholds));

        assertEquals(88, spo2Rule.getMinimumSpo2());
    }

    private static LowOxygenSaturationRule findSpo2Rule(RuleBasedSafetyViolationDetector detector) {
        return detector.getRules().stream()
                .filter(rule -> rule instanceof LowOxygenSaturationRule)
                .map(rule -> (LowOxygenSaturationRule) rule)
                .findFirst()
                .orElseThrow();
    }

    private static CriticalPainRule findPainRule(RuleBasedSafetyViolationDetector detector) {
        return detector.getRules().stream()
                .filter(rule -> rule instanceof CriticalPainRule)
                .map(rule -> (CriticalPainRule) rule)
                .findFirst()
                .orElseThrow();
    }

    // AC1 – No violation

    @Test
    void testSafeSampleReturnsEmptyList() {
        List<SafetyViolation> violations =
                RuleBasedSafetyViolationDetector.createDefault().evaluate(SAFE_SAMPLE, EXERCISE);

        assertNotNull(violations);
        assertTrue(violations.isEmpty());
    }

    @Test
    void testDetectorWithoutRulesReturnsEmptyList() {
        SafetyViolationDetector detector = new RuleBasedSafetyViolationDetector(List.of());

        assertTrue(detector.evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE).isEmpty());
    }

    // AC2 – Violation detected

    @Test
    void testHeartRateViolationIsDetected() {
        List<SafetyViolation> violations =
                RuleBasedSafetyViolationDetector.createDefault().evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE);

        assertEquals(List.of(new SafetyViolation(SafetyParameter.HEART_RATE, 155, MAX_SAFE_HEART_RATE)),
                violations);
    }

    @Test
    void testSimultaneousViolationsAreReturnedTogether() {
        SafetyViolationDetector detector =
                new RuleBasedSafetyViolationDetector(List.of(new MaxHeartRateRule(), TEST_PAIN_RULE));

        List<SafetyViolation> violations = detector.evaluate(HIGH_HEART_RATE_AND_PAIN_SAMPLE, EXERCISE);

        assertEquals(2, violations.size());
        assertEquals(SafetyParameter.HEART_RATE, violations.get(0).getParameter());
        assertEquals(SafetyParameter.PAIN_SCORE, violations.get(1).getParameter());
    }

    @Test
    void testDefaultDetectorReportsHeartRateAndPainTogether() {
        List<SafetyViolation> violations = RuleBasedSafetyViolationDetector.createDefault()
                .evaluate(HIGH_HEART_RATE_AND_PAIN_SAMPLE, EXERCISE);

        assertEquals(List.of(
                new SafetyViolation(SafetyParameter.HEART_RATE, 155, MAX_SAFE_HEART_RATE),
                new SafetyViolation(SafetyParameter.PAIN_SCORE, 9,
                        SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD)), violations);
    }

    @Test
    void testDefaultDetectorReportsPainViolationAlone() {
        TelemetrySample highPainSample = new TelemetrySample(10, 120, 97, 8, 9);

        List<SafetyViolation> violations = RuleBasedSafetyViolationDetector.createDefault()
                .evaluate(highPainSample, EXERCISE);

        assertEquals(1, violations.size());
        assertEquals(SafetyParameter.PAIN_SCORE, violations.get(0).getParameter());
    }

    @Test
    void testDefaultDetectorReportsAllThreeViolationsTogether() {
        TelemetrySample criticalSample = new TelemetrySample(10, 155, 85, 9, 9);

        List<SafetyViolation> violations = RuleBasedSafetyViolationDetector.createDefault()
                .evaluate(criticalSample, EXERCISE);

        assertEquals(List.of(
                new SafetyViolation(SafetyParameter.HEART_RATE, 155, MAX_SAFE_HEART_RATE),
                new SafetyViolation(SafetyParameter.PAIN_SCORE, 9,
                        SafetyThresholds.DEFAULT_CRITICAL_PAIN_THRESHOLD),
                new SafetyViolation(SafetyParameter.SPO2, 85,
                        SafetyThresholds.DEFAULT_MINIMUM_SPO2)), violations);
    }

    @Test
    void testDefaultDetectorReportsSpo2ViolationAlone() {
        TelemetrySample lowSpo2Sample = new TelemetrySample(10, 120, 85, 2, 0);

        List<SafetyViolation> violations = RuleBasedSafetyViolationDetector.createDefault()
                .evaluate(lowSpo2Sample, EXERCISE);

        assertEquals(List.of(new SafetyViolation(SafetyParameter.SPO2, 85,
                SafetyThresholds.DEFAULT_MINIMUM_SPO2)), violations);
    }

    @Test
    void testOnlyViolatedRulesAreReported() {
        SafetyViolationDetector detector =
                new RuleBasedSafetyViolationDetector(List.of(new MaxHeartRateRule(), TEST_PAIN_RULE));

        List<SafetyViolation> violations = detector.evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE);

        assertEquals(1, violations.size());
        assertEquals(SafetyParameter.HEART_RATE, violations.get(0).getParameter());
    }

    @Test
    void testReturnedListIsUnmodifiable() {
        List<SafetyViolation> violations =
                RuleBasedSafetyViolationDetector.createDefault().evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE);

        assertThrows(UnsupportedOperationException.class, () -> violations.clear());
    }

    // Stateless evaluation (used by both US2.04 and US2.06)

    @Test
    void testEvaluationDoesNotDependOnPreviousSamples() {
        SafetyViolationDetector detector = RuleBasedSafetyViolationDetector.createDefault();

        assertFalse(detector.evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE).isEmpty());
        assertTrue(detector.evaluate(SAFE_SAMPLE, EXERCISE).isEmpty(),
                "A safe sample must not be affected by a previous violation");
        assertEquals(detector.evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE),
                detector.evaluate(HIGH_HEART_RATE_SAMPLE, EXERCISE),
                "The same sample must always give the same result");
    }

    @Test
    void testRulesCannotBeChangedAfterCreation() {
        List<SafetyRule> rules = new ArrayList<>(List.of(new MaxHeartRateRule()));
        RuleBasedSafetyViolationDetector detector = new RuleBasedSafetyViolationDetector(rules);

        rules.add(TEST_PAIN_RULE);

        assertEquals(1, detector.getRules().size());
        assertThrows(UnsupportedOperationException.class, () -> detector.getRules().clear());
    }

    // Invalid inputs

    @Test
    void testNullRuleListIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new RuleBasedSafetyViolationDetector(null));
    }

    @Test
    void testNullRuleIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new RuleBasedSafetyViolationDetector(Arrays.asList(new MaxHeartRateRule(), null)));
    }

    @Test
    void testNullSampleIsRejected() {
        SafetyViolationDetector detector = RuleBasedSafetyViolationDetector.createDefault();

        assertThrows(IllegalArgumentException.class, () -> detector.evaluate(null, EXERCISE));
    }

    @Test
    void testNullExerciseIsRejected() {
        SafetyViolationDetector detector = RuleBasedSafetyViolationDetector.createDefault();

        assertThrows(IllegalArgumentException.class, () -> detector.evaluate(SAFE_SAMPLE, null));
    }
}