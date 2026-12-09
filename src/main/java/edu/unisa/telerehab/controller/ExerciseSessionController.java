package edu.unisa.telerehab.controller;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ExerciseService;
import edu.unisa.telerehab.service.ExerciseSessionService;
import edu.unisa.telerehab.view.ExerciseListCells;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.util.Duration;

/**
 * Manages the execution of a single rehabilitation exercise
 * (ExerciseSessionView.fxml): exercise and patient profile selection,
 * start of the session and real-time display of its progress.
 */
public class ExerciseSessionController {

    /** Time step (in seconds) used to advance the session at each tick. */
    private static final int TICK_SECONDS = 1;

    //Components used to configure and start the session
    @FXML private ListView<RehabilitationExercise> exerciseListView;
    @FXML private ComboBox<ClinicalProfileType> patientProfileComboBox;
    @FXML private Button startButton;

    //Components used to display the session progress
    @FXML private Label sessionExerciseLabel;
    @FXML private Label sessionStateLabel;
    @FXML private Label progressLabel;
    @FXML private ProgressBar progressBar;
    @FXML 
    private SessionMonitorController sessionMonitorController;

    private ExerciseService exerciseService;
    private ExerciseSessionService sessionService;

    /** Advances the running session every TICK_SECONDS. */
    private Timeline timeline;

    /**
     * Initializes the session view and its components.
     */
    @FXML
    private void initialize() {

        //Load available patient profiles
        patientProfileComboBox.getItems().setAll(ClinicalProfileType.values());

        //Display exercises with their parameters
        exerciseListView.setPlaceholder(new Label("No exercises available."));
        exerciseListView.setCellFactory(list -> new ExerciseListCells.RehabilitationExerciseCell());

        //Advance the session once per tick while it is running
        timeline = new Timeline(new KeyFrame(Duration.seconds(TICK_SECONDS), event -> onTick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    /**
     * Sets the shared services.
     * @param exerciseService the shared exercise service
     * @param sessionService  the shared exercise session service
     */
    /*public void setData(ExerciseService exerciseService, ExerciseSessionService sessionService) {

        if (exerciseService == null || sessionService == null) {
            throw new IllegalArgumentException("Exercise and session services are required.");
        }

        this.exerciseService = exerciseService;
        this.sessionService = sessionService;

        refreshExerciseList();
    }*/
    public void setData(ExerciseService exerciseService, ExerciseSessionService sessionService) {

        if (exerciseService == null || sessionService == null) {
            throw new IllegalArgumentException(
                    "Exercise and session services are required.");
        }

        //Unregister the monitor from the previous service
        if (this.sessionService != null) {
            this.sessionService.removeTelemetryListener(
                    sessionMonitorController);
        }

        this.exerciseService = exerciseService;
        this.sessionService = sessionService;

        //Register the Session Monitor as a telemetry observer
        this.sessionService.addTelemetryListener(
                sessionMonitorController);

        refreshExerciseList();
    }

    /**
     * Reloads the exercises from the exercise library.
     */
    public void refreshExerciseList() {
        exerciseListView.getItems().setAll(exerciseService.getAllExercises());
    }

    /**
     * Handles the start of the selected exercise.
     */
    @FXML
    private void onStartExercise() {

        //Read the selections made by the clinician
        RehabilitationExercise exercise = exerciseListView.getSelectionModel().getSelectedItem();
        ClinicalProfileType profile = patientProfileComboBox.getValue();

        if (exercise == null) {
            showWarning("Please select an exercise.");
            return;
        }

        try {

            //Create and start the session (validates the patient profile)
            ExerciseSession session = sessionService.startExercise(exercise, profile);

            sessionExerciseLabel.setText("Exercise: " + exercise.getName()
                    + " (" + profile + ")");
            setControlsDisabled(true);
            updateSessionView(session);

            timeline.play();

        } catch (IllegalArgumentException | IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }

    /**
     * Advances the running session and updates the view.
     * Stops the timer when the exercise is completed.
     */
    private void onTick() {

        sessionService.advanceSession(TICK_SECONDS);
        ExerciseSession session = sessionService.getCurrentSession();
        updateSessionView(session);

        if (session.isCompleted()) {
            timeline.stop();
            setControlsDisabled(false);
            showInformation("Exercise \"" + session.getExercise().getName() + "\" completed.");
        }
    }

    /**
     * Displays the state and progress of the session.
     * @param session the current exercise session
     */
    private void updateSessionView(ExerciseSession session) {

        String unit = session.isDurationBased() ? "s" : "reps";

        sessionStateLabel.setText("State: " + session.getState());
        progressLabel.setText("Progress: " + session.getProgress()
                + " / " + session.getTarget() + " " + unit);
        progressBar.setProgress((double) session.getProgress() / session.getTarget());
    }

    /**
     * Prevents changing the selection or starting another exercise while a session is running.
     * @param disabled true to disable the controls
     */
    private void setControlsDisabled(boolean disabled) {
        exerciseListView.setDisable(disabled);
        patientProfileComboBox.setDisable(disabled);
        startButton.setDisable(disabled);
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInformation(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }
}
