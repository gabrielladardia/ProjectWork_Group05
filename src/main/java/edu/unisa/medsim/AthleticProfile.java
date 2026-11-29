package edu.unisa.medsim;

/**
 * ATHLETIC profile. Well-conditioned subject: moderate HR drift, stable SpO2, rapid recovery.
 *
 * <p>Contains exactly the values of the {@code case ATHLETIC} of the original switch
 * in {@code PatientTelemetrySimulator}, moved into its own class.</p>
 */
public class AthleticProfile implements PatientProfile {

    /** Resting heart rate (BPM), from the original {@code defaultBaselineHr()}. */
    @Override
    public double getDefaultBaselineHr() {
        return 58.0;
    }

    /** Resting SpO2 (%), from the original {@code defaultBaselineSpo2()}. */
    @Override
    public double getDefaultBaselineSpo2() {
        return 98.5;
    }

    /** Same formulas as the original {@code case ATHLETIC} in {@code step()}. */
    @Override
    public PhysiologicalResponse computeResponse(int effectiveIntensity, boolean isResting,
                                                 double baselineHr, double baselineSpo2) {
        return new PhysiologicalResponse(
                baselineHr + (effectiveIntensity * 8.5),           // targetHr
                isResting ? 0.10 : 0.08,                           // hrAdaptationRate
                baselineSpo2 - (effectiveIntensity * 0.05),        // targetSpo2
                0.15,                                              // spo2AdaptationRate
                isResting ? -0.06 : (0.008 * effectiveIntensity),  // fatigueRatePerSec
                0.4);                                              // noiseAmplitude
    }
}
