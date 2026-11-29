package edu.unisa.medsim;

/**
 * Immutable container for the six values that a {@link PatientProfile} gives to the
 * simulator for one time step.
 *
 * <p>These are exactly the six local variables that each case of the original switch
 * in {@code PatientTelemetrySimulator.step()} computed. A Java method can return only
 * one value, so they are grouped in this object.</p>
 */
public final class PhysiologicalResponse {

    /** Heart rate (BPM) that the patient tends to reach under the current workload. */
    private final double targetHr;

    /** How fast the heart rate moves toward its target (per second). */
    private final double hrAdaptationRate;

    /** Oxygen saturation (%) that the patient tends to reach under the current workload. */
    private final double targetSpo2;

    /** How fast the SpO2 moves toward its target (per second). */
    private final double spo2AdaptationRate;

    /** Fatigue change per second (positive while exercising, negative while resting). */
    private final double fatigueRatePerSec;

    /** Amplitude of the random noise added to the heart rate. */
    private final double noiseAmplitude;

    /**
     * Creates a new response.
     *
     * @param targetHr           target heart rate (BPM)
     * @param hrAdaptationRate   heart rate adaptation rate (1/s)
     * @param targetSpo2         target SpO2 (%)
     * @param spo2AdaptationRate SpO2 adaptation rate (1/s)
     * @param fatigueRatePerSec  fatigue change per second
     * @param noiseAmplitude     heart rate noise amplitude
     */
    public PhysiologicalResponse(double targetHr, double hrAdaptationRate, double targetSpo2,
                                 double spo2AdaptationRate, double fatigueRatePerSec,
                                 double noiseAmplitude) {
        this.targetHr = targetHr;
        this.hrAdaptationRate = hrAdaptationRate;
        this.targetSpo2 = targetSpo2;
        this.spo2AdaptationRate = spo2AdaptationRate;
        this.fatigueRatePerSec = fatigueRatePerSec;
        this.noiseAmplitude = noiseAmplitude;
    }

    public double getTargetHr() {
        return targetHr;
    }

    public double getHrAdaptationRate() {
        return hrAdaptationRate;
    }

    public double getTargetSpo2() {
        return targetSpo2;
    }

    public double getSpo2AdaptationRate() {
        return spo2AdaptationRate;
    }

    public double getFatigueRatePerSec() {
        return fatigueRatePerSec;
    }

    public double getNoiseAmplitude() {
        return noiseAmplitude;
    }
}
