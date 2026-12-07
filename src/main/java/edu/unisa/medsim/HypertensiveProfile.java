package edu.unisa.medsim;

/**
 * HYPERTENSIVE profile. Hypertensive patient: elevated resting HR, exaggerated HR rise
 * under load, slow recovery after effort, normal SpO2.
 *
 * <p>Added through the extension mechanism introduced by the refactoring (US1.10):
 * a new {@link PatientProfile} implementation plus one constant in
 * {@link ClinicalProfileType}, without modifying {@code PatientTelemetrySimulator}.</p>
 *
 * <p>The simulator does not model blood pressure, so hypertension is represented
 * through heart rate behaviour and recovery. Values were chosen by comparison with the
 * existing profiles (see T1.11.1); they are not clinically validated.</p>
 */
public class HypertensiveProfile implements PatientProfile {

    /** Resting heart rate (BPM): the highest among all profiles (sympathetic overactivity). */
    @Override
    public double getDefaultBaselineHr() {
        return 80.0;
    }

    /** Resting SpO2 (%): normal, hypertension does not affect respiratory function. */
    @Override
    public double getDefaultBaselineSpo2() {
        return 98.0;
    }

    /** HR rises quickly under load and recovers slowly at rest; SpO2 drops only slightly. */
    @Override
    public PhysiologicalResponse computeResponse(int effectiveIntensity, boolean isResting,
                                                 double baselineHr, double baselineSpo2) {
        return new PhysiologicalResponse(
                baselineHr + (effectiveIntensity * 10.5),          // targetHr
                isResting ? 0.04 : 0.10,                           // hrAdaptationRate
                baselineSpo2 - (effectiveIntensity * 0.12),        // targetSpo2
                0.10,                                              // spo2AdaptationRate
                isResting ? -0.035 : (0.015 * effectiveIntensity), // fatigueRatePerSec
                0.7);                                              // noiseAmplitude
    }
}
