/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.controller;

import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.service.ExerciseService;
import edu.unisa.telerehab.service.ProtocolService;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;

/**
 * Handles rehabilitation exercise deletion, confirmation dialogs and error
 * messages.
 *
 * @author gabrielladardia
 */
public class DeleteExerciseController {

    private ExerciseService exerciseService;
    private ProtocolService protocolService;

    /**
     * Initializes the controller with the shared services.
     *
     * @param exerciseService the shared exercise service
     * @param protocolService the shared protocol service
     */
    public DeleteExerciseController(ExerciseService exerciseService, ProtocolService protocolService) {
        this.exerciseService = exerciseService;
        this.protocolService = protocolService;
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Deletion failed");
        alert.setHeaderText("Unable to delete exercise");
        alert.setContentText(message);
        alert.showAndWait();
    }

    private boolean confirmDeletion(RehabilitationExercise exercise) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Exercise");
        alert.setHeaderText("Confirm deletion");
        alert.setContentText("Are you sure you want to delete \"" + exercise.getName() + "\"?");
        ButtonType deleteButton = new ButtonType("Delete", ButtonBar.ButtonData.OK_DONE);

        alert.getButtonTypes().setAll(deleteButton, ButtonType.CANCEL);

        return alert.showAndWait().filter(response -> response == deleteButton).isPresent();
    }

    public boolean handleDeleteExercise(RehabilitationExercise exercise) {
        // Check that an exercise is selected.
        if (exercise == null) {
            showError("Please select an exercise.");
            return false;
        }
        if (!confirmDeletion(exercise)) { // Request confirmation before deleting.
            return false;
        }
        try {
            exerciseService.deleteExercise(exercise, protocolService); // Delete the exercise through the service.
            return true;

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
            return false;
        }
    }

}
