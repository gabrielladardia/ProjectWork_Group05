/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.controller;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ExerciseService;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Label;
import javafx.scene.control.Alert;

/**
 * Controller of the view for creating rehabilitation exercises
 * (ExerciseCreationView.fxml).
 *
 * It handles the user interactions with the exercise creation form.
 *
 * @author Anna
 */
public class ExerciseCreationController {

    //Components defined in ExerciseCreationView.fxml

    @FXML
    private TextField exerciseNameField;

    @FXML
    private TextField anatomicalDistrictField;

    @FXML 
    private RadioButton durationOption;
    
    @FXML 
    private RadioButton repetitionsOption;
    
    @FXML 
    private Label targetValueLabel;
    
    @FXML 
    private TextField targetValueField;

    @FXML
    private ComboBox<IntensityLevel> intensityLevelComboBox;

    @FXML
    private TextField maxSafeHeartRateField;
    
    private ExerciseService exerciseService;
    
    /**
     * Sets the shared exercise service.
     *
     * @param exerciseService the shared exercise service
     */
    public void setData(ExerciseService exerciseService) {

        if (exerciseService == null) {
            throw new IllegalArgumentException("Exercise service is required.");
        }

        this.exerciseService = exerciseService;
    }

    /**
     * Initializes the exercise creation view.
     */
    @FXML
    private void initialize() {
        intensityLevelComboBox.getItems().setAll(IntensityLevel.values());

        durationOption.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                updateTargetField();
            }
        });

        repetitionsOption.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                updateTargetField();
            }
        });

        updateTargetField();
    }
    
    /**
    * Updates the target value field according to the selected exercise target option.
    * If duration is selected, the label and prompt text refer to the duration in seconds.
    * Otherwise, they refer to the target number of repetitions.
    */
    private void updateTargetField() {
    if (durationOption.isSelected()) {
        targetValueLabel.setText("Duration (seconds)");
        targetValueField.setPromptText("Enter duration in seconds");
    } else {
        targetValueLabel.setText("Target repetitions");
        targetValueField.setPromptText("Enter number of repetitions");
    }
}
    
    /**
    * Handles the click on the Create exercise button.
    */
    @FXML
    private void handleCreateExercise() {

        try {
            // Read the data entered by the user
            String name = exerciseNameField.getText();
            String anatomicalDistrict = anatomicalDistrictField.getText();

            Integer duration = null;
            Integer repetitions = null;

            Integer targetValue = parseOptionalInteger(
                    targetValueField,
                    durationOption.isSelected() ? "Duration" : "Target repetitions"
            );

            if (durationOption.isSelected()) {
                duration = targetValue;
            } else {
                repetitions = targetValue;
            }

            IntensityLevel intensityLevel = intensityLevelComboBox.getValue();

            Integer maxSafeHeartRate = parseOptionalInteger(
                    maxSafeHeartRateField,
                    "Maximum safe heart rate"
            );

            // Create and store the exercise
            RehabilitationExercise exercise = exerciseService.createExercise(
                    name, anatomicalDistrict, duration, repetitions, intensityLevel, maxSafeHeartRate
            );

            // Show confirmation
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Exercise created");
            alert.setHeaderText("Exercise successfully created");
            alert.setContentText("The exercise \"" + exercise.getName() + "\" has been saved.");
            alert.showAndWait();

            // Clear the form
            exerciseNameField.clear();
            anatomicalDistrictField.clear();
            targetValueField.clear();
            intensityLevelComboBox.setValue(null);
            maxSafeHeartRateField.clear();

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }
    
    /**
    * Converts the content of a TextField into an Integer.
    *
    * @param field the text field to read
    * @param fieldName the name of the field
    * @return the parsed Integer, or null if the field is empty
    */
    private Integer parseOptionalInteger(TextField field, String fieldName) {

        String value = field.getText().trim();

        if (value.isEmpty()) {
            return null;
        }

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    fieldName + " must be a valid integer."
            );
        }
    }
    
    /**
    * Displays an error message to the user.
    *
    * @param message the error message to display
    */
    private void showError(String message) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Invalid exercise");
        alert.setHeaderText("Exercise creation failed");
        alert.setContentText(message);
        alert.showAndWait();
   }
}

