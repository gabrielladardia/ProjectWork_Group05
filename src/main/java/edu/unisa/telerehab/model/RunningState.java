/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Represents an exercise session in execution.
 * 
 * @author Anna
 */
final class RunningState implements ExerciseState {

    @Override
    public SessionState getType() {
        return SessionState.RUNNING;
    }

    @Override
    public ExerciseState pause() {
        return new PausedState();
    }
    
    @Override
    public ExerciseState safetyPause() {
        return new SafetyPausedState();
    }    

    @Override
    public ExerciseState stop() {
        return new StoppedState();
    }

    @Override
    public ExerciseState skip() {
        return new SkippedState();
    }

    @Override
    public ExerciseState advance(ExerciseSession session,
                                 int deltaSeconds) {
        if (session.advanceProgress(deltaSeconds)) {
            return new CompletedState();
        }

        return this;
    }

    @Override
    public boolean isActive() {
        return true;
    }
}

