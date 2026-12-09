/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.controller;

import edu.unisa.medsim.TelemetrySample;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * Manages the visualization of physiological telemetry
 * in the Session Monitor.
 *
 */
public class SessionMonitorController {

    @FXML
    private Label heartRateLabel;

    @FXML
    private Label spo2Label;

    @FXML
    private Label fatigueLabel;

    @FXML
    private Label painLabel;

    /**
     * Updates the physiological parameters displayed
     * in the Session Monitor.
     *
     * @param sample the latest telemetry sample
     */
    public void updateTelemetry(TelemetrySample sample) {

        if (sample == null) {
            return;
        }

        heartRateLabel.setText(
                String.format(Locale.US, "%.1f BPM", sample.getHeartRateBpm()));

        spo2Label.setText(
                String.format(Locale.US, "%.1f %%", sample.getSpo2Percentage()));

        fatigueLabel.setText(
                String.format(Locale.US, "%.2f", sample.getFatigueIndex()));

        painLabel.setText(
                String.format("%d / 10", sample.getPainScore()));
    }

    /**
     * Clears the previously displayed telemetry values.
     */
    public void resetMonitor() {
        heartRateLabel.setText("-- BPM");
        spo2Label.setText("-- %");
        fatigueLabel.setText("--");
        painLabel.setText("-- / 10");
    }
}