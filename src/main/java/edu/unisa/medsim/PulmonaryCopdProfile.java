package edu.unisa.medsim;

/**
 * PULMONARY_COPD profile. Pulmonary patient prone to exertional desaturation (SpO2 drop) and dyspnea.
 *
 * <p>Contains exactly the values of the {@code case PULMONARY_COPD} of the original switch
 * in {@code PatientTelemetrySimulator}, moved into its own class.</p>
 */
public class PulmonaryCopdProfile implements PatientProfile {

    /** Resting heart rate (BPM), from the original {@code defaultBaselineHr()}. */
    @Override
    public double getDefaultBaselineHr() {
        return 78.0;
    }

    /** Resting SpO2 (%), from the original {@code defaultBaselineSpo2()}. */
    @Override
    public double getDefaultBaselineSpo2() {
        return 95.0;
    }

    /** Same formulas as the original {@code case PULMONARY_COPD} in {@code step()}. */
    @Override
    public PhysiologicalResponse computeResponse(int effectiveIntensity, boolean isResting,
                                                 double baselineHr, double baselineSpo2) {
        return new PhysiologicalResponse(
                baselineHr + (effectiveIntensity * 9.5),           // targetHr
                isResting ? 0.045 : 0.09,                          // hrAdaptationRate
                baselineSpo2 - (effectiveIntensity * 0.75),        // targetSpo2
                isResting ? 0.04 : 0.07,                           // spo2AdaptationRate
                isResting ? -0.03 : (0.020 * effectiveIntensity),  // fatigueRatePerSec
                0.8);                                              // noiseAmplitude
    }
}
