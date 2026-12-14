package edu.unisa.telerehab.model;

/**
 * Represents the execution state of an exercise session.
 *
 * <p>The transitions to PAUSED and STOPPED are implemented by the user stories
 * that pause, resume and stop a session (US1.15 – US1.17).</p>
 */
public enum SessionState {
    
    /** The session has been created but not started yet. */
    IDLE,
    
    /** The exercise is being executed. */
    RUNNING,
    
    /** The execution has been temporarily suspended and can be resumed. */
    PAUSED,
    
    /** The execution has been suspended due to a safety violation. */
    SAFETY_PAUSED,   
    
    /** The execution has been interrupted before completion. */
    STOPPED,
    
    /** The configured duration or target repetitions have been reached. */
    COMPLETED,
    
    /** The exercise has been skipped before completion. */
    SKIPPED
}
