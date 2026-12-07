/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.controller;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Button;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ExerciseService;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 ** Controller responsible for the rehabilitation exercise editing view.. Loads
 * the current parameters of the selected exercise and manages the clinician's
 * interactions with the view.
 *
 * @author gabrielladardia
 */
public class EditExerciseController {
    // UI components linked to the FXML view through their IDs.
// They allow the controller to read and modify displayed values.

    @FXML
    private TextField nameField;

    @FXML
    private TextField anatomicalDistrictField;

    @FXML
    private ToggleGroup exerciseModeGroup;

    @FXML
    private RadioButton durationRadioButton;

    @FXML
    private RadioButton repetitionsRadioButton;

    @FXML
    private TextField durationField;

    @FXML
    private TextField repetitionsField;

    @FXML
    private ComboBox<IntensityLevel> intensityComboBox;

    @FXML
    private TextField maxSafeHeartRateField;

    @FXML
    private Button cancelButton;

    @FXML
    private Button saveButton;

    // Reference to the original exercise selected for editing.
    private RehabilitationExercise selectedExercise;
    // Service responsible for validating and updating rehabilitation exercises.
    private ExerciseService exerciseService;

    /**
     * Initializes the UI after the FXML file is loaded. Populates the dropdown
     * with all available intensity levels.
     */
    @FXML
    private void initialize() {
        intensityComboBox.getItems().setAll(IntensityLevel.values());

        durationField.disableProperty().bind(
                durationRadioButton.selectedProperty().not());

        repetitionsField.disableProperty().bind(
                repetitionsRadioButton.selectedProperty().not());
    }

    /**
     * Sets the exercise selected for editing and populates the UI fields with
     * its current values.
     *
     * @param exercise the exercise selected by the clinician
     */
    public void setExercise(RehabilitationExercise exercise) {
        if (exercise == null) {
            throw new IllegalArgumentException("Exercise cannot be null.");
        }

        this.selectedExercise = exercise;
        nameField.setText(exercise.getName());
        anatomicalDistrictField.setText(
                exercise.getAnatomicalDistrict());
        // Selects the original exercise mode, populates
        // the corresponding field and clears the unused one.
        if (exercise.getDuration() != null) {

            durationRadioButton.setSelected(true); // Select the duration radio button.
            durationField.setText(exercise.getDuration().toString());
            repetitionsField.clear();

        } else {

            repetitionsRadioButton.setSelected(true);
            repetitionsField.setText(exercise.getTargetRepetitions().toString());
            durationField.clear();
        }
        // Selects the original exercise intensity level.
        intensityComboBox.setValue(exercise.getIntensityLevel());
        // Populates the maximum safe heart rate field.
        maxSafeHeartRateField.setText(exercise.getMaxSafeHeartRate().toString());
    }

    /**
     * Sets the shared service used to manage rehabilitation exercises.
     *
     * @param exerciseService the shared exercise service
     *
     */
    public void setExerciseService(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
    }

    /**
     * Handles the save action by retrieving the updated parameters entered by
     * the clinician.
     */
    @FXML
    private void onSaveChanges() {

        // Ensures that the service and the selected exercise
        // are available before saving.
        if (exerciseService == null || selectedExercise == null) {
            showError("Exercise editing is not correctly initialized.");
            return;
        }
        try {
            String name = nameField.getText();
            String anatomicalDistrict = anatomicalDistrictField.getText();
            IntensityLevel intensityLevel = intensityComboBox.getValue();

            // Initializes both parameters to null because
            // only one exercise mode can be used.
            Integer duration = null;
            Integer targetRepetitions = null;

            // Retrieves and converts the value of the selected exercise mode.
            if (durationRadioButton.isSelected()) {

                duration = Integer.valueOf(durationField.getText().trim());

            } else if (repetitionsRadioButton.isSelected()) {

                targetRepetitions = Integer.valueOf(repetitionsField.getText().trim());
            }
            // Retrieves and converts the maximum safe heart rate.

            Integer maxSafeHeartRate = Integer.valueOf(maxSafeHeartRateField.getText().trim());

            // Updates the selected exercise through the service,
            // which validates the new parameters before applying changes.      
            exerciseService.updateExercise(
                    selectedExercise,
                    name,
                    anatomicalDistrict,
                    duration,
                    targetRepetitions,
                    intensityLevel,
                    maxSafeHeartRate
            );

            closeWindow(); // Closes the window only after a successful update.

        } catch (NumberFormatException e) {
            showError("Please enter valid integer values.");

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }

    }

    /**
     * Displays an error dialog to inform the clinician when the entered
     * parameters are invalid.
     *
     * @param message the error message to display
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("Unable to update exercise");
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Closes the exercise editing window by retrieving the stage associated
     * with the save button.
     */
    private void closeWindow() {
        Stage stage = (Stage) saveButton.getScene().getWindow();
        stage.close();
    }

    // Handles cancellation without modifying the original exercise.
    @FXML
    private void onCancel() {
        closeWindow();
    }
}
