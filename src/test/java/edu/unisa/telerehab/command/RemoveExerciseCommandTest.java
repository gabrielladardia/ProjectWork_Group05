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
    
    @Test
    void testUndoRestoresExerciseAtOriginalPosition() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = createExercise("Walking");
        ProtocolExercise second = createExercise("Squat");
        ProtocolExercise third = createExercise("Stretching");

        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);

        RemoveExerciseCommand command
                = new RemoveExerciseCommand(protocol, second);

        command.execute();
        command.undo();

        assertEquals(3, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(second, protocol.getExercises().get(1));
        assertSame(third, protocol.getExercises().get(2));
    }

    @Test
    void testUndoBeforeExecuteIsRejected() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise exercise = createExercise("Squat");
        protocol.addExercise(exercise);

        RemoveExerciseCommand command
                = new RemoveExerciseCommand(protocol, exercise);

        assertThrows(IllegalStateException.class, command::undo);

        assertEquals(1, protocol.getExercises().size());
        assertSame(exercise, protocol.getExercises().get(0));
    }

    @Test
    void testConsecutiveUndoIsRejected() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise exercise = createExercise("Squat");
        protocol.addExercise(exercise);

        RemoveExerciseCommand command
                = new RemoveExerciseCommand(protocol, exercise);

        command.execute();
        command.undo();

        assertThrows(IllegalStateException.class, command::undo);

        assertEquals(1, protocol.getExercises().size());
        assertSame(exercise, protocol.getExercises().get(0));
    }

    @Test
    void testRedoRemovesRestoredExercise() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = createExercise("Squat");
        ProtocolExercise second = createExercise("Squat");
        ProtocolExercise third = createExercise("Walking");

        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);

        RemoveExerciseCommand command
                = new RemoveExerciseCommand(protocol, second);

        command.execute();
        command.undo();
        command.redo();

        assertEquals(2, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(third, protocol.getExercises().get(1));
        assertFalse(protocol.getExercises().contains(second));
    }

    @Test
    void testRepeatedUndoRedoCycles() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise exercise = createExercise("Squat");
        protocol.addExercise(exercise);

        RemoveExerciseCommand command
                = new RemoveExerciseCommand(protocol, exercise);

        command.execute();

        for (int i = 0; i < 10; i++) {

            command.undo();

            assertEquals(1, protocol.getExercises().size());
            assertSame(exercise, protocol.getExercises().get(0));

            command.redo();

            assertTrue(protocol.getExercises().isEmpty());
        }
    }
    @Test
    void testRemovalWithCommandHistory() {

        TherapyProtocol protocol = new TherapyProtocol(
                "Test Protocol", ClinicalProfileType.CARDIAC_REHAB);

        ProtocolExercise first = createExercise("Walking");
        ProtocolExercise second = createExercise("Squat");
        ProtocolExercise third = createExercise("Stretching");

        protocol.addExercise(first);
        protocol.addExercise(second);
        protocol.addExercise(third);

        CommandHistory history = new CommandHistory();

        Command command
                = new RemoveExerciseCommand(protocol, second);

        history.executeCommand(command);

        assertEquals(2, protocol.getExercises().size());
        assertTrue(history.canUndo());
        assertFalse(history.canRedo());

        history.undo();

        assertEquals(3, protocol.getExercises().size());
        assertSame(second, protocol.getExercises().get(1));
        assertFalse(history.canUndo());
        assertTrue(history.canRedo());

        history.redo();

        assertEquals(2, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(third, protocol.getExercises().get(1));
        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
}
    private ProtocolExercise createExercise(String name) {

        return new ProtocolExercise(
                new RehabilitationExercise(
                        name, "Leg", 30, null,
                        IntensityLevel.MEDIUM, 120));
    }
}