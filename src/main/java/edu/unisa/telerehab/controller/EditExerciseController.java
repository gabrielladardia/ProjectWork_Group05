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

/**
 ** Controller responsible for the rehabilitation exercise editing view. Loads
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

            durationRadioButton.setSelected(true); //seleziona il RadioButton corrispondente
            durationField.setText(exercise.getDuration().toString()); //String.valueOf() converte il valore numerico in una stringa
            repetitionsField.clear();

        } else {

            repetitionsRadioButton.setSelected(true);
            repetitionsField.setText(exercise.getTargetRepetitions().toString());
            durationField.clear();
        }
        // Selects the original exercise intensity level.
        intensityComboBox.setValue(exercise.getIntensityLevel());
        // Populates the maximum safe heart rate field.
        maxSafeHeartRateField.setText(
                exercise.getMaxSafeHeartRate().toString());
    }

}
