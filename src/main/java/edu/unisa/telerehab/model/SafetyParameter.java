package edu.unisa.telerehab.model;

/**
 * Physiological parameters monitored by the safety interlock.
 *
 * <p>Each parameter carries a readable name and its unit of measurement,
 * used to describe a {@link SafetyViolation} in the Session Monitor.</p>
 *
 * @author Francesco
 */
public enum SafetyParameter {
    /** Simulated heart rate, compared with the maximum safe value of the exercise. */
    HEART_RATE("Heart rate", " BPM"),
    /** Perceived pain score on the simulator 0..10 scale. */
    PAIN_SCORE("Pain score", "/10"),
    /** Simulated blood oxygen saturation. */
    SPO2("SpO\u2082", "%");

    private final String displayName;
    private final String unit;

    SafetyParameter(String displayName, String unit) {
        this.displayName = displayName;
        this.unit = unit;
    }

    /**
     * Returns the readable name of the parameter.
     *
     * @return the name shown to the clinician
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Returns the unit of measurement of the parameter, including the leading
     * space where needed, so that it can be appended directly to a value.
     *
     * @return the unit (e.g. " BPM", "/10", "%")
     */
    public String getUnit() {
        return unit;
    }
}
