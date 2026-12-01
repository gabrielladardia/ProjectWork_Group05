package edu.unisa.telerehab.controller;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.service.ProtocolService;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.control.Alert;

/**
 * Controller of the view for creating therapy protocols
 * (CreateProtocolView.fxml).
 * @author alisiaromano
 */

public class CreateProtocolController {

    //Components defined in CreateProtocolView.fxml
    @FXML private TextField protocolNameField;
    @FXML private ComboBox<ClinicalProfileType> patientProfileComboBox;
    @FXML private ListView<TherapyProtocol> protocolListView;

    private ProtocolService protocolService = new ProtocolService();

    /**
     * Initializes the protocol creation view.
     */
    @FXML
    private void initialize() {

        //Load available patient profiles
        patientProfileComboBox.getItems().setAll(ClinicalProfileType.values());

        //Set how protocols are displayed
        protocolListView.setCellFactory(list -> new ListCell<TherapyProtocol>() {
            @Override
            protected void updateItem(TherapyProtocol protocol, boolean empty) {
                super.updateItem(protocol, empty);

                if (empty || protocol == null) {
                    setText(null);
                } else {
                    setText(protocol.getName() + " - "+ protocol.getTargetPatientProfile());
                }
            }
        });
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
            //Create and store the protocol
            protocolService.createProtocol(name, profile);

            //Update the protocol list
            protocolListView.getItems().setAll(
                    protocolService.getProtocols()
            );

            //Clear the form
            protocolNameField.clear();
            patientProfileComboBox.setValue(null);

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Shows an error dialog with the given message.
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Cannot create protocol");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}