package edu.unisa.medsim;

/**
 * Defines the clinical behavioral classes supported by the telemetry simulator.
 * Each constant is linked to the class that implements its behaviour.
 * To add a new kind of patient: write a new {@link PatientProfile} class and add one
 * constant here. The simulator does not change.
 */
public enum ClinicalProfileType {
    /** Well-conditioned subject: moderate HR drift, stable SpO2, rapid recovery. */
    ATHLETIC(new AthleticProfile()),

    /** Cardiovascular patient: steep HR rise under load, delayed vagal recovery. */
    CARDIAC_REHAB(new CardiacRehabProfile()),

    /** Elderly subject with reduced physiological reserve and faster fatigue onset. */
    FRAGILE_ELDERLY(new FragileElderlyProfile()),

    /** Pulmonary patient prone to exertional desaturation (SpO2 drop) and dyspnea. */
    PULMONARY_COPD(new PulmonaryCopdProfile()),

    /** Hypertensive patient: elevated resting HR, exaggerated HR rise under load, slow recovery. */
    HYPERTENSIVE(new HypertensiveProfile());

    private final PatientProfile profile;

    ClinicalProfileType(PatientProfile profile) {
        this.profile = profile;
    }

    /** @return the class that implements the behaviour of this kind of patient */
    public PatientProfile getProfile() {
        return profile;
    }
}
