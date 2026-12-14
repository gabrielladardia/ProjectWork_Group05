package edu.unisa.telerehab.model;

import java.util.Locale;
import java.util.Objects;

/**
 * A safety violation detected on a telemetry sample.
 *
 * <p>A violation records which physiological parameter is outside its safe range,
 * the value measured in the sample and the safety threshold that was crossed.
 * Instances are immutable: they are produced by the safety detection component
 * and consumed by the session management (Safety-Paused state) and by the
 * Safety Alert shown in the Session Monitor.</p>
 *
 * @author Francesco
 */
public final class SafetyViolation {

    private final SafetyParameter parameter;
    private final double measuredValue;
    private final double threshold;

    /**
     * Creates a new safety violation.
     *
     * @param parameter     the violated physiological parameter
     * @param measuredValue the value measured in the telemetry sample
     * @param threshold     the safety threshold that was crossed
     * @throws IllegalArgumentException if the parameter is null or a value is not a finite number
     */
    public SafetyViolation(SafetyParameter parameter, double measuredValue, double threshold) {
        if (parameter == null) {
            throw new IllegalArgumentException("Invalid safety parameter.");
        }
        if (!Double.isFinite(measuredValue)) {
            throw new IllegalArgumentException("Invalid measured value.");
        }
        if (!Double.isFinite(threshold)) {
            throw new IllegalArgumentException("Invalid safety threshold.");
        }
        this.parameter = parameter;
        this.measuredValue = measuredValue;
        this.threshold = threshold;
    }

    public SafetyParameter getParameter() {
        return parameter;
    }

    public double getMeasuredValue() {
        return measuredValue;
    }

    public double getThreshold() {
        return threshold;
    }

    /**
     * Returns a readable description of the violation, for the Safety Alert.
     * Example: {@code "Heart rate: 155 BPM (safety threshold: 140 BPM)"}.
     *
     * @return the description of the violation
     */
    public String getDescription() {
        return String.format("%s: %s%s (safety threshold: %s%s)",
                parameter.getDisplayName(),
                formatValue(measuredValue), parameter.getUnit(),
                formatValue(threshold), parameter.getUnit());
    }

    /**
     * Formats a value with at most one decimal digit, omitting ".0" for whole numbers.
     */
    private static String formatValue(double value) {
        String formatted = String.format(Locale.ROOT, "%.1f", value);
        return formatted.endsWith(".0")
                ? formatted.substring(0, formatted.length() - 2)
                : formatted;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SafetyViolation)) {
            return false;
        }
        SafetyViolation other = (SafetyViolation) obj;
        return parameter == other.parameter
                && Double.compare(measuredValue, other.measuredValue) == 0
                && Double.compare(threshold, other.threshold) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(parameter, measuredValue, threshold);
    }

    @Override
    public String toString() {
        return "SafetyViolation[" + getDescription() + "]";
    }
}
