package edu.unisa.medsim;

/**
 * CARDIAC_REHAB profile. Cardiovascular patient: steep HR rise under load, delayed vagal recovery.
 *
 * <p>Contains exactly the values of the {@code case CARDIAC_REHAB} of the original switch
 * in {@code PatientTelemetrySimulator}, moved into its own class.</p>
 */
public class CardiacRehabProfile implements PatientProfile {

    /** Resting heart rate (BPM), from the original {@code defaultBaselineHr()}. */
    @Override
    public double getDefaultBaselineHr() {
        return 72.0;
    }

    /** Resting SpO2 (%), from the original {@code defaultBaselineSpo2()}. */
    @Override
    public double getDefaultBaselineSpo2() {
        return 98.5;
    }

    /** Same formulas as the original {@code case CARDIAC_REHAB} in {@code step()}. */
    @Override
    public PhysiologicalResponse computeResponse(int effectiveIntensity, boolean isResting,
                                                 double baselineHr, double baselineSpo2) {
        return new PhysiologicalResponse(
                baselineHr + (effectiveIntensity * 11.5),          // targetHr
                isResting ? 0.035 : 0.12,                          // hrAdaptationRate
                baselineSpo2 - (effectiveIntensity * 0.18),        // targetSpo2
                0.08,                                              // spo2AdaptationRate
                isResting ? -0.03 : (0.018 * effectiveIntensity),  // fatigueRatePerSec
                0.7);                                              // noiseAmplitude
    }
}
