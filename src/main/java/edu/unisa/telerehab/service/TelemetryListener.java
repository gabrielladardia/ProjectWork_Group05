package edu.unisa.telerehab.service;

import edu.unisa.medsim.TelemetrySample;

/**
 * Receives the physiological telemetry generated during an exercise session
 * (Observer pattern). Implemented by the components that display or analyse
 * telemetry, such as the Session Monitor.
 */
@FunctionalInterface
public interface TelemetryListener {

    /**
     * Called every time a new telemetry sample is available.
     *
     * @param sample the new telemetry sample (heart rate, SpO2, fatigue index, pain score)
     */
    void onTelemetryUpdate(TelemetrySample sample);
}
