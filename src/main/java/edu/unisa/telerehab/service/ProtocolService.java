package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.TherapyProtocol;

/**
 * Provides services for managing therapy protocols.
 *
 * This class contains the business logic related to the composition
 * of a therapy protocol, such as adding rehabilitation exercises to it.
 * @author Francesco
 */
public class ProtocolService {

    /**
     * Adds a rehabilitation exercise to the end of the protocol's exercise sequence.
     *
     * The exercise is not added directly: an independent copy
     * ({@link ProtocolExercise}) is created, so later changes to the original
     * exercise do not affect the protocol.
     *
     * @param protocol the therapy protocol to which the exercise is added
     * @param exercise the rehabilitation exercise selected from the available ones
     * @return the protocol exercise that was added to the protocol
     * @throws IllegalArgumentException if the protocol is null or invalid,
     *         or if the exercise is null or invalid
     */
    public ProtocolExercise addExerciseToProtocol(TherapyProtocol protocol,
                                                  RehabilitationExercise exercise) {
        // Validate the protocol
        if (protocol == null || !protocol.isValid()) {
            throw new IllegalArgumentException("Invalid therapy protocol.");
        }

        // Validate the exercise
        if (exercise == null || !exercise.isValid()) {
            throw new IllegalArgumentException("Invalid rehabilitation exercise.");
        }

        // Create an independent copy and append it to the protocol
        ProtocolExercise protocolExercise = new ProtocolExercise(exercise);
        protocol.addExercise(protocolExercise);

        return protocolExercise;
    }
}
