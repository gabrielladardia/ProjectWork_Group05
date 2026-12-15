/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.controller;

import edu.unisa.medsim.TelemetrySample;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import edu.unisa.telerehab.service.TelemetryListener;
import javafx.application.Platform;
import javafx.scene.layout.VBox;
import edu.unisa.telerehab.model.SafetyViolation;
import java.util.List;
import java.util.stream.Collectors;
import edu.unisa.telerehab.service.SafetySessionListener;

/**
 * Manages the visualization of physiological telemetry
 * in the Session Monitor.
 *
 */
public class SessionMonitorController implements TelemetryListener, SafetySessionListener {

    @FXML
    private Label heartRateLabel;

    @FXML
    private Label spo2Label;

    @FXML
    private Label fatigueLabel;

    @FXML
    private Label painLabel;
    
    @FXML
    private VBox safetyAlertBox;

    @FXML
    private Label safetyAlertDetailsLabel;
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
    /**
     * Receives new telemetry samples from the session service
     * and updates the monitor on the JavaFX Application Thread.
     *
     * @param sample the new telemetry sample
     */
    @Override
    public void onTelemetryUpdate(TelemetrySample sample) {

        if (Platform.isFxApplicationThread()) {
            updateTelemetry(sample);
        } else {
            Platform.runLater(() -> updateTelemetry(sample));
        }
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
    /**
     * Executes an action on the JavaFX Application Thread.
     *
     * @param action the action to execute
     */
    private void runOnFxThread(Runnable action) {

        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
    /**
     * Displays the safety alert with the detected violation details.
     *
     * @param details the safety violation information
     */
    public void showSafetyAlert(String details) {

        runOnFxThread(() -> {
            safetyAlertDetailsLabel.setText(details);
            safetyAlertBox.setManaged(true);
            safetyAlertBox.setVisible(true);
        });
    }
   /**
    * Hides the safety alert and clears its details.
     */
    public void hideSafetyAlert() {

        runOnFxThread(() -> {
            safetyAlertBox.setVisible(false);
            safetyAlertBox.setManaged(false);
            safetyAlertDetailsLabel.setText("");
        });
    }
    /**
     * Receives the safety violations that caused the session to enter the
     * Safety-Paused state.
     *
     * @param violations the detected safety violations
     */
    @Override
    public void onSafetyPaused(List<SafetyViolation> violations) {

        String details = violations.stream()
                .map(SafetyViolation::getDescription)
                .collect(Collectors.joining("\n"));

        showSafetyAlert(details);
    }
    /**
    * Clears the safety alert when the safety pause ends.
    */
    @Override
    public void onSafetyPauseEnded() {

       hideSafetyAlert();
   }
}