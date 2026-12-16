package edu.unisa.telerehab.model;

/**
 * Protocol session created but not started yet.
 *
 * @author Francesco
 */
final class ProtocolIdleState implements ProtocolState {

    @Override
    public SessionState getType() {
        return SessionState.IDLE;
    }

    @Override
    public ProtocolState start() {
        return new ProtocolRunningState();
    }
}
