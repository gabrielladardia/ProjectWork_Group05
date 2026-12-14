/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Represents an exercise session interrupted before completion.
 * 
 * @author Anna
 */
final class StoppedState implements ExerciseState {

    @Override
    public SessionState getType() {
        return SessionState.STOPPED;
    }
}

