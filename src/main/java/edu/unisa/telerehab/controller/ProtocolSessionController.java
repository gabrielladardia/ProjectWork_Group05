/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.controller;

import edu.unisa.telerehab.model.ProtocolSession;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ProtocolService;
import edu.unisa.telerehab.service.ProtocolSessionService;
import edu.unisa.telerehab.service.ExerciseSessionService;
import edu.unisa.telerehab.service.ExerciseService;
import edu.unisa.telerehab.view.ExerciseListCells;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ComboBox;
import javafx.util.Duration;

/**
 * Manages the execution of a therapy protocol
 * (ProtocolSessionView.fxml).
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
    @FXML private ProgressBar progressBar;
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

    /** Advances the protocol session every TICK_SECONDS. */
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

            //Register the Session Monitor as a telemetry observer
            exerciseSessionService.addTelemetryListener(sessionMonitorController);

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

            exerciseSessionService.removeTelemetryListener(sessionMonitorController);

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
     */
    @FXML
    private void onResumeProtocol() {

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
     * Stops the current protocol session and its timer.
     */
    @FXML
    private void onStopProtocol() {

        try {
            protocolSessionService.stopSession();
            timeline.stop();

            exerciseSessionService.removeTelemetryListener(
                    sessionMonitorController);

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
                exerciseSessionService.removeTelemetryListener(sessionMonitorController);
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
     */
    private void onTick() {

        protocolSessionService.advanceSession(TICK_SECONDS);

        ProtocolSession session = protocolSessionService.getCurrentSession();

        updateSessionView(session);

        if (session.getState() == SessionState.COMPLETED) {

            timeline.stop();

            exerciseSessionService.removeTelemetryListener(sessionMonitorController);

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

        progressBar.setProgress((double) (completed + skipped) / total);

        //Refresh the list only when the sequence changes
        if (!upcomingExercisesListView.getItems().equals(session.getUpcomingExercises())) {
            upcomingExercisesListView.getItems().setAll(session.getUpcomingExercises());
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

            //Add an independent exercise instance
            session.addUpcomingExercise(exercise,insertionIndex);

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
        boolean active = running || paused;

        protocolListView.setDisable(active);
        startButton.setDisable(active);

        pauseButton.setDisable(!running);
        resumeButton.setDisable(!paused);
        stopButton.setDisable(!active);
        skipButton.setDisable(!running);
        removeExerciseButton.setDisable(!running
                || upcomingExercisesListView.getItems().isEmpty());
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
}