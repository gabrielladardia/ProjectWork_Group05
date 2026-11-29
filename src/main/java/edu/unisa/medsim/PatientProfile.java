package edu.unisa.medsim;

/**
 * Physiological behaviour of one kind of patient (Strategy pattern).
 *
 * <p>Each kind of patient (athletic, cardiac rehab, ...) is a class implementing this
 * interface. The simulator only depends on this interface, so a new kind of patient
 * (e.g. HYPERTENSIVE) is added by writing a new class, without modifying the simulator
 * (Open/Closed Principle).</p>
 */
public interface PatientProfile {

    /**
     * Resting heart rate used when no custom baseline is given.
     * Replaces the switch in the original {@code defaultBaselineHr()}.
     *
     * @return resting heart rate in BPM
     */
    double getDefaultBaselineHr();

    /**
     * Resting oxygen saturation used when no custom baseline is given.
     * Replaces the COPD ternary in the original {@code defaultBaselineSpo2()}.
     *
     * @return resting SpO2 percentage
     */
    double getDefaultBaselineSpo2();

    /**
     * Computes how the patient responds to the current workload.
     * Replaces one case of the original switch in {@code step()}.
     *
     * @param effectiveIntensity workload intensity on a 0..10 scale (already 0 when resting)
     * @param isResting          {@code true} if the patient is in a recovery/pause phase
     * @param baselineHr         resting heart rate of the simulated patient (BPM)
     * @param baselineSpo2       resting SpO2 of the simulated patient (%)
     * @return the six parameters used by the simulator for this time step
     */
    PhysiologicalResponse computeResponse(int effectiveIntensity, boolean isResting,
                                          double baselineHr, double baselineSpo2);
}
