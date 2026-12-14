package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.Optional;

/**
 * A safety check on a single physiological parameter (Strategy pattern).
 *
 * <p>Each implementation compares one value of a telemetry sample with its
 * safety threshold (e.g. the maximum safe heart rate of the exercise, the
 * critical pain level or the minimum SpO<sub>2</sub>). New checks can be added
 * by writing a new rule, without modifying the existing ones or the
 * {@link SafetyViolationDetector} that applies them.</p>
 *
 * <p>Implementations must be stateless: the result depends only on the
 * sample and the exercise, so the same rule can be used both while the
 * session is running and while it is safety-paused (recovery telemetry).</p>
 *
 * @author Francesco
 */
@FunctionalInterface
public interface SafetyRule {

    /**
     * Checks a telemetry sample against the safety threshold of this rule.
     *
     * @param sample   the telemetry sample to check
     * @param exercise the exercise currently executed (provides exercise-specific thresholds)
     * @return the violation found, or an empty Optional if the value is within the safe range
     * @throws IllegalArgumentException if the sample or the exercise is null
     */
    Optional<SafetyViolation> evaluate(TelemetrySample sample, RehabilitationExercise exercise);
}
