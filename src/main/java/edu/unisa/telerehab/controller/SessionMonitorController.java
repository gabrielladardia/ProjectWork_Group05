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
    
    @FXML
    private Label currentViolationsLabel;

    @FXML
    private Label safetyStatusLabel;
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
            currentViolationsLabel.setText(details);

            currentViolationsLabel.getStyleClass().remove("safety-recovered");

            safetyStatusLabel.setText("Session remains safety-paused.");

            safetyAlertBox.setManaged(true);
            safetyAlertBox.setVisible(true);
        });
    }
    public void hideSafetyAlert() {

        runOnFxThread(() -> {

            safetyAlertBox.setVisible(false);
            safetyAlertBox.setManaged(false);

            safetyAlertDetailsLabel.setText("");
            currentViolationsLabel.setText("");
            safetyStatusLabel.setText("");

            currentViolationsLabel.getStyleClass()
                    .remove("safety-recovered");
        });
    }
    /**
     * Formats safety violations for display in the monitor.
     *
     * @param violations the safety violations to display
     * @return the formatted descriptions
     */
    private String formatViolations(List<SafetyViolation> violations) {
        return violations.stream()
                .map(SafetyViolation::getDescription)
                .collect(Collectors.joining("\n"));
    }
    /**
     * Receives the safety violations that caused the session to enter the
     * Safety-Paused state.
     *
     * @param violations the detected safety violations
     */
    @Override
    public void onSafetyPaused(List<SafetyViolation> violations) {
        showSafetyAlert(formatViolations(violations));
    }        
    
    /**
     * Updates the current safety violations during recovery, preserving the
     * original cause of the safety pause.
     *
     * @param violations the currently detected violations
     */
    @Override
    public void onSafetyViolationsUpdated(
            List<SafetyViolation> violations) {

        String details = formatViolations(violations);
        boolean recovered = violations.isEmpty();

        runOnFxThread(() -> {

            if (!safetyAlertBox.isVisible()) {
                return;
            }

            currentViolationsLabel.getStyleClass()
                    .remove("safety-recovered");

            if (recovered) {

                currentViolationsLabel.setText(
                        "No current safety violations.");

                currentViolationsLabel.getStyleClass()
                        .add("safety-recovered");

                safetyStatusLabel.setText(
                        "Awaiting clinician confirmation to resume.");

            } else {

                currentViolationsLabel.setText(details);

                safetyStatusLabel.setText(
                        "Session remains safety-paused.");
            }
        });
    }
    /**
    * Clears the safety alert when the safety pause ends.
    */
    @Override
    public void onSafetyPauseEnded() {

       hideSafetyAlert();
   }
}