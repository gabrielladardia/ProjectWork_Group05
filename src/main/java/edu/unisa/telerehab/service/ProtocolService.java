package edu.unisa.telerehab.service;

import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.repository.ProtocolRepository;
import edu.unisa.telerehab.repository.InMemoryProtocolRepository;
import edu.unisa.telerehab.command.CommandHistory;
import edu.unisa.telerehab.command.AddExerciseCommand;
import edu.unisa.telerehab.command.RemoveExerciseCommand;
import java.util.List;
import java.util.Map;
import java.util.IdentityHashMap;

/**
 * Provides services for managing therapy protocols.
 *
 * <p>This class contains the business logic related to protocol
 * creation, validation, storage, retrieval, deletion,
 * exercise management and operation history.
 *
 * @author alisiaromano
 * @author Francesco
 */
public class ProtocolService {

    private final ProtocolRepository repository;

    private final Map<TherapyProtocol, CommandHistory> commandHistories =
            new IdentityHashMap<>();

    /**
     * Creates a protocol service with an in-memory repository.
     */
    public ProtocolService() {
        this(new InMemoryProtocolRepository());
    }

    /**
     * Creates a protocol service using the provided repository.
     *
     * @param repository the repository used to store therapy protocols
     */
    public ProtocolService(ProtocolRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates and stores a new therapy protocol.
     *
     * @param name the name of the therapy protocol
     * @param targetPatientProfile the target patient profile
     * @return the created therapy protocol
     * @throws IllegalArgumentException if the protocol data is invalid
     */
    public TherapyProtocol createProtocol(String name,
            ClinicalProfileType targetPatientProfile) {

        TherapyProtocol protocol = new TherapyProtocol(name, targetPatientProfile);

        //Validate the protocol
        if (!protocol.isValid()) {
            throw new IllegalArgumentException("Invalid therapy protocol data.");
        }

        //Store the validated protocol
        repository.add(protocol);

        return protocol;
    }

    /**
     * Returns all available therapy protocols.
     *
     * @return the list of stored therapy protocols
     */
    public List<TherapyProtocol> getProtocols() {
        return repository.findAll();
    }

    /**
     * Deletes a selected therapy protocol and its operation history.
     *
     * @param protocol the therapy protocol to delete
     * @return true if the protocol was removed, false otherwise
     * @throws IllegalArgumentException if the protocol is null
     */
    public boolean deleteProtocol(TherapyProtocol protocol) {

        //Validate the selected protocol
        if (protocol == null) {
            throw new IllegalArgumentException("Protocol cannot be null");
        }

        //Remove only the selected protocol
        boolean removed = repository.remove(protocol);

        //Remove its history only after successful deletion
        if (removed) {
            commandHistories.remove(protocol);
        }

        return removed;
    }

    /**
     * Adds a rehabilitation exercise to the end of the protocol's exercise sequence.
     *
     * <p>The operation is executed through {@link AddExerciseCommand}
     * and recorded in the protocol's command history,
     * allowing undo and redo operations.
     *
     * <p>An independent copy ({@link ProtocolExercise}) is created,
     * so later changes to the original exercise do not affect
     * the exercise parameters stored in the protocol.
     *
     * @param protocol the therapy protocol to which the exercise is added
     * @param exercise the rehabilitation exercise to add
     * @return the protocol exercise that was added
     * @throws IllegalArgumentException if the protocol or exercise is null or invalid
     */
    public ProtocolExercise addExerciseToProtocol(TherapyProtocol protocol,
            RehabilitationExercise exercise) {

        //Create the command for exercise addition
        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        //Execute and record the command in the protocol history
        getOrCreateHistory(protocol).executeCommand(command);

        return command.getAddedExercise();
    }

    /**
     * Removes a selected exercise from a therapy protocol
     * without modifying the exercise library.
     *
     * <p>The operation is executed through {@link RemoveExerciseCommand}
     * and recorded in the protocol's command history,
     * allowing undo and redo operations.
     *
     * @param protocol the therapy protocol to modify
     * @param exercise the protocol exercise to remove
     * @throws IllegalArgumentException if the protocol or exercise
     *         is invalid, or the exercise is not found
     * @throws IllegalStateException if exercise removal fails
     */
    public void removeExerciseFromProtocol(TherapyProtocol protocol,
            ProtocolExercise exercise) {

        //Create the command for exercise removal
        RemoveExerciseCommand command = new RemoveExerciseCommand(protocol, exercise);

        //Execute and record the command in the protocol history
        getOrCreateHistory(protocol).executeCommand(command);
    }

    /**
     * Returns the command history associated with the selected protocol.
     * Creates a new history if none exists.
     *
     * @param protocol the selected therapy protocol
     * @return the associated command history
     * @throws IllegalArgumentException if the protocol is null or invalid
     */
    private CommandHistory getOrCreateHistory(TherapyProtocol protocol) {

        //Validate the protocol
        if (protocol == null || !protocol.isValid()) {
            throw new IllegalArgumentException("Invalid therapy protocol.");
        }

        //Retrieve or create the protocol history
        return commandHistories.computeIfAbsent(
                protocol, key -> new CommandHistory());
    }

    /**
     * Undoes the most recent available operation
     * associated with the selected protocol.
     *
     * @param protocol the selected therapy protocol
     * @throws IllegalArgumentException if the protocol is null or invalid
     */
    public void undo(TherapyProtocol protocol) {
        getOrCreateHistory(protocol).undo();
    }

    /**
     * Redoes the most recently undone operation
     * associated with the selected protocol.
     *
     * @param protocol the selected therapy protocol
     * @throws IllegalArgumentException if the protocol is null or invalid
     */
    public void redo(TherapyProtocol protocol) {
        getOrCreateHistory(protocol).redo();
    }

    /**
     * Checks whether an undoable operation is available
     * for the selected protocol.
     *
     * @param protocol the selected therapy protocol
     * @return true if an undoable operation is available
     */
    public boolean canUndo(TherapyProtocol protocol) {

        CommandHistory history = commandHistories.get(protocol);

        return history != null && history.canUndo();
    }

    /**
     * Checks whether a redoable operation is available
     * for the selected protocol.
     *
     * @param protocol the selected therapy protocol
     * @return true if a redoable operation is available
     */
    public boolean canRedo(TherapyProtocol protocol) {

        CommandHistory history = commandHistories.get(protocol);

        return history != null && history.canRedo();
    }
}