package edu.unisa.telerehab.controller;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.service.ProtocolService;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import edu.unisa.telerehab.view.ExerciseListCells;

/**
 * Manages the creation and visualization of therapy protocols
 * (CreateProtocolView.fxml).
 * @author alisiaromano
 */

public class CreateProtocolController {

    //Components used to create and list therapy protocols
    @FXML private TextField protocolNameField;
    @FXML private ComboBox<ClinicalProfileType> patientProfileComboBox;
    @FXML private ListView<TherapyProtocol> protocolListView;

    //Components used to display the selected protocol details
    @FXML private Label selectedProtocolNameLabel;
    @FXML private Label selectedProtocolProfileLabel;
    @FXML private ListView<ProtocolExercise> protocolExercisesListView;

    private ProtocolService protocolService = new ProtocolService();

    /**
     * Initializes the protocol view and its components.
     */
    
    @FXML
    private void initialize() {

        //Load available patient profiles
        patientProfileComboBox.getItems().setAll(ClinicalProfileType.values());

        //Show a message when no protocols are available
        protocolListView.setPlaceholder(new Label("No protocols available."));
        
        // Display each protocol with its name and patient profile
        protocolListView.setCellFactory(list -> new ListCell<TherapyProtocol>() {
            
            @Override
            protected void updateItem(TherapyProtocol protocol, boolean empty) {
                super.updateItem(protocol, empty);

                if (empty || protocol == null) {
                    setText(null);
                } else {
                    setText(protocol.getName() + " - " + protocol.getTargetPatientProfile());
                }
            }
        });

        // Display exercises with their parameters and execution order
        protocolExercisesListView.setCellFactory(
            list -> new ExerciseListCells.ProtocolExerciseCell()
        );

        //Update protocol details whenever the selection changes
        protocolListView.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    showProtocolDetails(newValue);
                });
    }

    /**
     * Displays the selected protocol and its ordered exercises.
     * @param protocol the selected therapy protocol
     */
    private void showProtocolDetails(TherapyProtocol protocol) {

        //Clear the details when no protocol is selected
        if (protocol == null) {
            selectedProtocolNameLabel.setText("Name: -");
            selectedProtocolProfileLabel.setText("Target patient profile: -");
            protocolExercisesListView.getItems().clear();
            return;
        }

        //Display the selected protocol name and patient profile
        selectedProtocolNameLabel.setText("Name: " + protocol.getName());

        selectedProtocolProfileLabel.setText("Target patient profile: " + protocol.getTargetPatientProfile());

        //Load associated exercises in execution order
        protocolExercisesListView.getItems().setAll(protocol.getExercises());
    }

    /**
     * Sets the shared protocol service.
     * @param protocolService the shared protocol service
     */
    public void setData(ProtocolService protocolService) {

        if (protocolService == null) {
            throw new IllegalArgumentException("Protocol service is required.");
        }

        this.protocolService = protocolService;

        //Load protocols from the shared repository through the service
        protocolListView.getItems().setAll(protocolService.getProtocols());
    }

    /**
     * Handles the creation of a new therapy protocol.
     */
    @FXML
    private void onCreateProtocol() {

        //Read the data entered by the clinician
        String name = protocolNameField.getText();
        ClinicalProfileType profile = patientProfileComboBox.getValue();

        try {
            //Create, validate and store the protocol
            protocolService.createProtocol(name, profile);

            //Refresh the list with the stored protocols
            protocolListView.getItems().setAll(
                    protocolService.getProtocols()
            );

            //Reset the creation form after successful creation
            protocolNameField.clear();
            patientProfileComboBox.setValue(null);

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Shows an error dialog with the given message.
     * @param message the validation error message
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Cannot create protocol");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    /**
    * Handles the removal of the selected exercise
    * and refreshes the displayed protocol sequence.
    */
   @FXML
   private void onRemoveExercise() {
       // Retrieve the selected protocol.
       TherapyProtocol protocol = protocolListView
               .getSelectionModel().getSelectedItem();

       // Retrieve the selected protocol exercise.
       ProtocolExercise exercise = protocolExercisesListView
               .getSelectionModel().getSelectedItem();
       try {
           // Remove the exercise through the service.
           protocolService.removeExerciseFromProtocol(protocol, exercise);
           // Refresh the displayed protocol details.
           showProtocolDetails(protocol);

       } catch (IllegalArgumentException e) {

           showRemovalError(e.getMessage());
       }
   }
   /**
    * Displays an error message when exercise removal fails.
    *
    * @param message the error message to display
    */
   private void showRemovalError(String message) {

       Alert alert = new Alert(Alert.AlertType.ERROR);
       alert.setTitle("Removal failed");
       alert.setHeaderText("Unable to remove exercise");
       alert.setContentText(message);
       alert.showAndWait();
}
}