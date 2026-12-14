package edu.unisa.telerehab.service.safety;

/**
 * Safety thresholds that do not depend on the executed exercise.
 *
 * <p>The maximum safe heart rate is defined for each exercise, while the other
 * monitored parameters use thresholds configured here. Keeping them in one class
 * avoids hard-coded values inside the safety rules.</p>
 *
 * <p>Instances are immutable: {@link #defaults()} returns the standard thresholds
 * and the {@code with...} methods return a copy with a different value.</p>
 *
 * @author Francesco
 */
public final class SafetyThresholds {

    /** Minimum and maximum pain score of the simulator scale. */
    public static final int MIN_PAIN_SCORE = 0;
    public static final int MAX_PAIN_SCORE = 10;

    /**
     * Default critical pain level: a pain score above 7/10 (severe pain)
     * is considered a safety violation.
     */
    public static final int DEFAULT_CRITICAL_PAIN_THRESHOLD = 7;

    private final int criticalPainThreshold;

    private SafetyThresholds(int criticalPainThreshold) {
        if (criticalPainThreshold < MIN_PAIN_SCORE || criticalPainThreshold > MAX_PAIN_SCORE) {
            throw new IllegalArgumentException("Critical pain threshold must be between "
                    + MIN_PAIN_SCORE + " and " + MAX_PAIN_SCORE + ".");
        }
        this.criticalPainThreshold = criticalPainThreshold;
    }

    /**
     * Returns the standard safety thresholds.
     *
     * @return the default thresholds
     */
    public static SafetyThresholds defaults() {
        return new SafetyThresholds(DEFAULT_CRITICAL_PAIN_THRESHOLD);
    }

    /**
     * Returns a copy of these thresholds with a different critical pain threshold.
     *
     * @param criticalPainThreshold the new threshold, on the 0..10 pain scale
     * @return the new thresholds
     * @throws IllegalArgumentException if the value is outside the pain scale
     */
    public SafetyThresholds withCriticalPainThreshold(int criticalPainThreshold) {
        return new SafetyThresholds(criticalPainThreshold);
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

    @Override
    public String toString() {
        return "SafetyThresholds[criticalPain=" + criticalPainThreshold + "/" + MAX_PAIN_SCORE + "]";
    }
}
