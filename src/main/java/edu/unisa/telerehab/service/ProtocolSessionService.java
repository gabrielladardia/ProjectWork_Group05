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
        ensureSessionState(SessionState.RUNNING);

        //Advance the current exercise
        exerciseSessionService.advanceSession(deltaSeconds);

        ExerciseSession exerciseSession = exerciseSessionService.getCurrentSession();

        //Move to the next exercise after completion
        if (exerciseSession.isCompleted()) {

            currentSession.completeCurrentExercise();

            if (currentSession.getState() == SessionState.RUNNING) {
                startCurrentExercise(currentSession);
            } else {
                //Terminate telemetry when the protocol is completed
                exerciseSessionService.terminateTelemetry();
            }
        }
    }
    
    /**
     * Pauses the current protocol and its running exercise,
     * preserving execution progress and telemetry simulation state.
     *
     * @throws IllegalStateException if the protocol or its
     *                               current exercise is not running
     */
    public void pauseSession() {
        ensureSessionState(SessionState.RUNNING);
        exerciseSessionService.pauseSession();
        currentSession.pause();
    }    

    /**
     * Resumes the current protocol and its paused exercise,
     * preserving execution progress and telemetry simulation state.
     *
     * @throws IllegalStateException if the protocol or its
     *                               current exercise is not paused
     */
    public void resumeSession() {
        ensureSessionState(SessionState.PAUSED);
        exerciseSessionService.resumeSession();
        currentSession.resume();
    }

    /**
     * Stops the current protocol and its active exercise,
     * terminating the associated telemetry simulation.
     *
     * @throws IllegalStateException if no protocol session
     *                               or exercise session is active
     */
    public void stopSession() {
        if (!hasActiveSession()) {
            throw new IllegalStateException("No active protocol session.");
        }

        exerciseSessionService.stopSession();
        currentSession.stop();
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

    /**
     * Ensures that the current protocol session is in the required state.
     *
     * @param requiredState the required session state
     * @throws IllegalStateException if the protocol session does not exist
     *                               or is not in the required state
     */
    private void ensureSessionState(SessionState requiredState) {
        if (currentSession == null ||
                currentSession.getState() != requiredState) {
            throw new IllegalStateException(
                    "The protocol is not " + requiredState.name().toLowerCase() + ".");
        }
    }

}