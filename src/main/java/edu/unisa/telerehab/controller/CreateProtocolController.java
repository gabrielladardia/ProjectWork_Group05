package edu.unisa.telerehab.controller;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.service.ProtocolService;
import edu.unisa.telerehab.service.ExerciseService;
import edu.unisa.telerehab.view.ExerciseListCells;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Modality;
import java.io.IOException;

/**
 * Manages the creation, visualization and deletion
 * of therapy protocols (CreateProtocolView.fxml).
 * @author alisiaromano
 */
public class CreateProtocolController {

    //Components used to create, list and delete therapy protocols
    @FXML private TextField protocolNameField;
    @FXML private ComboBox<ClinicalProfileType> patientProfileComboBox;
    @FXML private ListView<TherapyProtocol> protocolListView;
    @FXML private Button deleteProtocolButton;

    //Components used to display the selected protocol details
    @FXML private Label selectedProtocolNameLabel;
    @FXML private Label selectedProtocolProfileLabel;
    @FXML private ListView<ProtocolExercise> protocolExercisesListView;

    //Components used to manage protocol operation history
    @FXML private Button undoButton;
    @FXML private Button redoButton;

    private ProtocolService protocolService = new ProtocolService();
    private ExerciseService exerciseService;

    /**
     * Initializes the protocol view and its components.
     */
    @FXML
    private void initialize() {

        //Load available patient profiles
        patientProfileComboBox.getItems().setAll(ClinicalProfileType.values());

        //Show a message when no protocols are available
        protocolListView.setPlaceholder(new Label("No protocols available."));

        //Display each protocol with its name and patient profile
        protocolListView.setCellFactory(list -> new ListCell<TherapyProtocol>() {

            @Override
            protected void updateItem(TherapyProtocol protocol, boolean empty) {
                super.updateItem(protocol, empty);

                setText(empty || protocol == null ? null
                        : protocol.getName() + " - " + protocol.getTargetPatientProfile());
            }
        });

        //Display exercises with their parameters and execution order
        protocolExercisesListView.setCellFactory(list -> new ExerciseListCells.ProtocolExerciseCell());

        //Update protocol details and delete button when the selection changes
        protocolListView.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    showProtocolDetails(newValue);
                    deleteProtocolButton.setDisable(newValue == null);
                });
    }

    /**
     * Displays the selected protocol and its ordered exercises.
     * @param protocol the selected therapy protocol
     */
    private void showProtocolDetails(TherapyProtocol protocol) {

        updateHistoryControls(protocol);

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
     * Updates the availability of undo and redo operations
     * for the selected protocol.
     *
     * @param protocol the selected therapy protocol
     */
    private void updateHistoryControls(TherapyProtocol protocol) {

        undoButton.setDisable(!protocolService.canUndo(protocol));
        redoButton.setDisable(!protocolService.canRedo(protocol));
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

        refreshProtocolList();
    }

    //Set the shared exercise service
    public void setExerciseService(ExerciseService exerciseService) {
        if (exerciseService == null) {
            throw new IllegalArgumentException("Exercise service is required.");
        }

        this.exerciseService = exerciseService;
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

            refreshProtocolList();

            //Reset the creation form after successful creation
            protocolNameField.clear();
            patientProfileComboBox.setValue(null);

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Handles the deletion of the selected therapy protocol.
     */
    @FXML
    private void onDeleteProtocol() {

        //Get the selected protocol
        TherapyProtocol protocol = protocolListView.getSelectionModel().getSelectedItem();

        if (protocol == null) {
            return;
        }

        //Ask for confirmation
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete protocol");
        confirmation.setHeaderText(null);
        confirmation.setContentText("Delete " + protocol.getName() + "?");

        //Delete the protocol and update the list
        if (confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK && protocolService.deleteProtocol(protocol)) {

            protocolListView.getSelectionModel().clearSelection();
            refreshProtocolList();
        }
    }

    /**
     * Refreshes the list of available therapy protocols.
     */
    private void refreshProtocolList() {
        protocolListView.getItems().setAll(protocolService.getProtocols());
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

    /**
     * Opens the exercise selection view for the selected protocol.
     */
    @FXML
    private void onAddExercise() {

        TherapyProtocol protocol = protocolListView.getSelectionModel()
                .getSelectedItem();

        if (protocol == null) {
            return;
        }

        try {
            //Load the exercise selection view
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/edu/unisa/telerehab/view/AddExerciseView.fxml"));

            Stage stage = new Stage();
            stage.setScene(new Scene(loader.load()));

            //Pass the selected protocol, available exercises and shared service
            AddExerciseController controller = loader.getController();
            controller.setData(protocol, exerciseService.getAllExercises(), protocolService);

            //Display the exercise selection window
            stage.setTitle("Add Exercise to Protocol");
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(protocolListView.getScene().getWindow());
            stage.showAndWait();

            //Refresh the selected protocol details
            showProtocolDetails(protocol);

        } catch (IOException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setContentText("Unable to open the exercise selection view.");
            alert.showAndWait();
        }
    }

    /**
     * Undoes the most recent operation on the selected protocol.
     */
    @FXML
    private void onUndo() {

        TherapyProtocol protocol = protocolListView.getSelectionModel()
                .getSelectedItem();

        if (protocol == null) {
            return;
        }

        protocolService.undo(protocol);

        showProtocolDetails(protocol);
    }

    /**
     * Redoes the most recently undone operation
     * on the selected protocol.
     */
    @FXML
    private void onRedo() {

        TherapyProtocol protocol = protocolListView.getSelectionModel()
                .getSelectedItem();

        if (protocol == null) {
            return;
        }

        protocolService.redo(protocol);

        showProtocolDetails(protocol);
    }
}