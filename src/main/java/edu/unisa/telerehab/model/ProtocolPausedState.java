package edu.unisa.telerehab.model;

/**
 * Protocol session paused by the clinician (ordinary pause).
 *
 * @author Francesco
 */
final class ProtocolPausedState implements ProtocolState {

    @Override
    public SessionState getType() {
        return SessionState.PAUSED;
    }

    @Override
    public ProtocolState resume() {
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
