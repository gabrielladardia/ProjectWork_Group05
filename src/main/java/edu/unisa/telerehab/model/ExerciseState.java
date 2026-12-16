/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */

package edu.unisa.telerehab.model;

/**
 * Defines the state-dependent behavior of an exercise session.
 *
 * Each concrete state implements its permitted operations.
 * Unsupported operations are rejected by default.
 * 
 * @author Anna
 */
interface ExerciseState {

    SessionState getType();

    default ExerciseState start() {
        throw new IllegalStateException(
                "The session has already been started.");
    }

    default ExerciseState pause() {
        throw new IllegalStateException(
                "The session is not running.");
    }
    
    /**
     * Suspends execution due to a safety violation.
     *
     * @return the next execution state
     * @throws IllegalStateException if the session is not running
     */
    default ExerciseState safetyPause() {
        throw new IllegalStateException(
                "The session is not running.");
    }

    default ExerciseState resume() {
        throw new IllegalStateException(
                "The session is not paused.");
    }
    
    /**
     * Resumes execution following clinical authorization.
     *
     * @return the next execution state
     * @throws IllegalStateException if the session is not safety-paused
     */
    default ExerciseState resumeAfterSafetyConfirmation() {
        throw new IllegalStateException(
                "The session is not safety-paused.");
    }    

    default ExerciseState stop() {
        throw new IllegalStateException(
                "The session is not active.");
    }

    default ExerciseState skip() {
        throw new IllegalStateException(
                "The session is not running.");
    }

    default ExerciseState advance(ExerciseSession session,
                                  int deltaSeconds) {
        throw new IllegalStateException(
                "The session is not running.");
    }

    default boolean isActive() {
        return false;
    }
}

