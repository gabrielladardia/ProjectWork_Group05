/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Represents an exercise session suspended due to
 * a detected safety violation.
 *
 * <p>The session remains active, but exercise execution
 * cannot advance or resume through the ordinary
 * resume operation.</p>
 *
 * @author Anna
 */
final class SafetyPausedState implements ExerciseState {

    @Override
    public SessionState getType() {
        return SessionState.SAFETY_PAUSED;
    }

    @Override
    public ExerciseState stop() {
        return new StoppedState();
    }

    @Override
    public boolean isActive() {
        return true;
    }
    
    @Override
    public ExerciseState resumeAfterSafetyConfirmation() {
        return new RunningState();
    }    
}

