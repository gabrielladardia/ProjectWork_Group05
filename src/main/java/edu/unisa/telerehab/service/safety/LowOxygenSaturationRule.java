package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.Optional;

/**
 * Safety rule on the blood oxygen saturation (US2.03).
 *
 * <p>Compares the simulated SpO<sub>2</sub> of a telemetry sample with the minimum
 * safe value configured in {@link SafetyThresholds}. A violation is reported only
 * when the SpO<sub>2</sub> is strictly lower than the threshold: a value equal to
 * the minimum is still considered safe.</p>
 *
 * <p>The threshold does not depend on the exercise. The rule is stateless, so it
 * evaluates recovery samples generated during a safety pause in the same way as
 * samples generated while the exercise is running.</p>
 *
 * @author Francesco
 */
public class LowOxygenSaturationRule implements SafetyRule {

    private final double minimumSpo2;

    /**
     * Creates the rule using the minimum SpO2 of the given configuration.
     *
     * @param thresholds the safety thresholds
     * @throws IllegalArgumentException if the thresholds are null
     */
    public LowOxygenSaturationRule(SafetyThresholds thresholds) {
        if (thresholds == null) {
            throw new IllegalArgumentException("Invalid safety thresholds.");
        }
        this.minimumSpo2 = thresholds.getMinimumSpo2();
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

        double spo2 = sample.getSpo2Percentage();
        if (spo2 < minimumSpo2) {
            return Optional.of(new SafetyViolation(SafetyParameter.SPO2, spo2, minimumSpo2));
        }
        return Optional.empty();
    }

    /**
     * Returns the minimum safe SpO2 used by this rule.
     *
     * @return the minimum SpO2 percentage
     */
    public double getMinimumSpo2() {
        return minimumSpo2;
    }
}
