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
public class RemoveExerciseCommand {

    private final TherapyProtocol protocol;
    private final ProtocolExercise exercise;
    private int originalIndex;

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
   public void execute() {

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

       protocol.removeExercise(exercise);
   }
}
