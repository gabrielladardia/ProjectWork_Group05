/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.controller;

import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.ProtocolSession;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.SafetyViolation;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.service.ExerciseService;
import edu.unisa.telerehab.service.ExerciseSessionService;
import edu.unisa.telerehab.service.ProtocolService;
import edu.unisa.telerehab.service.ProtocolSessionService;
import edu.unisa.telerehab.view.ExerciseListCells;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * Manages the execution of a therapy protocol
 * (ProtocolSessionView.fxml).
 *
 * <p>When the current exercise is suspended because of a safety violation,
 * the protocol is displayed in the Safety-Paused state: the timer keeps running
 * to publish recovery telemetry, the progress is preserved and only the
 * operations permitted during a safety pause are available.</p>
 *
 * <p>A safety-paused protocol can be resumed only with explicit clinical
 * confirmation: safety conditions are validated before the confirmation dialog
 * is shown and again when the clinician confirms. The timer keeps publishing
 * recovery telemetry during the whole confirmation process.</p>
 *
 * @author alisiaromano
 */
public class ProtocolSessionController {

    private static final int TICK_SECONDS = 1;

    //Components used to select and start the protocol
    @FXML private ListView<TherapyProtocol> protocolListView;
    @FXML private Button startButton;
    
    //Components used to control session execution
    @FXML private Button pauseButton;
    @FXML private Button resumeButton;
    @FXML private Button stopButton;
    @FXML private Button skipButton;
    @FXML private Button removeExerciseButton;

    //Components used to display the session progress
    @FXML private Label sessionProtocolLabel;
    @FXML private Label patientProfileLabel;
    @FXML private Label currentExerciseLabel;
    @FXML private Label sessionStateLabel;
    @FXML private Label progressLabel;
    @FXML private FlowPane protocolProgressPane;
    @FXML private Label countdownLabel;
    @FXML private ProgressBar currentExerciseProgressBar;
    @FXML private ListView<ProtocolExercise> upcomingExercisesListView;

    //Components used to add upcoming exercises
    @FXML private ComboBox<RehabilitationExercise> exerciseComboBox;
    @FXML private ComboBox<Integer> positionComboBox;
    @FXML private Button addExerciseButton;

    @FXML private SessionMonitorController sessionMonitorController;

    private ProtocolService protocolService;
    private ProtocolSessionService protocolSessionService;
    private ExerciseSessionService exerciseSessionService;
    private ExerciseService exerciseService;

    /** Advances the protocol, or its recovery telemetry while safety-paused, every TICK_SECONDS. */
    private Timeline timeline;

