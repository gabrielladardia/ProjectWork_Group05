/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package edu.unisa.telerehab.command;

/**
 * Defines the common contract for reversible protocol modifications.
 *
 * @author alisiaromano
 */
public interface Command {

    /**
     * Executes the operation.
     */
    void execute();

    /**
     * Reverses the executed operation.
     */
    void undo();

    /**
     * Restores the previously undone operation.
     */
    void redo();
}