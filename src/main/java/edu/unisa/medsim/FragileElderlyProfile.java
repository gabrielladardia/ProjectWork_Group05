package edu.unisa.medsim;

/**
 * FRAGILE_ELDERLY profile. Elderly subject with reduced physiological reserve and faster fatigue onset.
 *
 * <p>Contains exactly the values of the {@code case FRAGILE_ELDERLY} of the original switch
 * in {@code PatientTelemetrySimulator}, moved into its own class.</p>
 */
public class FragileElderlyProfile implements PatientProfile {

    /** Resting heart rate (BPM), from the original {@code defaultBaselineHr()}. */
    @Override
    public double getDefaultBaselineHr() {
        return 68.0;
    }

    /** Resting SpO2 (%), from the original {@code defaultBaselineSpo2()}. */
    @Override
    public double getDefaultBaselineSpo2() {
        return 98.5;
    }

    /** Same formulas as the original {@code case FRAGILE_ELDERLY} in {@code step()}. */
    @Override
    public PhysiologicalResponse computeResponse(int effectiveIntensity, boolean isResting,
                                                 double baselineHr, double baselineSpo2) {
        return new PhysiologicalResponse(
                baselineHr + (effectiveIntensity * 6.5),            // targetHr
                isResting ? 0.03 : 0.05,                            // hrAdaptationRate
                baselineSpo2 - (effectiveIntensity * 0.22),         // targetSpo2
                0.06,                                               // spo2AdaptationRate
                isResting ? -0.025 : (0.024 * effectiveIntensity),  // fatigueRatePerSec
                0.6);                                               // noiseAmplitude
    }
}
