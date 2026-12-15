package edu.unisa.telerehab.model;

/**
 * Protocol session suspended because a safety violation was detected
 * during its current exercise.
 *
 * <p>The protocol remains active and keeps its position, but it cannot
 * advance to the next exercise, modify its upcoming exercises or be
 * resumed through the ordinary resume operation. It can be stopped, or
 * resumed through the dedicated transition used after clinical confirmation.</p>
 *
 * @author Francesco
 */
final class ProtocolSafetyPausedState implements ProtocolState {

    @Override
    public SessionState getType() {
        return SessionState.SAFETY_PAUSED;
    }

    @Override
    public ProtocolState resumeAfterSafetyConfirmation() {
        return new ProtocolRunningState();
    }

    @Override
    public ProtocolState stop() {
        return new ProtocolStoppedState();
    }

    @Override
    public boolean isActive() {
        return true;
    }
}