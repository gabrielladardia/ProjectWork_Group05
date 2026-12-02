/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.controller;

import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ExerciseService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import edu.unisa.telerehab.service.ProtocolService;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import javafx.stage.Modality;
import java.io.IOException;

/**
 * Controller responsible for displaying the rehabilitation
 * exercise library.
 *
 * @author Anna
 */
public class ExerciseLibraryController {

    @FXML
    private ListView<RehabilitationExercise> exerciseListView;
    
    @FXML
    private Label nameLabel;

    @FXML
    private Label anatomicalDistrictLabel;

    @FXML
    private Label durationLabel;

    @FXML
    private Label repetitionsLabel;

    @FXML
    private Label intensityLevelLabel;

    @FXML
    private Label maxSafeHeartRateLabel;

    private ExerciseService exerciseService;
    private ProtocolService protocolService;
    
    /**
     * Initializes the exercise library view.
     */
    @FXML
    private void initialize() {

        exerciseListView.setPlaceholder(
                new Label("No exercises available.")
        );

        exerciseListView.setCellFactory(list -> new ListCell<RehabilitationExercise>() {

            @Override
            protected void updateItem(RehabilitationExercise exercise, boolean empty) {
                super.updateItem(exercise, empty);

                if (empty || exercise == null) {
                    setText(null);
                } else {
                    setText(exercise.getName());
                }
            }
        });
        
        // Display the details of the selected exercise
        exerciseListView.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    showExerciseDetails(newValue);
                });
    }

    /**
     * Sets the shared exercise service.
     *
     * @param exerciseService the shared exercise service
     */
    public void setData(ExerciseService exerciseService) {

        if (exerciseService == null) {
            throw new IllegalArgumentException(
                    "Exercise service is required."
            );
        }

        this.exerciseService = exerciseService;
        refreshExerciseList();
    }
    
    //Set the shared protocol service
    public void setProtocolService(ProtocolService protocolService) {
        if (protocolService == null) {
            throw new IllegalArgumentException("Protocol service is required.");
        }

        this.protocolService = protocolService;
    }
    
    /**
     * Retrieves and displays all available exercises.
     */
    public void refreshExerciseList() {
        exerciseListView.getItems().setAll(
                exerciseService.getAllExercises()
        );
    }
    
    /**
     * Displays the parameters of the selected exercise.
     *
     * @param exercise the selected rehabilitation exercise
     */
    private void showExerciseDetails(RehabilitationExercise exercise) {

        if (exercise == null) {
            nameLabel.setText("-");
            anatomicalDistrictLabel.setText("-");
            durationLabel.setText("-");
            repetitionsLabel.setText("-");
            intensityLevelLabel.setText("-");
            maxSafeHeartRateLabel.setText("-");
            return;
        }

        nameLabel.setText(exercise.getName());
        anatomicalDistrictLabel.setText(exercise.getAnatomicalDistrict());

        if (exercise.getDuration() != null) {
            durationLabel.setText(exercise.getDuration().toString());
        } else {
            durationLabel.setText("-");
        }

        if (exercise.getTargetRepetitions() != null) {
            repetitionsLabel.setText(
                    exercise.getTargetRepetitions().toString()
            );
        } else {
            repetitionsLabel.setText("-");
        }

        intensityLevelLabel.setText(exercise.getIntensityLevel().toString());
        maxSafeHeartRateLabel.setText(exercise.getMaxSafeHeartRate().toString());
    }
    
    /**
     * Opens the editing view for the selected exercise.
     */
    
    @FXML
    private void onEditExercise() {

        RehabilitationExercise exercise = exerciseListView
                .getSelectionModel().getSelectedItem();

        if (exercise == null) {
            return;
        }

        try {
            //Load the exercise editing view
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/edu/unisa/telerehab/view/EditExerciseView.fxml"));

            Stage stage = new Stage();
            stage.setScene(new Scene(loader.load()));

            //Pass the selected exercise and shared service
            EditExerciseController controller = loader.getController();
            controller.setExercise(exercise);
            controller.setExerciseService(exerciseService);

            //Display the editing window
            stage.setTitle("Edit Exercise");
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(exerciseListView.getScene().getWindow());
            stage.showAndWait();

            //Refresh the exercise library
            refreshExerciseList();

        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("Unable to open the exercise editing view.");
            alert.showAndWait();
        }
    }
    
    /**
     * Handles the deletion of the selected exercise.
     */
    @FXML
    private void onDeleteExercise() {

        RehabilitationExercise exercise = exerciseListView
                .getSelectionModel().getSelectedItem();

        //Use the existing exercise deletion controller
        DeleteExerciseController controller =
                new DeleteExerciseController(exerciseService, protocolService);

        //Refresh the library after successful deletion
        if (controller.handleDeleteExercise(exercise)) {
            refreshExerciseList();
        }
    }    
}

