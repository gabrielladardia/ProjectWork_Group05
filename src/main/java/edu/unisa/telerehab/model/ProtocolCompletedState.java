package edu.unisa.telerehab.model;

/**
 * Protocol session whose exercises have all been executed (final state).
 *
 * @author Francesco
 */
final class ProtocolCompletedState implements ProtocolState {

    @Override
    public SessionState getType() {
        return SessionState.COMPLETED;
    }
}
