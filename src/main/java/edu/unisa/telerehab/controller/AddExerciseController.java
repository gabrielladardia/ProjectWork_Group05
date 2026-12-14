package edu.unisa.telerehab.controller;

import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.service.ProtocolService;
import edu.unisa.telerehab.view.ExerciseListCells;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

/**
 * Controller of the view for adding rehabilitation exercises
 * to a therapy protocol (AddExerciseView.fxml).
 *
 * It handles the "Add" action: it takes the exercise selected by the user,
 * asks ProtocolService to add it to the protocol and updates the view.
 * @author Francesco
 */
public class AddExerciseController {

    // Components defined in AddExerciseView.fxml (same names as the fx:id)
    @FXML private Label protocolNameLabel;
    @FXML private ListView<RehabilitationExercise> availableExercisesList;
    @FXML private ListView<ProtocolExercise> protocolExercisesList;
    @FXML private Button addExerciseButton;

    private ProtocolService protocolService;

    /** The protocol being edited. */
    private TherapyProtocol protocol;

    /**
     * Called automatically by JavaFX after the FXML has been loaded.
     * Sets how the exercises are displayed and when the button is enabled.
     */
    @FXML
    private void initialize() {
        availableExercisesList.setCellFactory(list -> new ExerciseListCells.RehabilitationExerciseCell());
        protocolExercisesList.setCellFactory(list -> new ExerciseListCells.ProtocolExerciseCell());

        // The "Add" button is enabled only when an exercise is selected
        addExerciseButton.disableProperty().bind(
            availableExercisesList.getSelectionModel().selectedItemProperty().isNull()
        );
    }

    /**
     * Passes to the view the protocol to edit, the exercises that can be added
     * and the shared protocol service.
     * Must be called after loading the FXML, before showing the window.
     *
     * @param protocol the therapy protocol to edit
     * @param availableExercises the exercises the user can choose from
     * @param protocolService the shared protocol service
     * @throws IllegalArgumentException if the protocol or service is null
     */
    public void setData(TherapyProtocol protocol,
            List<RehabilitationExercise> availableExercises,
            ProtocolService protocolService) {

        if (protocol == null) {
            throw new IllegalArgumentException("Therapy protocol is required.");
        }

        if (protocolService == null) {
            throw new IllegalArgumentException("Protocol service is required.");
        }

        this.protocol = protocol;
        this.protocolService = protocolService;

        protocolNameLabel.setText("Protocol: " + protocol.getName());
        availableExercisesList.getItems().setAll(
            availableExercises == null ? List.of() : availableExercises
        );
        refreshProtocolExercises();
    }

    /**
     * Handles the click on the "Add" button.
     * Adds the selected exercise to the protocol, or shows an error
     * if the exercise or the protocol is not valid.
     */
    @FXML
    private void onAddExercise() {
        RehabilitationExercise selected = availableExercisesList.getSelectionModel().getSelectedItem();
        if (selected == null || protocol == null) {
            return;
        }

        try {
            ProtocolExercise added = protocolService.addExerciseToProtocol(protocol, selected);

            refreshProtocolExercises();
            // Highlight the exercise just added
            protocolExercisesList.getSelectionModel().select(added);
            protocolExercisesList.scrollTo(added);

        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Reloads the protocol exercises in the list.
     * Needed because getExercises() returns a copy of the list.
     */
    private void refreshProtocolExercises() {
        protocolExercisesList.getItems().setAll(protocol.getExercises());
    }

    /** Shows an error dialog with the given message. */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Cannot add exercise");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}