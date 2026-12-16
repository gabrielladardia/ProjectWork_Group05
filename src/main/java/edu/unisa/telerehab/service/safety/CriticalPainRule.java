package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.Optional;

/**
 * Safety rule on the perceived pain score (US2.02).
 *
 * <p>Compares the simulated pain score of a telemetry sample with the critical
 * pain threshold configured in {@link SafetyThresholds}. A violation is reported
 * only when the pain score is strictly greater than the threshold: a value equal
 * to the critical level is still considered safe.</p>
 *
 * <p>The threshold does not depend on the exercise. The rule is stateless, so it
 * evaluates recovery samples generated during a safety pause in the same way as
 * samples generated while the exercise is running.</p>
 *
 * @author Francesco
 */
public class CriticalPainRule implements SafetyRule {

    private final int criticalPainThreshold;

    /**
     * Creates the rule using the critical pain threshold of the given configuration.
     *
     * @param thresholds the safety thresholds
     * @throws IllegalArgumentException if the thresholds are null
     */
    public CriticalPainRule(SafetyThresholds thresholds) {
        if (thresholds == null) {
            throw new IllegalArgumentException("Invalid safety thresholds.");
        }
        this.criticalPainThreshold = thresholds.getCriticalPainThreshold();
    }

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the sample or the exercise is null
     */
    @Override
    public Optional<SafetyViolation> evaluate(TelemetrySample sample, RehabilitationExercise exercise) {
        if (sample == null) {
            throw new IllegalArgumentException("Invalid telemetry sample.");
        }
        if (exercise == null) {
            throw new IllegalArgumentException("Invalid exercise.");
        }

        int painScore = sample.getPainScore();
        if (painScore > criticalPainThreshold) {
            return Optional.of(new SafetyViolation(SafetyParameter.PAIN_SCORE, painScore, criticalPainThreshold));
        }
        return Optional.empty();
    }

    /**
     * Returns the critical pain threshold used by this rule.
     *
     * @return the threshold on the 0..10 pain scale
     */
    public int getCriticalPainThreshold() {
        return criticalPainThreshold;
    }
}
