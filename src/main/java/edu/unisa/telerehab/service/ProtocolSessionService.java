package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.ProtocolSession;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;

/**
 * Coordinates the execution of therapy protocols.
 *
 * <p>Safety management is delegated to the {@link ExerciseSessionService}: it
 * evaluates every telemetry sample of the current exercise and suspends the
 * exercise when a safety violation is detected. After every start and
 * advancement, this service synchronizes the protocol with the state of its
 * current exercise: a safety-paused exercise puts the protocol in the
 * Safety-Paused state, preserving its progress and preventing the advancement
 * to the next exercise. Safety events are published only after this
 * synchronization, so listeners always observe consistent protocol and
 * exercise states.</p>
 *
 * <p>A safety-paused protocol is resumed only through a clinically authorized
 * resumption: the safety validation and the transition of the current exercise
 * are delegated to the ExerciseSessionService, then the protocol is resumed
 * and the end of the safety pause is notified once.</p>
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
        currentSession = session;

        //Start the first exercise: its initial telemetry may already be unsafe
        startCurrentExercise(session);
        synchronizeSafetyState();

        exerciseSessionService.publishPendingSafetyEvents();
        return currentSession;
    }

    /**
     * Advances the current exercise of the protocol.
     *
     * <p>While the protocol is running, the exercise advances and the protocol
     * moves to the next exercise when the current one is completed. While the
     * protocol is safety-paused, only recovery telemetry is generated: the
     * exercise progress and the protocol position do not change.</p>
     *
     * @param deltaSeconds the time step in seconds
     * @throws IllegalStateException if the protocol is neither running nor safety-paused
     */
    public void advanceSession(int deltaSeconds) {

        ensureRunningOrSafetyPaused();

        exerciseSessionService.advanceSession(deltaSeconds);

        synchronizeSafetyState();

        ExerciseSession exerciseSession = exerciseSessionService.getCurrentSession();

        //Advance only if the exercise was completed and the protocol is not safety-paused
        if (currentSession.getState() == SessionState.RUNNING && exerciseSession.isCompleted()) {
            currentSession.completeCurrentExercise();
            continueProtocol();
        }

        exerciseSessionService.publishPendingSafetyEvents();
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
     * A safety-paused protocol cannot be resumed with this operation.
     */
    public void resumeSession() {

        ensureSessionState(SessionState.PAUSED);
        exerciseSessionService.resumeSession();
        currentSession.resume();
    }

    /**
     * Checks whether the safety-paused protocol can be resumed: the latest
     * telemetry of its current exercise must be valid and free of safety violations.
     * Recovery alone never resumes the protocol: an explicit confirmation is required.
     *
     * @return true if the protocol is safety-paused and resumption is safe
     */
    public boolean canResumeSafely() {
        return isSafetyPaused() && exerciseSessionService.canResumeSafely();
    }

    /**
     * Resumes a safety-paused protocol after explicit clinical confirmation.
     *
     * <p>Safety conditions are validated again by the ExerciseSessionService
     * immediately before the transition: if a violation is present, both the
     * protocol and its current exercise remain safety-paused. Otherwise the
     * exercise and then the protocol return to RUNNING from their preserved
     * progress, exercise-based telemetry is restored without resetting the
     * simulation, and the end of the safety pause is notified once, after
     * both sessions have been synchronized.</p>
     *
     * @throws IllegalStateException if the protocol is not safety-paused or
     *                               if safety conditions do not allow resumption
     */
    public void resumeAfterSafetyConfirmation() {

        if (!isSafetyPaused()) {
            throw new IllegalStateException("The protocol is not safety-paused.");
        }

        //Validates safety again and resumes the exercise, or throws leaving both sessions safety-paused
        exerciseSessionService.resumeAfterSafetyConfirmation();

        currentSession.resumeAfterSafetyConfirmation();

        //The end of the safety pause is notified only after both sessions are running
        exerciseSessionService.publishPendingSafetyEvents();
    }

    /**
     * Stops the protocol and terminates telemetry simulation.
     * If the protocol was safety-paused, the end of the safety pause
     * is notified after both sessions have been stopped.
     */
    public void stopSession() {

        if (!hasActiveSession()) {
            throw new IllegalStateException("No active protocol session.");
        }

        exerciseSessionService.stopSession();
        currentSession.stop();

        exerciseSessionService.publishPendingSafetyEvents();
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

        exerciseSessionService.publishPendingSafetyEvents();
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
     * when no exercises remain. The initial telemetry of the next
     * exercise may already be unsafe, so the safety state is synchronized.
     */
    private void continueProtocol() {

        if (currentSession.getState() == SessionState.RUNNING) {
            startCurrentExercise(currentSession);
            synchronizeSafetyState();
        } else {
            exerciseSessionService.terminateTelemetry();
        }
    }

    /**
     * Aligns the protocol state with the state of its current exercise:
     * when the exercise has been safety-paused, the running protocol is
     * safety-paused too. The exercise state is the single source of truth.
     */
    private void synchronizeSafetyState() {

        ExerciseSession exerciseSession = exerciseSessionService.getCurrentSession();

        if (exerciseSession != null
                && exerciseSession.getState() == SessionState.SAFETY_PAUSED
                && currentSession.getState() == SessionState.RUNNING) {
            currentSession.safetyPause();
        }
    }

    public ProtocolSession getCurrentSession() {
        return currentSession;
    }

    /**
     * Checks whether a protocol is in progress.
     *
     * @return true if the protocol is running, paused or safety-paused
     */
    public boolean hasActiveSession() {
        return currentSession != null && currentSession.isActive();
    }

    /**
     * Checks whether the current protocol is suspended because of a safety violation.
     *
     * @return true if the protocol is in the Safety-Paused state
     */
    public boolean isSafetyPaused() {
        return currentSession != null && currentSession.getState() == SessionState.SAFETY_PAUSED;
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

    /**
     * Ensures that the current protocol can generate telemetry:
     * exercise telemetry while running, recovery telemetry while safety-paused.
     */
    private void ensureRunningOrSafetyPaused() {

        if (currentSession == null
                || (currentSession.getState() != SessionState.RUNNING
                    && currentSession.getState() != SessionState.SAFETY_PAUSED)) {
            throw new IllegalStateException("The protocol is not running.");
        }
    }
}