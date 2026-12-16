/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.SafetyViolation;
import java.util.List;

/**
 * Observer of safety-related session state transitions.
 *
 * @author Anna
 */
public interface SafetySessionListener {

    /**
     * Notifies that execution has been suspended
     * due to safety violations.
     *
     * @param violations the violations that triggered the pause
     */
    void onSafetyPaused(List<SafetyViolation> violations);

    /**
     * Notifies that the safety pause has ended
     * through authorized resumption or session termination.
     */
    void onSafetyPauseEnded();
    
    /**
     * Notifies the current safety violations detected
     * during recovery.
     *
     * @param violations the current violations, or an empty
     *                   list if all monitored parameters are safe
     */
    default void onSafetyViolationsUpdated(
            List<SafetyViolation> violations) {
    }    
}
