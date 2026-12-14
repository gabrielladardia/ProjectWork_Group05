/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Represents an exercise session that has reached its configured target.
 * 
 * @author Anna
 */
final class CompletedState implements ExerciseState {

    @Override
    public SessionState getType() {
        return SessionState.COMPLETED;
    }
}

