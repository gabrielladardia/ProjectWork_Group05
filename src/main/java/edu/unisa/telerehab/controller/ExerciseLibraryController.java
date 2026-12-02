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
import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Modality;
import javafx.stage.Stage;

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
    /**
    * Overloaded version of setData that initializes both shared service
    *
    * @param exerciseService the shared exercise service
    * @param protocolService the shared protocol service
    */
   public void setData(ExerciseService exerciseService, ProtocolService protocolService) {

       if (protocolService == null) {
           throw new IllegalArgumentException(
                   "Protocol service is required."
           );
       }

       setData(exerciseService);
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
     * Opens the editing view for the selected exercise and refreshes the
     * library when the window closes.
     */
    @FXML
    private void onEditExercise() {

        RehabilitationExercise exercise = exerciseListView
                .getSelectionModel().getSelectedItem();

        if (exercise == null) {
            showActionError("Please select an exercise.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/edu/unisa/telerehab/view/EditExerciseView.fxml")
            );

            Parent root = loader.load();

            EditExerciseController controller = loader.getController();

            controller.setExerciseService(exerciseService);
            controller.setExercise(exercise);

            Stage stage = new Stage();
            stage.setTitle("Edit Rehabilitation Exercise");
            stage.initOwner(exerciseListView.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.setScene(new Scene(root));

            stage.showAndWait();

            refreshExerciseList();
            exerciseListView.getSelectionModel().select(exercise);
            exerciseListView.refresh();
            showExerciseDetails(exercise);

        } catch (IOException e) {
            showActionError("Unable to open the exercise editing view.");
        }
    }

    /**
     * Handles the deletion of the selected exercise and refreshes the library
     * after successful deletion.
     */
    @FXML
    private void onDeleteExercise() {

        if (exerciseService == null || protocolService == null) {
            showActionError("Shared services are not initialized.");
            return;
        }

        RehabilitationExercise exercise = exerciseListView.getSelectionModel().getSelectedItem();

        DeleteExerciseController controller = new DeleteExerciseController(exerciseService, protocolService);

        if (controller.handleDeleteExercise(exercise)) {

            exerciseListView.getSelectionModel().clearSelection();
            refreshExerciseList();
            showExerciseDetails(exerciseListView.getSelectionModel().getSelectedItem());
        }
    }

    /**
     * Displays an error message for an exercise library action.
     *
     * @param message the error message to display
     */
    private void showActionError(String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Exercise Library");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
