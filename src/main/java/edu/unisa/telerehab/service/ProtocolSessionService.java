/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.ProtocolSession;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.telerehab.model.ExerciseSession;

/**
 * Coordinates the execution of therapy protocols
 * @author alisiaromano
 */
public class ProtocolSessionService {

    private ProtocolSession currentSession;
    private final ExerciseSessionService exerciseSessionService;

    public ProtocolSessionService(ExerciseSessionService exerciseSessionService) {
        this.exerciseSessionService = exerciseSessionService;
    }

    public ProtocolSession startProtocol(TherapyProtocol protocol) {

        //Prevent overlapping sessions
        if (hasActiveSession() || exerciseSessionService.hasActiveSession() || exerciseSessionService.isTelemetryActive()) {
            throw new IllegalStateException("Another session is already active.");
        }

        //Create and start the protocol session
        ProtocolSession session = new ProtocolSession(protocol);
        session.start();

        //Start the first exercise
        startCurrentExercise(session);

        currentSession = session;
        return currentSession;
    }

    public void advanceSession(int deltaSeconds) {

        //Check that the protocol is running
        if (currentSession == null
                || currentSession.getState() != SessionState.RUNNING) {
            throw new IllegalStateException("The protocol is not running.");
        }

        //Advance the current exercise
        exerciseSessionService.advanceSession(deltaSeconds);

        ExerciseSession exerciseSession = exerciseSessionService.getCurrentSession();

        if (exerciseSession.isCompleted()) {

            currentSession.completeCurrentExercise();

            continueProtocol();
        }
    }
    /**
     * Skips the running exercise and continues the protocol, preserving the
     * physiological simulation state.
     *
     * @throws IllegalStateException if the protocol is not running
     */
    public void skipCurrentExercise() {

        if (currentSession == null
                || currentSession.getState() != SessionState.RUNNING) {

            throw new IllegalStateException(
                    "The protocol is not running.");
        }

        //Interrupt the current exercise
        exerciseSessionService.interruptCurrentProtocolExercise();

        //Update protocol progress without counting a completion
        currentSession.skipCurrentExercise();

        //Start the next exercise or terminate the simulation
        continueProtocol();
    }
    /**
    * Continues protocol execution or terminates telemetry when no exercises
     * remain.
     */
    private void continueProtocol() {

        if (currentSession.getState() == SessionState.RUNNING) {

            startCurrentExercise(currentSession);

        } else {

            exerciseSessionService.terminateTelemetry();
        }
    }
    /**
    * Removes an upcoming exercise from the running protocol.
     *
     * @param position the index of the exercise to remove
     * @throws IllegalStateException if the protocol is not running
     * @throws IllegalArgumentException if the position is invalid
     */
    public void removeUpcomingExercise(int position) {

        if (currentSession == null || currentSession.getState() != SessionState.RUNNING) {
            throw new IllegalStateException("The protocol is not running.");
        }

        currentSession.removeUpcomingExercise(position);
    }
    public ProtocolSession getCurrentSession() {
        return currentSession;
    }

    public boolean hasActiveSession() {
        return currentSession != null && (currentSession.getState() == SessionState.RUNNING || currentSession.getState() == SessionState.PAUSED);
    }

    private void startCurrentExercise(ProtocolSession session) {

        exerciseSessionService.startProtocolExercise(session.getCurrentExercise().toRehabilitationExercise(),session.getTargetPatientProfile());
    }
}