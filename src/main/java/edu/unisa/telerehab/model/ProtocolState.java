package edu.unisa.telerehab.model;

/**
 * Defines the state-dependent behavior of a protocol session (State pattern).
 *
 * <p>Protocol states are distinct from the exercise states: besides pausing and
 * stopping, a protocol controls the advancement through its sequence of exercises
 * and the modification of its upcoming exercises. Each concrete state implements
 * only its permitted operations; unsupported operations are rejected by default.</p>
 *
 * @author Francesco
 */
interface ProtocolState {

    /**
     * Returns the public identifier of this state.
     *
     * @return the session state represented by this object
     */
    SessionState getType();

    default ProtocolState start() {
        throw new IllegalStateException("The session cannot be started");
    }

    default ProtocolState pause() {
        throw new IllegalStateException("The session is not running.");
    }

    /**
     * Suspends the protocol because of a safety violation of its current exercise.
     */
    default ProtocolState safetyPause() {
        throw new IllegalStateException("The session is not running.");
    }

    default ProtocolState resume() {
        throw new IllegalStateException("The session is not paused.");
    }

    /**
     * Resumes a safety-paused protocol after explicit clinical confirmation.
     * The ordinary {@link #resume()} is never available in the Safety-Paused state.
     */
    default ProtocolState resumeAfterSafetyConfirmation() {
        throw new IllegalStateException("The session is not safety-paused.");
    }

    default ProtocolState stop() {
        throw new IllegalStateException("The session is not active.");
    }

    /**
     * Moves the protocol to its next exercise, or completes it if no exercises remain.
     *
     * @param session the protocol session whose position is advanced
     * @return the state after the advancement
     */
    default ProtocolState advanceToNextExercise(ProtocolSession session) {
        throw new IllegalStateException("The session is not running.");
    }

    /**
     * Checks whether upcoming exercises can be added or removed in this state.
     *
     * @return true only while the protocol is running
     */
    default boolean canModifyUpcomingExercises() {
        return false;
    }

    /**
     * Checks whether the protocol is still in progress.
     *
     * @return true if the protocol is running, paused or safety-paused
     */
    default boolean isActive() {
        return false;
    }
}