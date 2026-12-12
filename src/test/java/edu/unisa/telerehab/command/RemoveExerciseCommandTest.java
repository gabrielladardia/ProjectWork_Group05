/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.command;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import edu.unisa.telerehab.model.TherapyProtocol;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RemoveExerciseCommandTest {

    @Test
    void testExecuteRemovesSelectedExercise() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = createExercise("Walking");
        ProtocolExercise second = createExercise("Squat");
        ProtocolExercise third = createExercise("Stretching");

        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);

        RemoveExerciseCommand command =
                new RemoveExerciseCommand(protocol, second);

        command.execute();

        assertEquals(2, protocol.getExercises().size());
        assertFalse(protocol.getExercises().contains(second));
        assertSame(first, protocol.getExercises().get(0));
        assertSame(third, protocol.getExercises().get(1));
    }
    @Test
    void testExecuteRemovesOnlySelectedInstance() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = createExercise("Squat");
        ProtocolExercise second = createExercise("Squat");

        protocol.addExercise(first);
        protocol.addExercise(second);

        RemoveExerciseCommand command =
                new RemoveExerciseCommand(protocol, second);

        command.execute();

        assertEquals(1, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
    }
    
    @Test
    void testExecuteRejectsMissingExercise() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = createExercise("Walking");
        ProtocolExercise missing = createExercise("Squat");

        protocol.addExercise(first);

        RemoveExerciseCommand command =
                new RemoveExerciseCommand(protocol, missing);

        assertThrows(IllegalArgumentException.class,
                command::execute);

        assertEquals(1, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
    }
    @Test
    void testRedoBeforeExecuteIsRejected() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise exercise = createExercise("Squat");
        protocol.addExercise(exercise);

        RemoveExerciseCommand command =
                new RemoveExerciseCommand(protocol, exercise);

        assertThrows(IllegalStateException.class, command::redo);

        assertEquals(1, protocol.getExercises().size());
        assertSame(exercise, protocol.getExercises().get(0));
    }
    @Test
    void testRedoWithoutUndoIsRejected() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise exercise = createExercise("Squat");
        protocol.addExercise(exercise);

        RemoveExerciseCommand command =
                new RemoveExerciseCommand(protocol, exercise);

        command.execute();

        assertThrows(IllegalStateException.class, command::redo);

        assertTrue(protocol.getExercises().isEmpty());
    }

    private ProtocolExercise createExercise(String name) {

        return new ProtocolExercise(
                new RehabilitationExercise(
                        name, "Leg", 30, null,
                        IntensityLevel.MEDIUM, 120));
    }
}