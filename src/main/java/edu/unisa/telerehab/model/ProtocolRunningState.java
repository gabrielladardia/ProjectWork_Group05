package edu.unisa.telerehab.model;

/**
 * Protocol session whose current exercise is being executed.
 * It is the only state in which the protocol can advance through its
 * exercises and in which upcoming exercises can be modified.
 *
 * @author Francesco
 */
final class ProtocolRunningState implements ProtocolState {

    @Override
    public SessionState getType() {
        return SessionState.RUNNING;
    }

    @Override
    public ProtocolState pause() {
        return new ProtocolPausedState();
    }

    @Override
    public ProtocolState safetyPause() {
        return new ProtocolSafetyPausedState();
    }

    @Override
    public ProtocolState stop() {
        return new ProtocolStoppedState();
    }

    @Override
    public ProtocolState advanceToNextExercise(ProtocolSession session) {
        if (session.moveToNextExercise()) {
            return this;
        }
        return new ProtocolCompletedState();
    }

    @Override
    public boolean canModifyUpcomingExercises() {
        return true;
    }

    @Override
    public boolean isActive() {
        return true;
    }
}
