package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.ProtocolSession;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;

/**
 * Coordinates the execution of therapy protocols.
 *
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

        ensureSessionState(SessionState.RUNNING);

        exerciseSessionService.advanceSession(deltaSeconds);

        ExerciseSession exerciseSession = exerciseSessionService.getCurrentSession();

        if (exerciseSession.isCompleted()) {
            currentSession.completeCurrentExercise();
            continueProtocol();
        }
    }

    /**
     * Pauses the protocol and its current exercise.
     */
    public void pauseSession() {

        ensureSessionState(SessionState.RUNNING);
        exerciseSessionService.pauseSession();
        currentSession.pause();
    }

    /**
     * Resumes the protocol and its current exercise.
     */
    public void resumeSession() {

        ensureSessionState(SessionState.PAUSED);
        exerciseSessionService.resumeSession();
        currentSession.resume();
    }

    /**
     * Stops the protocol and terminates telemetry simulation.
     */
    public void stopSession() {

        if (!hasActiveSession()) {
            throw new IllegalStateException("No active protocol session.");
        }

        exerciseSessionService.stopSession();
        currentSession.stop();
    }

    /**
     * Skips the current exercise while preserving telemetry continuity.
     */
    public void skipCurrentExercise() {

        ensureSessionState(SessionState.RUNNING);

        //Interrupt the current exercise without terminating telemetry
        exerciseSessionService.interruptCurrentProtocolExercise();

        //Advance without counting the exercise as completed
        currentSession.skipCurrentExercise();

        continueProtocol();
    }
    
    /**
     * Adds an upcoming exercise to the running protocol.
     *
     * @param exercise the rehabilitation exercise to add
     * @param position the insertion index in the protocol sequence
     */
    public void addUpcomingExercise(RehabilitationExercise exercise, int position) {

        ensureSessionState(SessionState.RUNNING);

        currentSession.addUpcomingExercise(exercise, position);
    }
    
    /**
     * Removes an upcoming exercise from the running protocol.
     *
     * @param position the index of the exercise to remove
     */
    public void removeUpcomingExercise(int position) {

        ensureSessionState(SessionState.RUNNING);

        currentSession.removeUpcomingExercise(position);
    }

    /**
     * Continues protocol execution or terminates telemetry
     * when no exercises remain.
     */
    private void continueProtocol() {

        if (currentSession.getState() == SessionState.RUNNING) {
            startCurrentExercise(currentSession);
        } else {
            exerciseSessionService.terminateTelemetry();
        }
    }

    public ProtocolSession getCurrentSession() {
        return currentSession;
    }

    public boolean hasActiveSession() {
        return currentSession != null && (currentSession.getState() == SessionState.RUNNING || currentSession.getState() == SessionState.PAUSED);
    }

    private void startCurrentExercise(ProtocolSession session) {
        exerciseSessionService.startProtocolExercise(session.getCurrentExercise().toRehabilitationExercise(), session.getTargetPatientProfile());
    }

    /**
     * Ensures that the current protocol is in the required state.
     *
     * @param requiredState the required session state
     */
    private void ensureSessionState(SessionState requiredState) {

        if (currentSession == null || currentSession.getState() != requiredState) {
            throw new IllegalStateException("The protocol is not " + requiredState.name().toLowerCase() + ".");
        }
    }
}