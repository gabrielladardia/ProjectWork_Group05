/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.controller;

import edu.unisa.medsim.TelemetrySample;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the visualization and update of physiological
 * parameters in the Session Monitor.
 *
 */
@EnabledIfSystemProperty(
        named = "javafx.ui.tests", matches = "true")
class SessionMonitorControllerTest {

    /**
     * Initializes the JavaFX toolkit before running
     * the graphical tests.
     */
    @BeforeAll
    static void initializeJavaFX() throws Exception {

        CountDownLatch latch = new CountDownLatch(1);

        Platform.startup(() -> {
            Platform.setImplicitExit(false);
            latch.countDown();
        });

        assertTrue(latch.await(10, TimeUnit.SECONDS),
                "JavaFX initialization timed out.");
    }

    @Test
    void testInitialMonitorValues() throws Exception {

        runWithMonitor(loader -> {

            assertValues(loader,
                    "-- BPM", "-- %", "--", "-- / 10");
        });
    }

    @Test
    void testUpdateTelemetry() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller =
                    loader.getController();

            TelemetrySample sample = new TelemetrySample(
                    10, 86.4, 98.2, 3.25, 2);

            controller.updateTelemetry(sample);

            assertValues(loader,
                    "86.4 BPM", "98.2 %", "3.25", "2 / 10");
        });
    }

    @Test
    void testConsecutiveTelemetryUpdates() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller =
                    loader.getController();

            TelemetrySample firstSample = new TelemetrySample(
                    10, 86.4, 98.2, 3.25, 2);

            TelemetrySample secondSample = new TelemetrySample(
                    11, 92.5, 97.8, 4.50, 3);

            controller.updateTelemetry(firstSample);

            assertValues(loader,
                    "86.4 BPM", "98.2 %", "3.25", "2 / 10");

            controller.updateTelemetry(secondSample);

            assertValues(loader,
                    "92.5 BPM", "97.8 %", "4.50", "3 / 10");
        });
    }

    @Test
    void testResetMonitor() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller =
                    loader.getController();

            TelemetrySample sample = new TelemetrySample(
                    10, 86.4, 98.2, 3.25, 2);

            controller.updateTelemetry(sample);
            controller.resetMonitor();

            assertValues(loader,
                    "-- BPM", "-- %", "--", "-- / 10");
        });
    }

    /**
     * Loads a new Session Monitor and executes the test
     * on the JavaFX Application Thread.
     */
    private void runWithMonitor(
            Consumer<FXMLLoader> test) throws Exception {

        FutureTask<Void> task = new FutureTask<>(() -> {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/edu/unisa/telerehab/view/"
                            + "SessionMonitorView.fxml"));

            loader.load();

            test.accept(loader);

            return null;
        });

        Platform.runLater(task);

        task.get(10, TimeUnit.SECONDS);
    }

    /**
     * Verifies the text displayed by the four telemetry labels.
     */
    private void assertValues(FXMLLoader loader,
            String heartRate, String spo2,
            String fatigue, String pain) {

        assertEquals(heartRate,
                getLabelText(loader, "heartRateLabel"));

        assertEquals(spo2,
                getLabelText(loader, "spo2Label"));

        assertEquals(fatigue,
                getLabelText(loader, "fatigueLabel"));

        assertEquals(pain,
                getLabelText(loader, "painLabel"));
    }

    /**
     * Retrieves the displayed text of a label
     * using its FXML identifier.
     */
    private String getLabelText(
            FXMLLoader loader, String id) {

        Label label = (Label) loader.getNamespace().get(id);

        assertNotNull(label, "Missing FXML label: " + id);

        return label.getText();
    }
}