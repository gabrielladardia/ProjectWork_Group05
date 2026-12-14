package edu.unisa.telerehab.service.safety;

/**
 * Safety thresholds that do not depend on the executed exercise.
 *
 * <p>The maximum safe heart rate is defined for each exercise, while the other
 * monitored parameters use thresholds configured here. Keeping them in one class
 * avoids hard-coded values inside the safety rules.</p>
 *
 * <p>Instances are immutable: {@link #defaults()} returns the standard thresholds
 * and the {@code with...} methods return a copy with a different value, keeping
 * all the other thresholds unchanged.</p>
 *
 * @author Francesco
 */
public final class SafetyThresholds {

    /** Minimum and maximum pain score of the simulator scale. */
    public static final int MIN_PAIN_SCORE = 0;
    public static final int MAX_PAIN_SCORE = 10;

    /** Minimum and maximum value of a percentage. */
    public static final double MIN_PERCENTAGE = 0.0;
    public static final double MAX_PERCENTAGE = 100.0;

    /**
     * Default critical pain level: a pain score above 7/10 (severe pain)
     * is considered a safety violation.
     */
    public static final int DEFAULT_CRITICAL_PAIN_THRESHOLD = 7;

    /**
     * Default minimum safe oxygen saturation: an SpO2 below 90% (hypoxaemia)
     * is considered a safety violation.
     */
    public static final double DEFAULT_MINIMUM_SPO2 = 90.0;

    private final int criticalPainThreshold;
    private final double minimumSpo2;

    private SafetyThresholds(int criticalPainThreshold, double minimumSpo2) {
        if (criticalPainThreshold < MIN_PAIN_SCORE || criticalPainThreshold > MAX_PAIN_SCORE) {
            throw new IllegalArgumentException("Critical pain threshold must be between "
                    + MIN_PAIN_SCORE + " and " + MAX_PAIN_SCORE + ".");
        }
        if (!Double.isFinite(minimumSpo2) || minimumSpo2 < MIN_PERCENTAGE || minimumSpo2 > MAX_PERCENTAGE) {
            throw new IllegalArgumentException("Minimum SpO2 must be a percentage between "
                    + MIN_PERCENTAGE + " and " + MAX_PERCENTAGE + ".");
        }
        this.criticalPainThreshold = criticalPainThreshold;
        this.minimumSpo2 = minimumSpo2;
    }

    /**
     * Returns the standard safety thresholds.
     *
     * @return the default thresholds
     */
    public static SafetyThresholds defaults() {
        return new SafetyThresholds(DEFAULT_CRITICAL_PAIN_THRESHOLD, DEFAULT_MINIMUM_SPO2);
    }

    /**
     * Returns a copy of these thresholds with a different critical pain threshold.
     *
     * @param criticalPainThreshold the new threshold, on the 0..10 pain scale
     * @return the new thresholds
     * @throws IllegalArgumentException if the value is outside the pain scale
     */
    public SafetyThresholds withCriticalPainThreshold(int criticalPainThreshold) {
        return new SafetyThresholds(criticalPainThreshold, minimumSpo2);
    }

    /**
     * Returns a copy of these thresholds with a different minimum safe SpO2.
     *
     * @param minimumSpo2 the new minimum oxygen saturation, as a percentage
     * @return the new thresholds
     * @throws IllegalArgumentException if the value is not a valid percentage
     */
    public SafetyThresholds withMinimumSpo2(double minimumSpo2) {
        return new SafetyThresholds(criticalPainThreshold, minimumSpo2);
    }

    /**
     * Returns the critical pain threshold: pain scores strictly greater than
     * this value are safety violations.
     *
     * @return the critical pain threshold on the 0..10 scale
     */
    public int getCriticalPainThreshold() {
        return criticalPainThreshold;
    }

    /**
     * Returns the minimum safe oxygen saturation: SpO2 values strictly lower
     * than this value are safety violations.
     *
     * @return the minimum safe SpO2 percentage
     */
    public double getMinimumSpo2() {
        return minimumSpo2;
    }

    @Override
    public String toString() {
        return "SafetyThresholds[criticalPain=" + criticalPainThreshold + "/" + MAX_PAIN_SCORE
                + ", minimumSpO2=" + minimumSpo2 + "%]";
    }
}