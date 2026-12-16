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
import edu.unisa.telerehab.model.SessionState;
import javafx.scene.control.ButtonType;

/**
 * Manages the execution of a single rehabilitation exercise
 * (ExerciseSessionView.fxml), including exercise and patient
 * profile selection, session controls and progress display.
 *
 * <p>Handles safety-related controls and requests explicit
 * clinical confirmation before resuming a safety-paused session.
 * Safety validation is delegated to the ExerciseSessionService.</p>
 */
public class ExerciseSessionController {

    /** Time step (in seconds) used to advance the session at each tick. */
    private static final int TICK_SECONDS = 1;

    //Components used to configure and start the session
    @FXML private ListView<RehabilitationExercise> exerciseListView;
    @FXML private ComboBox<ClinicalProfileType> patientProfileComboBox;
    @FXML private Button startButton;
    
    //Components used to control session execution
    @FXML private Button pauseButton;
    @FXML private Button resumeButton;
    @FXML private Button stopButton;
    @FXML private Button skipButton;

    //Components used to display the session progress
    @FXML private Label sessionExerciseLabel;
    @FXML private Label sessionStateLabel;
    @FXML private Label progressLabel;
    @FXML private ProgressBar progressBar;
    @FXML 
    private SessionMonitorController sessionMonitorController;

    private ExerciseService exerciseService;
    private ExerciseSessionService sessionService;

    //Advances exercise execution or recovery telemetry every TICK_SECONDS.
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
    public void setData(ExerciseService exerciseService,
                        ExerciseSessionService sessionService) {

        if (exerciseService == null || sessionService == null) {
            throw new IllegalArgumentException(
                    "Exercise and session services are required.");
        }

        this.exerciseService = exerciseService;
        this.sessionService = sessionService;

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

        RehabilitationExercise exercise =
                exerciseListView.getSelectionModel().getSelectedItem();

        ClinicalProfileType profile =
                patientProfileComboBox.getValue();

        if (exercise == null) {
            showWarning("Please select an exercise.");
            return;
        }

        if (sessionService.hasActiveSession()) {
            showWarning("Another exercise session is already active.");
            return;
        }

        try {
            registerMonitorListeners();

            ExerciseSession session =
                    sessionService.startExercise(exercise, profile);

            sessionExerciseLabel.setText("Exercise: " + exercise.getName()
                    + " (" + profile + ")");

            updateSessionView(session);

            timeline.play();

        } catch (IllegalArgumentException | IllegalStateException e) {

            unregisterMonitorListeners();

            showWarning(e.getMessage());
        }
    }

    /**
     * Pauses the current exercise session and its timer.
     */
    @FXML
    private void onPauseExercise() {

        try {
            sessionService.pauseSession();
            timeline.pause();

            ExerciseSession session = sessionService.getCurrentSession();
            updateSessionView(session);

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }    

    /**
     * Resumes an ordinarily paused exercise or requests
     * clinical confirmation for a safety-paused exercise.
     */
    @FXML
    private void onResumeExercise() {

        try {
            ExerciseSession session =
                    sessionService.getCurrentSession();

            if (session != null
                    && session.getState() == SessionState.SAFETY_PAUSED) {

                requestSafetyResumption(session);
                return;
            }

            sessionService.resumeSession();
            timeline.play();

            updateSessionView(sessionService.getCurrentSession());

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }
    
    /**
     * Requests explicit clinical confirmation after validating
     * the current safety conditions.
     *
     * Recovery telemetry continues while confirmation is pending.
     *
     * @param session the safety-paused exercise session
     */
    private void requestSafetyResumption(ExerciseSession session) {

        if (!sessionService.canResumeSafely()) {
            showWarning(
                    "Safety conditions do not allow resumption.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle("Clinical Confirmation");
        alert.setHeaderText("Resume exercise after safety pause");
        alert.setContentText(
                "All monitored parameters are currently within "
                + "their safety thresholds.\n\n"
                + "Do you authorize the patient to resume "
                + "the exercise?");

        boolean confirmed = alert.showAndWait()
                .filter(ButtonType.OK::equals)
                .isPresent();

        if (!confirmed) {
            return;
        }

        if (sessionService.getCurrentSession() != session
                || session.getState() != SessionState.SAFETY_PAUSED) {

            showWarning("The session is no longer safety-paused.");
            return;
        }

        sessionService.resumeAfterSafetyConfirmation();

        timeline.play();

        updateSessionView(session);
    }

    /**
     * Stops the current exercise session and its timer.
     */
    @FXML
    private void onStopExercise() {

        try {
            sessionService.stopSession();
            timeline.stop();
            
            unregisterMonitorListeners();            

            ExerciseSession session = sessionService.getCurrentSession();
            updateSessionView(session);

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }    
    /**
     * Skips the current exercise and stops its timer.
     */
    @FXML
    private void onSkipExercise() {

        try {
            sessionService.skipExercise();
            timeline.stop();
            
            unregisterMonitorListeners();

            ExerciseSession session = sessionService.getCurrentSession();
            updateSessionView(session);

            showInformation("Exercise skipped.");

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }
    
    /**
    * Advances exercise execution or recovery telemetry
    * and updates the session view.
    * Stops the timer when the exercise is completed.
    */   
    private void onTick() {

        sessionService.advanceSession(TICK_SECONDS);
        ExerciseSession session = sessionService.getCurrentSession();
        updateSessionView(session);

        if (session.isCompleted()) {
            timeline.stop();
            unregisterMonitorListeners();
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
        
        updateControls(session.getState());
    }

    /**
     * Updates the availability of session controls
     * according to the current session state.
     *
     * @param state the current session state
     */
    private void updateControls(SessionState state) {

        boolean running = state == SessionState.RUNNING;
        boolean paused = state == SessionState.PAUSED;
        boolean active = sessionService.hasActiveSession();
        boolean safetyPaused = state == SessionState.SAFETY_PAUSED;

        exerciseListView.setDisable(active);
        patientProfileComboBox.setDisable(active);
        startButton.setDisable(active);

        pauseButton.setDisable(!running);
        resumeButton.setDisable(!paused && !safetyPaused);
        stopButton.setDisable(!active);
        skipButton.setDisable(!running);
    }

    /**
     * Registers the monitor for telemetry and safety events.
     */
    private void registerMonitorListeners() {
        sessionService.addTelemetryListener(sessionMonitorController);
        sessionService.addSafetySessionListener(sessionMonitorController);
    }

    /**
     * Unregisters the monitor from session events.
     */
    private void unregisterMonitorListeners() {
        sessionService.removeTelemetryListener(sessionMonitorController);
        sessionService.removeSafetySessionListener(sessionMonitorController);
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
