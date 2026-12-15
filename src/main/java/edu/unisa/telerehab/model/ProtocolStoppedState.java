package edu.unisa.telerehab.model;

/**
 * Protocol session interrupted before completion (final state).
 *
 * @author Francesco
 */
final class ProtocolStoppedState implements ProtocolState {

    @Override
    public SessionState getType() {
        return SessionState.STOPPED;
    }
}
