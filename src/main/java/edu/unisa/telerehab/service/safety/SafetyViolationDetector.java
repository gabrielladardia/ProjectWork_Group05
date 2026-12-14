package edu.unisa.telerehab.service.safety;

import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.List;

/**
 * Detects the safety violations present in a telemetry sample.
 *
 * <p>This is the contract shared between safety detection (US2.01-US2.03)
 * and session management (US2.04 automatic safety pause, US2.06 resumption check):</p>
 * <ul>
 *   <li>an <b>empty list</b> means that no violation is present;</li>
 *   <li>a <b>non-empty list</b> contains every violation found in the sample,
 *       so simultaneous violations are reported together.</li>
 * </ul>
 *
 * <p>The detector does not depend on the session state: it evaluates samples
 * generated while the session is running and recovery samples generated while
 * it is safety-paused in the same way. It never pauses or resumes the session
 * by itself.</p>
 *
 * <p>Being a functional interface, it can be replaced by a lambda in tests,
 * e.g. {@code (sample, exercise) -> List.of(violation)}.</p>
 *
 * @author Francesco
 */
@FunctionalInterface
public interface SafetyViolationDetector {

    /**
     * Evaluates a telemetry sample for the given exercise.
     *
     * @param sample   the telemetry sample to evaluate
     * @param exercise the exercise currently executed
     * @return the list of detected violations, never null; empty if the sample is safe
     * @throws IllegalArgumentException if the sample or the exercise is null
     */
    List<SafetyViolation> evaluate(TelemetrySample sample, RehabilitationExercise exercise);
}
