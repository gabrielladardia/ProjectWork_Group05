/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Represents an exercise session that has not started yet.
 * 
 * @author Anna
 */
final class IdleState implements ExerciseState {

    @Override
    public SessionState getType() {
        return SessionState.IDLE;
    }

    @Override
    public ExerciseState start() {
        return new RunningState();
    }
}