    /**
     * Initializes the protocol session view.
     */
    @FXML
    private void initialize() {

        //Display available protocols
        protocolListView.setPlaceholder(new Label("No protocols available."));

        protocolListView.setCellFactory(list -> new ListCell<TherapyProtocol>() {

            @Override
            protected void updateItem(TherapyProtocol protocol, boolean empty) {
                super.updateItem(protocol, empty);

                setText(empty || protocol == null ? null : protocol.getName() + " - " + protocol.getTargetPatientProfile());
            }
        });

        //Display upcoming exercises
        upcomingExercisesListView.setPlaceholder(new Label("No upcoming exercises."));

        upcomingExercisesListView.setCellFactory(list -> new ExerciseListCells.ProtocolExerciseCell());

        //Display exercises available in the library
        exerciseComboBox.setCellFactory(list -> new ExerciseListCells.RehabilitationExerciseCell());

        exerciseComboBox.setButtonCell(new ExerciseListCells.RehabilitationExerciseCell());

        //Disable exercise addition until the protocol starts
        setAdditionControlsDisabled(true);

        //Advance the protocol once per tick
        timeline = new Timeline(new KeyFrame(Duration.seconds(TICK_SECONDS),event -> onTick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    /**
     * Sets the shared services.
     */
    public void setData(ProtocolService protocolService,ProtocolSessionService protocolSessionService,ExerciseSessionService exerciseSessionService,ExerciseService exerciseService) {

        if (protocolService == null || protocolSessionService == null || exerciseSessionService == null || exerciseService == null) {

            throw new IllegalArgumentException("Protocol, exercise and session services are required.");
        }

        this.protocolService = protocolService;
        this.protocolSessionService = protocolSessionService;
        this.exerciseSessionService = exerciseSessionService;
        this.exerciseService = exerciseService;

        refreshProtocolList();
    }

    /**
     * Reloads the available therapy protocols and exercises.
     */
    public void refreshProtocolList() {

        if (!protocolSessionService.hasActiveSession()) {
            protocolListView.getItems().setAll(protocolService.getProtocols());
        }

        refreshExerciseList();
    }

    /**
     * Reloads the exercises available in the library.
     */
    private void refreshExerciseList() {

        RehabilitationExercise selectedExercise = exerciseComboBox.getValue();

        exerciseComboBox.getItems().setAll(exerciseService.getAllExercises());

        if (exerciseComboBox.getItems().contains(selectedExercise)) {
            exerciseComboBox.setValue(selectedExercise);
        } else {
            exerciseComboBox.getSelectionModel().clearSelection();
        }
    }

    /**
     * Handles the start of the selected protocol.
     */
    @FXML
    private void onStartProtocol() {

        TherapyProtocol protocol = protocolListView.getSelectionModel().getSelectedItem();

        if (protocol == null) {
            showWarning("Please select a protocol.");
            return;
        }

        try {

            //Register the Session Monitor before the start: the initial telemetry may already be unsafe
            registerMonitorListeners();

            //Create and start the protocol session
            ProtocolSession session = protocolSessionService.startProtocol(protocol);

            sessionProtocolLabel.setText("Protocol: " + protocol.getName());

            patientProfileLabel.setText("Patient profile: " + session.getTargetPatientProfile());

            refreshExerciseList();

            exerciseComboBox.getSelectionModel().clearSelection();
            positionComboBox.getItems().clear();

            updateSessionView(session);

            timeline.play();

        } catch (IllegalArgumentException | IllegalStateException e) {

            unregisterMonitorListeners();

            showWarning(e.getMessage());
        }
    }
    
    /**
     * Pauses the current protocol session and its timer.
     */
    @FXML
    private void onPauseProtocol() {

        try {
            protocolSessionService.pauseSession();
            timeline.pause();

            ProtocolSession session = protocolSessionService.getCurrentSession();
            updateSessionView(session);

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }    

    /**
     * Resumes the current protocol session and its timer.
     * A safety-paused protocol requires clinical confirmation.
     */
    @FXML
    private void onResumeProtocol() {

        if (protocolSessionService.isSafetyPaused()) {
            resumeAfterSafetyPause();
            return;
        }

        try {
            protocolSessionService.resumeSession();
            timeline.play();

            ProtocolSession session = protocolSessionService.getCurrentSession();
            updateSessionView(session);

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }

    /**
     * Handles the clinically authorized resumption of a safety-paused protocol.
     *
     * <p>Resumption is prevented while a safety violation is present. Otherwise
     * the clinician is asked for explicit confirmation: if it is cancelled, the
     * protocol remains safety-paused; if it is confirmed, safety is validated again
     * by the service before the transition to Running. The timer is never stopped,
     * so recovery telemetry continues while the dialog is open.</p>
     */
    private void resumeAfterSafetyPause() {

        //Validate safety conditions before asking for confirmation
        if (!protocolSessionService.canResumeSafely()) {
            showWarning("Resumption is not allowed: the patient's physiological parameters "
                    + "are not within the safety limits." + describeCurrentViolations());
            return;
        }

        if (!confirmSafetyResumption()) {
            //Cancelled or declined: the protocol remains safety-paused
            updateSessionView(protocolSessionService.getCurrentSession());
            return;
        }

        try {
            //Safety is validated again by the service immediately before the transition
            protocolSessionService.resumeAfterSafetyConfirmation();

        } catch (IllegalStateException e) {
            showWarning("Resumption was prevented because the safety conditions changed "
                    + "during the confirmation." + describeCurrentViolations());
        }

        updateSessionView(protocolSessionService.getCurrentSession());
    }

    /**
     * Asks the clinician to explicitly authorize the resumption of the protocol.
     *
     * @return true only if the clinician confirms
     */
    private boolean confirmSafetyResumption() {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "The monitored physiological parameters are within the safety limits.\n"
                + "Do you confirm the resumption of the protocol?",
                ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle("Resume after safety pause");
        alert.setHeaderText("Clinical confirmation required");

        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == ButtonType.OK;
    }

    /**
     * Describes the safety violations detected in the latest telemetry sample.
     *
     * @return the violation descriptions, or an empty string if none are available
     */
    private String describeCurrentViolations() {

        List<SafetyViolation> violations = exerciseSessionService.getCurrentSafetyViolations();

        if (violations.isEmpty()) {
            return "";
        }

        return "\n\n" + violations.stream()
                .map(SafetyViolation::getDescription)
                .collect(Collectors.joining("\n"));
    }

    /**
     * Stops the current protocol session and its timer.
     * If the protocol was safety-paused, the monitor is removed only after
     * receiving the notification of the end of the safety pause.
     */
    @FXML
    private void onStopProtocol() {

        try {
            //Publishes the end of the safety pause, if any, to the registered monitor
            protocolSessionService.stopSession();
            timeline.stop();

            unregisterMonitorListeners();

            ProtocolSession session = protocolSessionService.getCurrentSession();
            updateSessionView(session);

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }    
    /**
     * Skips the current exercise and updates protocol progress.
     */
    @FXML
    private void onSkipExercise() {

        try {
            protocolSessionService.skipCurrentExercise();

            ProtocolSession session = protocolSessionService.getCurrentSession();
            updateSessionView(session);

            if (session.getState() == SessionState.COMPLETED) {
                timeline.stop();
                unregisterMonitorListeners();
                showInformation("Protocol completed.");
            } else {
                timeline.playFromStart();
            }

        } catch (IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }

    /**
     * Removes the selected upcoming exercise.
     */
    @FXML
    private void onRemoveUpcomingExercise() {

        ProtocolSession session = protocolSessionService.getCurrentSession();
        int selectedIndex = upcomingExercisesListView.getSelectionModel().getSelectedIndex();

        if (session == null || session.getState() != SessionState.RUNNING) {
            showWarning("The protocol is not running.");
            return;
        }

        if (selectedIndex < 0) {
            showWarning("Please select an upcoming exercise.");
            return;
        }

        try {
            int removalIndex = session.getCurrentExerciseIndex() + 1 + selectedIndex;

            protocolSessionService.removeUpcomingExercise(removalIndex);
            updateSessionView(session);

            upcomingExercisesListView.getSelectionModel().clearSelection();

        } catch (IllegalArgumentException | IllegalStateException e) {
            showWarning(e.getMessage());
        }
    }
    /**
     * Advances the protocol and updates the view.
     * While the protocol is safety-paused the timer keeps running:
     * only recovery telemetry is generated and the progress does not change.
     */
    private void onTick() {

        protocolSessionService.advanceSession(TICK_SECONDS);

        ProtocolSession session = protocolSessionService.getCurrentSession();

        updateSessionView(session);

        if (session.getState() == SessionState.COMPLETED) {

            timeline.stop();

            unregisterMonitorListeners();

            showInformation("Protocol completed.");
        }
    }

    /**
     * Displays the state and progress of the protocol.
     */
    private void updateSessionView(ProtocolSession session) {

        ProtocolExercise currentExercise = session.getCurrentExercise();

        currentExerciseLabel.setText("Current exercise: " + (currentExercise == null ? "-" : currentExercise.getName()));

        sessionStateLabel.setText("State: " + session.getState());

        int completed = session.getCompletedExerciseCount();
        int skipped = session.getSkippedExerciseCount();
        int total = session.getTotalExerciseCount();

        progressLabel.setText("Completed: " + completed + " | Skipped: " + skipped + " | Total: " + total);

        //Calculate the current exercise progress
        double currentProgress = 0.0;
        ExerciseSession exerciseSession = exerciseSessionService.getCurrentSession();

        if (currentExercise != null && exerciseSession != null) {

            int elapsed = exerciseSession.getElapsedSeconds();
            int duration = exerciseSession.isDurationBased() ? exerciseSession.getTarget() : exerciseSession.getTarget() * ExerciseSession.SECONDS_PER_REPETITION;

            int remaining = exerciseSession.getRemainingExecutionSeconds();

            countdownLabel.setText(String.format(Locale.US, "%02d:%02d", remaining / 60, remaining % 60));

            currentProgress = Math.min(1.0, (double) elapsed / duration);
            currentExerciseProgressBar.setProgress(currentProgress);

        } else {

            countdownLabel.setText("00:00");
            currentExerciseProgressBar.setProgress(session.getState() == SessionState.COMPLETED ? 1.0 : 0.0);
        }

       //Update segmented protocol progress
            updateProtocolProgress(session, currentProgress);

        //Refresh the list only when the sequence changes
        List<ProtocolExercise> upcomingExercises = session.getUpcomingExercises();

        if (!upcomingExercisesListView.getItems().equals(upcomingExercises)) {
            upcomingExercisesListView.getItems().setAll(upcomingExercises);
        }

        //Allow exercise addition only while the protocol is running
        boolean running = session.getState() == SessionState.RUNNING;

        setAdditionControlsDisabled(!running);

        if (running) {
            refreshInsertionPositions(session);
        } else {
            positionComboBox.getItems().clear();
        }
        
        updateControls(session.getState());
    }

    /**
     * Updates the available insertion positions.
     */
    private void refreshInsertionPositions(ProtocolSession session) {

        int positions = session.getUpcomingExercises().size() + 1;

        //Preserve the selected position while the sequence is unchanged
        if (positionComboBox.getItems().size() == positions) {
            return;
        }

        positionComboBox.getItems().clear();

        for (int i = 1; i <= positions; i++) {
            positionComboBox.getItems().add(i);
        }

        //Select the end of the sequence by default
        positionComboBox.setValue(positions);
    }

    /**
     * Adds the selected exercise to the upcoming sequence.
     */
    @FXML
    private void onAddUpcomingExercise() {

        ProtocolSession session = protocolSessionService.getCurrentSession();

        if (session == null || session.getState() != SessionState.RUNNING) {
            showWarning("The protocol is not running.");
            return;
        }

        RehabilitationExercise exercise = exerciseComboBox.getValue();

        if (exercise == null) {
            showWarning("Please select an exercise.");
            return;
        }

        Integer position = positionComboBox.getValue();

        if (position == null) {
            position = session.getUpcomingExercises().size() + 1;
        }

        try {

            //Convert the selected position to the protocol sequence index
            int insertionIndex = session.getCurrentExerciseIndex() + position;

            //Add the exercise through the session service
            protocolSessionService.addUpcomingExercise(exercise, insertionIndex);            

            //Refresh the upcoming sequence and protocol progress
            updateSessionView(session);

            exerciseComboBox.getSelectionModel().clearSelection();

        } catch (IllegalArgumentException | IllegalStateException e) {

            showWarning(e.getMessage());
        }
    }

    /**
     * Updates the availability of session controls
     * according to the current protocol state.
     *
     * @param state the current protocol state
     */
    private void updateControls(SessionState state) {

        boolean running = state == SessionState.RUNNING;
        boolean paused = state == SessionState.PAUSED;
        boolean safetyPaused = state == SessionState.SAFETY_PAUSED;

        //Running, paused or safety-paused: during a safety pause only stop
        //and the clinically confirmed resumption are permitted
        boolean active = protocolSessionService.hasActiveSession();

        protocolListView.setDisable(active);
        startButton.setDisable(active);

        pauseButton.setDisable(!running);
        resumeButton.setDisable(!paused && !safetyPaused);
        stopButton.setDisable(!active);
        skipButton.setDisable(!running);
        removeExerciseButton.setDisable(!running
                || upcomingExercisesListView.getItems().isEmpty());
    }    

    /**
     * Registers the Session Monitor for telemetry and safety events.
     * The monitor stays registered for the whole protocol, including safety pauses.
     */
    private void registerMonitorListeners() {
        exerciseSessionService.addTelemetryListener(sessionMonitorController);
        exerciseSessionService.addSafetySessionListener(sessionMonitorController);
    }

    /**
     * Unregisters the Session Monitor when the protocol ends or fails to start.
     */
    private void unregisterMonitorListeners() {
        exerciseSessionService.removeTelemetryListener(sessionMonitorController);
        exerciseSessionService.removeSafetySessionListener(sessionMonitorController);
    }

    /**
     * Returns the label displayed for the current exercise of the protocol.
     */
    private static String currentExerciseStatus(SessionState state) {

        switch (state) {
            case PAUSED:
                return "Paused";
            case SAFETY_PAUSED:
                return "Safety pause";
            case STOPPED:
                return "Stopped";
            default:
                return "Running";
        }
    }

    /**
     * Enables or disables the exercise addition controls.
     */
    private void setAdditionControlsDisabled(boolean disabled) {

        exerciseComboBox.setDisable(disabled);
        positionComboBox.setDisable(disabled);
        addExerciseButton.setDisable(disabled);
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
    /**
    * Updates the colored segments representing protocol exercises.
    */
   private void updateProtocolProgress(ProtocolSession session, double currentProgress) {

       int currentIndex = session.getCurrentExerciseIndex();
       var exercises = session.getExercises();

       //Create segments when the sequence size changes
       if (protocolProgressPane.getChildren().size() != exercises.size()) {

           protocolProgressPane.getChildren().clear();

           for (int i = 0; i < exercises.size(); i++) {

               Label numberLabel = new Label(String.valueOf(i + 1));
               numberLabel.setTooltip(new Tooltip());

               ProgressBar segmentBar = new ProgressBar(0);
               segmentBar.setPrefWidth(65);

               Label statusLabel = new Label();

               VBox segment = new VBox(4, numberLabel, segmentBar, statusLabel);
               segment.setAlignment(Pos.CENTER);
               segment.setPrefWidth(75);

               protocolProgressPane.getChildren().add(segment);
           }
       }

       //Update each segment according to its execution state
       for (int i = 0; i < exercises.size(); i++) {

           VBox segment = (VBox) protocolProgressPane.getChildren().get(i);

           Label numberLabel = (Label) segment.getChildren().get(0);
           ProgressBar segmentBar = (ProgressBar) segment.getChildren().get(1);
           Label statusLabel = (Label) segment.getChildren().get(2);

           String color;
           String status;
           double progress;

           if (session.isExerciseSkipped(i)) {

               color = "#E49435";
               status = "Skipped";
               progress = 1.0;

           } else if (i < currentIndex) {

               color = "#299764";
               status = "Completed";
               progress = 1.0;

           } else if (i == currentIndex) {

               //Highlight the exercise suspended for safety reasons
               color = session.getState() == SessionState.SAFETY_PAUSED ? "#C0392B" : "#4682B4";
               status = currentExerciseStatus(session.getState());
               progress = currentProgress;

           } else {

               color = "#94A3B8";
               status = "Upcoming";
               progress = 0.0;
           }

           numberLabel.getTooltip().setText(exercises.get(i).getName());

           segmentBar.setProgress(progress);
           segmentBar.setStyle("-fx-accent: " + color + ";");

           statusLabel.setText(status);
           statusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: " + color + ";");

           segment.setStyle("-fx-background-color: #F4F6F9; -fx-background-radius: 6; -fx-border-color: " + color + "; -fx-border-radius: 6; -fx-padding: 6;");
       }
   }
}