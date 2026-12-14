package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@link SafetyViolationDetector} that applies a set of {@link SafetyRule}s.
 *
 * <p>Every registered rule is applied to each telemetry sample and all the
 * violations found are returned together, so simultaneous violations (e.g. heart
 * rate and pain) are reported in a single list. New physiological checks are
 * added by registering a new rule, without modifying this class (Open/Closed).</p>
 *
 * <p>The rules are fixed when the detector is created and the detector keeps no
 * information between evaluations: the result depends only on the sample and the
 * exercise. It can therefore be used both while the session is running (automatic
 * safety pause, US2.04) and while it is safety-paused (resumption check, US2.06).</p>
 *
 * @author Francesco
 */
public class RuleBasedSafetyViolationDetector implements SafetyViolationDetector {

    private final List<SafetyRule> rules;

    /**
     * Creates a detector that applies the given rules, in the given order.
     *
     * @param rules the safety rules to apply
     * @throws IllegalArgumentException if the list or one of its rules is null
     */
    public RuleBasedSafetyViolationDetector(List<SafetyRule> rules) {
        if (rules == null) {
            throw new IllegalArgumentException("Invalid safety rules.");
        }
        for (SafetyRule rule : rules) {
            if (rule == null) {
                throw new IllegalArgumentException("Invalid safety rule.");
            }
        }
        this.rules = List.copyOf(rules);
    }

    /**
     * Creates the detector with the safety rules used by the application
     * and the default safety thresholds.
     *
     * @return a detector with all the standard safety rules
     */
    public static RuleBasedSafetyViolationDetector createDefault() {
        return createDefault(SafetyThresholds.defaults());
    }

    /**
     * Creates the detector with the safety rules used by the application,
     * using the given thresholds for the parameters that do not depend on the exercise.
     * Rules for new monitored parameters are registered here.
     *
     * @param thresholds the safety thresholds to use
     * @return a detector with all the standard safety rules
     * @throws IllegalArgumentException if the thresholds are null
     */
    public static RuleBasedSafetyViolationDetector createDefault(SafetyThresholds thresholds) {
        if (thresholds == null) {
            throw new IllegalArgumentException("Invalid safety thresholds.");
        }
        return new RuleBasedSafetyViolationDetector(List.of(
                new MaxHeartRateRule(),
                new CriticalPainRule(thresholds),
                new LowOxygenSaturationRule(thresholds)
        ));
    }

    @Override
    public List<SafetyViolation> evaluate(TelemetrySample sample, RehabilitationExercise exercise) {
        if (sample == null) {
            throw new IllegalArgumentException("Invalid telemetry sample.");
        }
        if (exercise == null) {
            throw new IllegalArgumentException("Invalid exercise.");
        }

        List<SafetyViolation> violations = new ArrayList<>();
        for (SafetyRule rule : rules) {
            Optional<SafetyViolation> violation = rule.evaluate(sample, exercise);
            violation.ifPresent(violations::add);
        }
        return List.copyOf(violations);
    }

    /**
     * Returns the registered rules.
     *
     * @return an unmodifiable list of the rules applied by this detector
     */
    public List<SafetyRule> getRules() {
        return rules;
    }
}