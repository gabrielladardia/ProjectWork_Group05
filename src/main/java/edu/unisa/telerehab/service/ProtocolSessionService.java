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
        if (currentSession == null ||
                currentSession.getState() != SessionState.RUNNING) {
            throw new IllegalStateException("The protocol is not running.");
        }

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