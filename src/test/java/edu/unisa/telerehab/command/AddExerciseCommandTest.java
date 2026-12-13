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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the execution, undo and redo
 * of exercise addition commands.
 * @author alisiaromano
 */

class AddExerciseCommandTest {

    private TherapyProtocol protocol;
    private RehabilitationExercise exercise;

    @BeforeEach
    void setUp() {

        protocol = new TherapyProtocol("Cardiac Rehabilitation", ClinicalProfileType.CARDIAC_REHAB);

        exercise = new RehabilitationExercise("Walking", "Leg", 60, null, IntensityLevel.LOW, 110);
        
    }

    //Helper method to verify exercise parameters
    private void assertExerciseParameters(ProtocolExercise actual) {

        assertEquals(exercise.getName(), actual.getName());
        assertEquals(exercise.getAnatomicalDistrict(), actual.getAnatomicalDistrict());
        assertEquals(exercise.getDuration(), actual.getDuration());
        assertEquals(exercise.getTargetRepetitions(), actual.getTargetRepetitions());
        assertEquals(exercise.getIntensityLevel(), actual.getIntensityLevel());
        assertEquals(exercise.getMaxSafeHeartRate(), actual.getMaxSafeHeartRate());
    }

    @Test
    void testExecuteAddsIndependentExercise() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();

        assertEquals(1, protocol.getExercises().size());
        assertSame(command.getAddedExercise(), protocol.getExercises().get(0));
        assertExerciseParameters(command.getAddedExercise());
    }

    @Test
    void testUndoRemovesCorrectExerciseInstance() {

        //Add an existing instance of the same exercise
        ProtocolExercise existing = new ProtocolExercise(exercise);
        protocol.addExercise(existing);

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();

        ProtocolExercise added = command.getAddedExercise();

        assertNotSame(existing, added);

        command.undo();

        assertEquals(1, protocol.getExercises().size());
        assertSame(existing, protocol.getExercises().get(0));
        assertFalse(protocol.getExercises().contains(added));
    }

    @Test
    void testUndoPreservesOtherExercises() {

        ProtocolExercise first = new ProtocolExercise(exercise);
        ProtocolExercise second = new ProtocolExercise(exercise);

        protocol.addExercise(first);
        protocol.addExercise(second);

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();
        command.undo();

        //Verify the original sequence
        assertEquals(2, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(second, protocol.getExercises().get(1));

        //Verify that exercise parameters remain unchanged
        assertExerciseParameters(first);
        assertExerciseParameters(second);
    }

    @Test
    void testRedoRestoresSameExerciseAndParameters() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();

        ProtocolExercise added = command.getAddedExercise();

        command.undo();
        command.redo();

        assertEquals(1, protocol.getExercises().size());
        assertSame(added, protocol.getExercises().get(0));
        assertExerciseParameters(added);
    }

    @Test
    void testRedoRestoresOriginalPosition() {

        ProtocolExercise first = new ProtocolExercise(exercise);
        ProtocolExercise second = new ProtocolExercise(exercise);

        protocol.addExercise(first);
        protocol.addExercise(second);

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();
        command.undo();
        command.redo();

        assertEquals(3, protocol.getExercises().size());
        assertSame(first, protocol.getExercises().get(0));
        assertSame(second, protocol.getExercises().get(1));
        assertSame(command.getAddedExercise(), protocol.getExercises().get(2));

        assertExerciseParameters(first);
        assertExerciseParameters(second);
    }

    @Test
    void testRepeatedUndoAndRedo() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();

        ProtocolExercise added = command.getAddedExercise();

        for (int i = 0; i < 3; i++) {

            command.undo();
            assertTrue(protocol.getExercises().isEmpty());

            command.redo();
            assertEquals(1, protocol.getExercises().size());
            assertSame(added, protocol.getExercises().get(0));
        }
    }

    @Test
    void testUndoBeforeExecution() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        assertThrows(IllegalStateException.class, () -> command.undo());
    }

    @Test
    void testRedoBeforeExecution() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        assertThrows(IllegalStateException.class, () -> command.redo());
    }

    @Test
    void testRepeatedExecution() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, exercise);

        command.execute();

        assertThrows(IllegalStateException.class, () -> command.execute());
        assertEquals(1, protocol.getExercises().size());
    }

    @Test
    void testInvalidExercise() {

        AddExerciseCommand command = new AddExerciseCommand(protocol, null);

        assertThrows(IllegalArgumentException.class, () -> command.execute());
        assertTrue(protocol.getExercises().isEmpty());
    }

    @Test
    void testInvalidProtocol() {

        AddExerciseCommand command = new AddExerciseCommand(null, exercise);

        assertThrows(IllegalArgumentException.class, () -> command.execute());
    }

}
