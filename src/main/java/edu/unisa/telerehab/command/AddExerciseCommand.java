/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.command;

import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;

/**
 * Represents the addition of an exercise to a therapy
 * protocol, supporting undo and redo operations.
 *
 * @author alisiaromano
 */
public class AddExerciseCommand implements Command {

    private final TherapyProtocol protocol;
    private final RehabilitationExercise exercise;
    private ProtocolExercise addedExercise;
    private int originalIndex = -1;
    private boolean executed = false;

    /**
     * Creates a command for adding an exercise to a therapy protocol.
     *
     * @param protocol the therapy protocol to modify
     * @param exercise the rehabilitation exercise to add
     */
    public AddExerciseCommand(TherapyProtocol protocol, RehabilitationExercise exercise) {

        this.protocol = protocol;
        this.exercise = exercise;
    }

    /**
     * Adds an independent exercise instance to the protocol
     * and stores its original position.
     *
     * @throws IllegalStateException if the command has already been executed
     * @throws IllegalArgumentException if the protocol or exercise is invalid
     */
    @Override
    public void execute() {

        if (addedExercise != null) {
            throw new IllegalStateException("Command already executed");
        }

        //Validate the protocol
        if (protocol == null || !protocol.isValid()) {
            throw new IllegalArgumentException("Invalid therapy protocol");
        }

        //Validate the exercise
        if (exercise == null || !exercise.isValid()) {
            throw new IllegalArgumentException("Invalid rehabilitation exercise");
        }

        //Create an independent exercise instance
        ProtocolExercise protocolExercise = new ProtocolExercise(exercise);
        int insertionIndex = protocol.getExercises().size();

        //Append the exercise to the protocol
        protocol.addExercise(protocolExercise);

        //Store the added instance and its position
        addedExercise = protocolExercise;
        originalIndex = insertionIndex;
        executed = true;
    }

    /**
     * Undoes the addition by removing only the exercise
     * instance previously added by this command.
     *
     * @throws IllegalStateException if undo is not allowed or removal fails
     */
    @Override
    public void undo() {

        if (!executed) {
            throw new IllegalStateException("Undo is not allowed");
        }

        //Remove only the added exercise instance
        if (!protocol.removeExercise(addedExercise)) {
            throw new IllegalStateException("Exercise removal failed");
        }

        executed = false;
    }

    /**
     * Redoes the addition by restoring the same exercise
     * instance at its original position.
     *
     * @throws IllegalStateException if redo is not allowed
     * @throws IllegalArgumentException if the insertion index is invalid
     */
    @Override
    public void redo() {

        if (executed || addedExercise == null) {
            throw new IllegalStateException("Redo is not allowed");
        }

        //Restore the exercise at its original position
        protocol.insertExercise(originalIndex, addedExercise);
        executed = true;
    }

    /**
     * Returns the exercise instance added to the protocol.
     *
     * @return the added protocol exercise, or null before execution
     */
    public ProtocolExercise getAddedExercise() {
        return addedExercise;
    }
}