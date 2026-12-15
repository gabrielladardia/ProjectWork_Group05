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
import javafx.application.Platform;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.service.ExerciseSessionService;
import java.util.Locale;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.service.ProtocolSessionService;
import javafx.scene.layout.VBox;
import java.util.concurrent.atomic.AtomicReference;
import edu.unisa.telerehab.model.SafetyViolation;
import edu.unisa.telerehab.model.SafetyParameter;
import java.util.List;
/**
 * 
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
    * Verifies that the monitor receives telemetry automatically
    * from the session service through the Observer pattern.
    */
   @Test
   void testAutomaticTelemetryUpdates() throws Exception {

       runWithMonitor(loader -> {

           SessionMonitorController controller =
                   loader.getController();

           ExerciseSessionService service
                   = new ExerciseSessionService(
                           ExerciseSessionService.DEFAULT_SEED,
                           (sample, exercise) -> List.of());

           RehabilitationExercise exercise =
                   new RehabilitationExercise(
                           "Squat", "Leg",
                           30, null, IntensityLevel.HIGH, 120);

           //Register the monitor as a telemetry observer
           service.addTelemetryListener(controller);

           //Start the exercise and verify initial telemetry
           service.startExercise(
                   exercise, ClinicalProfileType.ATHLETIC);

           TelemetrySample initialSample =
                   service.getCurrentTelemetry();

           assertNotNull(initialSample);
           assertSampleDisplayed(loader, initialSample);

           //Advance the simulation and verify updated telemetry
           service.advanceSession(5);

           TelemetrySample updatedSample =
                   service.getCurrentTelemetry();

           assertNotNull(updatedSample);
           assertEquals(5, updatedSample.getElapsedSeconds());

           assertSampleDisplayed(loader, updatedSample);
       });
   }

    //Verifies telemetry updates during protocol execution
    @Test
    void testMonitorDuringProtocolExecution() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller = loader.getController();
            ExerciseSessionService exerciseService
                    = new ExerciseSessionService(
                            ExerciseSessionService.DEFAULT_SEED,
                            (sample, exercise) -> List.of());

            ProtocolSessionService protocolService = new ProtocolSessionService(exerciseService);

            exerciseService.addTelemetryListener(controller);

            protocolService.startProtocol(createProtocol());
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());

            protocolService.advanceSession(5);
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());

            protocolService.advanceSession(25);

            assertEquals("Squat", exerciseService.getCurrentSession().getExercise().getName());
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());

            protocolService.advanceSession(5);

            assertEquals(35, exerciseService.getCurrentTelemetry().getElapsedSeconds());
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());
        });
    }

    //Verifies monitor continuity after skipping an exercise
    @Test
    void testMonitorAfterExerciseSkip() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller = loader.getController();
            ExerciseSessionService exerciseService
                    = new ExerciseSessionService(
                            ExerciseSessionService.DEFAULT_SEED,
                            (sample, exercise) -> List.of());
            ProtocolSessionService protocolService = new ProtocolSessionService(exerciseService);

            exerciseService.addTelemetryListener(controller);

            protocolService.startProtocol(createProtocol());
            protocolService.advanceSession(5);

            TelemetrySample beforeSkip = exerciseService.getCurrentTelemetry();
            assertSampleDisplayed(loader, beforeSkip);

            protocolService.skipCurrentExercise();

            assertSampleDisplayed(loader, beforeSkip);
            assertEquals("Squat", exerciseService.getCurrentSession().getExercise().getName());

            protocolService.advanceSession(1);

            assertEquals(6, exerciseService.getCurrentTelemetry().getElapsedSeconds());
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());
        });
    }

    //Verifies monitor continuity after removing an upcoming exercise
    @Test
    void testMonitorAfterExerciseRemoval() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller = loader.getController();
            ExerciseSessionService exerciseService
                    = new ExerciseSessionService(
                            ExerciseSessionService.DEFAULT_SEED,
                            (sample, exercise) -> List.of());
            ProtocolSessionService protocolService = new ProtocolSessionService(exerciseService);

            exerciseService.addTelemetryListener(controller);

            protocolService.startProtocol(createProtocol());
            protocolService.advanceSession(5);

            TelemetrySample beforeRemoval = exerciseService.getCurrentTelemetry();

            protocolService.removeUpcomingExercise(1);

            assertSampleDisplayed(loader, beforeRemoval);

            protocolService.advanceSession(25);

            assertEquals("Walking", exerciseService.getCurrentSession().getExercise().getName());
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());

            protocolService.advanceSession(1);

            assertEquals(31, exerciseService.getCurrentTelemetry().getElapsedSeconds());
            assertSampleDisplayed(loader, exerciseService.getCurrentTelemetry());
        });
    }
    @Test
    void testSafetyAlertInitiallyHidden() throws Exception {

        runWithMonitor(loader -> {

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertFalse(alertBox.isVisible());
            assertFalse(alertBox.isManaged());
        });
    }
    
    @Test
    void testShowSafetyAlert() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller =
                    loader.getController();

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            String details = "Heart Rate: 142 BPM | Maximum: 120 BPM\n"
                    + "SpO2: 88% | Minimum: 90%";

            controller.showSafetyAlert(details);

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            assertEquals(details,
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }
    @Test
    void testHideSafetyAlert() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller =
                    loader.getController();

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            controller.showSafetyAlert("Heart Rate violation");
            controller.hideSafetyAlert();

            assertFalse(alertBox.isVisible());
            assertFalse(alertBox.isManaged());

            assertEquals("",
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }
    @Test
    void testSafetyAlertPersistsDuringTelemetryUpdate() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller =
                    loader.getController();

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            String details = "Heart Rate: 142 BPM | Maximum: 120 BPM";

            controller.showSafetyAlert(details);

            TelemetrySample sample = new TelemetrySample(
                    10, 95.0, 98.0, 3.25, 2);

            controller.updateTelemetry(sample);

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            assertEquals(details,
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }
    @Test
    void testSafetyAlertFromNonFxThread() throws Exception {

        AtomicReference<FXMLLoader> loaderRef
                = new AtomicReference<>();

        runWithMonitor(loader -> loaderRef.set(loader));

        FXMLLoader loader = loaderRef.get();

        SessionMonitorController controller
                = loader.getController();

        assertFalse(Platform.isFxApplicationThread());

        controller.showSafetyAlert("Heart Rate violation");

        FutureTask<Void> verification = new FutureTask<>(() -> {

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            assertEquals("Heart Rate violation",
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            return null;
        });

        Platform.runLater(verification);

        verification.get(10, TimeUnit.SECONDS);
        controller.hideSafetyAlert();

        FutureTask<Void> hideVerification = new FutureTask<>(() -> {

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertFalse(alertBox.isVisible());
            assertFalse(alertBox.isManaged());

            assertEquals("",
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            return null;
        });

        Platform.runLater(hideVerification);

        hideVerification.get(10, TimeUnit.SECONDS);
    }
    @Test
    void testOnSafetyPausedWithSingleViolation() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            SafetyViolation violation = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            controller.onSafetyPaused(List.of(violation));

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            assertEquals(
                    "Heart rate: 155 BPM (safety threshold: 140 BPM)",
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }
    @Test
    void testOnSafetyPausedWithMultipleViolations() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            List<SafetyViolation> violations = List.of(
                    new SafetyViolation(
                            SafetyParameter.HEART_RATE, 155, 140),
                    new SafetyViolation(
                            SafetyParameter.SPO2, 88, 90),
                    new SafetyViolation(
                            SafetyParameter.PAIN_SCORE, 9, 8)
            );

            controller.onSafetyPaused(violations);

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            String expected
                    = "Heart rate: 155 BPM (safety threshold: 140 BPM)\n"
                    + "SpO\u2082: 88% (safety threshold: 90%)\n"
                    + "Pain score: 9/10 (safety threshold: 8/10)";

            assertEquals(expected,
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }

    @Test
    void testSafetyAlertPersistsAfterTelemetryRecovery() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            SafetyViolation violation = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            controller.onSafetyPaused(List.of(violation));

            TelemetrySample recoveredSample = new TelemetrySample(
                    10, 95.0, 98.0, 3.25, 2);

            controller.onTelemetryUpdate(recoveredSample);

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            assertEquals(
                    violation.getDescription(),
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }
    @Test
    void testOnSafetyPauseEnded() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            SafetyViolation violation = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            controller.onSafetyPaused(List.of(violation));

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            assertTrue(alertBox.isVisible());

            controller.onSafetyPauseEnded();

            assertFalse(alertBox.isVisible());
            assertFalse(alertBox.isManaged());

            assertEquals("",
                    getLabelText(loader, "safetyAlertDetailsLabel"));
        });
    }
    @Test
    void testInitialAndCurrentViolations() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            SafetyViolation violation = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            controller.onSafetyPaused(List.of(violation));

            assertEquals(violation.getDescription(),
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            assertEquals(violation.getDescription(),
                    getLabelText(loader, "currentViolationsLabel"));
        });
    }
    @Test
    void testCurrentViolationsUpdate() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            SafetyViolation initial = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            SafetyViolation current = new SafetyViolation(
                    SafetyParameter.SPO2, 88, 90);

            controller.onSafetyPaused(List.of(initial));
            controller.onSafetyViolationsUpdated(List.of(current));

            assertEquals(initial.getDescription(),
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            assertEquals(current.getDescription(),
                    getLabelText(loader, "currentViolationsLabel"));
        });
    }
    @Test
    void testAlertRemainsVisibleAfterRecovery() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            SafetyViolation initial = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            controller.onSafetyPaused(List.of(initial));
            controller.onSafetyViolationsUpdated(List.of());

            assertTrue(alertBox.isVisible());
            assertTrue(alertBox.isManaged());

            assertEquals(initial.getDescription(),
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            assertEquals("No current safety violations.",
                    getLabelText(loader, "currentViolationsLabel"));

            assertEquals("Awaiting clinician confirmation to resume.",
                    getLabelText(loader, "safetyStatusLabel"));
        });
    }
    @Test
    void testNewViolationAfterRecovery() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            SafetyViolation initial = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            SafetyViolation current = new SafetyViolation(
                    SafetyParameter.SPO2, 88, 90);

            controller.onSafetyPaused(List.of(initial));
            controller.onSafetyViolationsUpdated(List.of());
            controller.onSafetyViolationsUpdated(List.of(current));

            Label currentLabel = (Label) loader.getNamespace()
                    .get("currentViolationsLabel");

            assertEquals(initial.getDescription(),
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            assertEquals(current.getDescription(),
                    currentLabel.getText());

            assertFalse(currentLabel.getStyleClass()
                    .contains("safety-recovered"));

            assertEquals("Session remains safety-paused.",
                    getLabelText(loader, "safetyStatusLabel"));
        });
    }
    @Test
    void testClearSafetyAlertAfterPauseEnds() throws Exception {

        runWithMonitor(loader -> {

            SessionMonitorController controller
                    = loader.getController();

            VBox alertBox = (VBox) loader.getNamespace()
                    .get("safetyAlertBox");

            SafetyViolation violation = new SafetyViolation(
                    SafetyParameter.HEART_RATE, 155, 140);

            controller.onSafetyPaused(List.of(violation));
            controller.onSafetyViolationsUpdated(List.of());
            controller.onSafetyPauseEnded();

            assertFalse(alertBox.isVisible());
            assertFalse(alertBox.isManaged());

            assertEquals("",
                    getLabelText(loader, "safetyAlertDetailsLabel"));

            assertEquals("",
                    getLabelText(loader, "currentViolationsLabel"));

            assertEquals("",
                    getLabelText(loader, "safetyStatusLabel"));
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
    /**
    * Verifies that the displayed values match
    * the telemetry generated by the simulator.
    */
    private void assertSampleDisplayed(
           FXMLLoader loader, TelemetrySample sample) {

       assertValues(loader,
               String.format(Locale.US, "%.1f BPM",
                       sample.getHeartRateBpm()),

               String.format(Locale.US, "%.1f %%",
                       sample.getSpo2Percentage()),

               String.format(Locale.US, "%.2f",
                       sample.getFatigueIndex()),

               String.format(Locale.US, "%d / 10",
                       sample.getPainScore()));
   }
    private TherapyProtocol createProtocol() {

        TherapyProtocol protocol = new TherapyProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);

        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Knee Extension", "Knee", 30, null, IntensityLevel.MEDIUM, 120)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Squat", "Leg", 40, null, IntensityLevel.HIGH, 130)));
        protocol.addExercise(new ProtocolExercise(new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110)));

        return protocol;
    }

   }