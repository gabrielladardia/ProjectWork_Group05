/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.command;

import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.ProtocolExercise;

/**
 * Represents the removal of an exercise from a therapy
 * protocol, supporting undo and redo operations.
 *
 * @author gabrielladardia
 */
public class RemoveExerciseCommand implements Command {

    private final TherapyProtocol protocol;
    private final ProtocolExercise exercise;
    private int originalIndex;
    private boolean executed = false;
    
    public RemoveExerciseCommand(TherapyProtocol protocol,
                                 ProtocolExercise exercise) {
        this.protocol = protocol;
        this.exercise = exercise;
        this.originalIndex = -1;
    }
    /**
    * Removes the selected exercise and stores its original position.
    *
    * @throws IllegalArgumentException if the protocol or exercise
    * is invalid, or the exercise is not found
    */
    @Override
   public void execute() {
        if (executed) {
           throw new IllegalStateException(
                   "Command already executed.");
       }
       if (protocol == null || !protocol.isValid()) {
           throw new IllegalArgumentException(
                   "Invalid therapy protocol.");
       }

       if (exercise == null) {
           throw new IllegalArgumentException(
                   "Invalid protocol exercise.");
       }

       originalIndex = protocol.getExercises().indexOf(exercise);

       if (originalIndex == -1) {
           throw new IllegalArgumentException(
                   "Exercise not found in the protocol.");
       }

        if (!protocol.removeExercise(exercise)) {
            throw new IllegalStateException(
                    "Exercise removal failed.");
        }

        executed = true;
    }
   
    /**
     * Restores the removed exercise at its original position.
     *
     * @throws IllegalStateException if undo is not allowed
     */
    @Override
    public void undo() {

        if (!executed) {
            throw new IllegalStateException(
                    "Undo is not allowed.");
        }

        protocol.insertExercise(originalIndex, exercise);

        executed = false;
    }
   /**
    * Removes the previously restored exercise again.
    *
    * @throws IllegalStateException if redo is not allowed
    */
    @Override
    public void redo() {

        if (executed || originalIndex == -1) {
            throw new IllegalStateException(
                    "Redo is not allowed.");
        }

        if (protocol.getExercises().indexOf(exercise) != originalIndex) {
            throw new IllegalStateException(
                    "Exercise is not in its original position.");
        }

        if (!protocol.removeExercise(exercise)) {
            throw new IllegalStateException(
                    "Exercise removal failed.");
        }

       executed = true;
   }
}
