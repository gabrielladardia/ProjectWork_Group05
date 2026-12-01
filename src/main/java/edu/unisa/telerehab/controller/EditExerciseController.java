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

/**
 ** Controller responsible for the rehabilitation
 * exercise editing view.
 * Loads the current parameters of the selected exercise
 * and manages the clinician's interactions with the view.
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
    /**
    * Initializes the UI after the FXML file is loaded.
    * Populates the dropdown with all available intensity levels.
    */
    @FXML
    private void initialize() {

        intensityComboBox.getItems().setAll(IntensityLevel.values());

    }

}
