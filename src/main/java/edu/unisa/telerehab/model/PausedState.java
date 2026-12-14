/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Represents an exercise session temporarily paused by the clinician.
 * 
 * @author Anna
 */
final class PausedState implements ExerciseState {

    @Override
    public SessionState getType() {
        return SessionState.PAUSED;
    }

    @Override
    public ExerciseState resume() {
        return new RunningState();
    }

    @Override
    public ExerciseState stop() {
        return new StoppedState();
    }

    @Override
    public boolean isActive() {
        return true;
    }
}

