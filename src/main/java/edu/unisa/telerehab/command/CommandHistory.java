/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.command;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Manages the history of undoable and redoable commands.
 *
 * @author alisiaromano
 */
public class CommandHistory {

    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    /**
     * Executes a new command and records it in the undo history.
     * Clears the redo history only after successful execution.
     *
     * @param command the command to execute
     * @throws IllegalArgumentException if the command is null
     */
    public void executeCommand(Command command) {

        if (command == null) {
            throw new IllegalArgumentException("Invalid command");
        }

        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    /**
     * Undoes the most recent available command.
     * Transfers it to the redo history after successful execution.
     * Does nothing if the undo history is empty.
     */
    public void undo() {

        if (undoStack.isEmpty()) {
            return;
        }

        Command command = undoStack.peek();

        command.undo();
        undoStack.pop();
        redoStack.push(command);
    }

    /**
     * Redoes the most recently undone command.
     * Transfers it to the undo history after successful execution.
     * Does nothing if the redo history is empty.
     */
    public void redo() {

        if (redoStack.isEmpty()) {
            return;
        }

        Command command = redoStack.peek();

        command.redo();
        redoStack.pop();
        undoStack.push(command);
    }

    /**
     * Checks whether an undoable command is available.
     *
     * @return true if the undo history is not empty
     */
    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    /**
     * Checks whether a redoable command is available.
     *
     * @return true if the redo history is not empty
     */
    public boolean canRedo() {
        return !redoStack.isEmpty();
    }
}