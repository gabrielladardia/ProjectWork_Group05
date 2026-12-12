/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.command;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Manages the history of undoable and redoable commands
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
}