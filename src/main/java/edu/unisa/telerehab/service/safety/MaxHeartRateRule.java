package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyParameter;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.Optional;

/**
 * Safety rule on the maximum heart rate (US2.01).
 *
 * <p>Compares the simulated heart rate of a telemetry sample with the maximum
 * safe heart rate defined for the current exercise. A violation is reported only
 * when the heart rate is strictly greater than the threshold: a value equal to
 * the maximum safe heart rate is still considered safe.</p>
 *
 * <p>The rule is stateless, so it evaluates recovery samples generated during a
 * safety pause in the same way as samples generated while the exercise is running.</p>
 *
 * @author Francesco
 */
public class MaxHeartRateRule implements SafetyRule {

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException if the sample or the exercise is null,
     *                                  or if the exercise has no maximum safe heart rate
     */
    @Override
    public Optional<SafetyViolation> evaluate(TelemetrySample sample, RehabilitationExercise exercise) {
        if (sample == null) {
            throw new IllegalArgumentException("Invalid telemetry sample.");
        }
        if (exercise == null) {
            throw new IllegalArgumentException("Invalid exercise.");
        }
        Integer maxSafeHeartRate = exercise.getMaxSafeHeartRate();
        if (maxSafeHeartRate == null) {
            throw new IllegalArgumentException("The exercise has no maximum safe heart rate.");
        }

        double heartRate = sample.getHeartRateBpm();
        if (heartRate > maxSafeHeartRate) {
            return Optional.of(new SafetyViolation(SafetyParameter.HEART_RATE, heartRate, maxSafeHeartRate));
        }
        return Optional.empty();
    }
}
