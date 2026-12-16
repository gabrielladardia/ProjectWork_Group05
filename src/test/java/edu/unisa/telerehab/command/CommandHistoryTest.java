/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.command;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the management of undo and redo histories
 * @author alisiaromano
 */

class CommandHistoryTest {

    private CommandHistory history;

    @BeforeEach
    void setUp() {
        history = new CommandHistory();
    }

    /**
     * Test command used to verify history management
     * independently of concrete protocol modifications.
     */
    
    private static class TestCommand implements Command {

        private boolean executed;
        private boolean fail;

        @Override
        public void execute() {
            if (fail) {
                throw new IllegalStateException("Execution failed");
            }
            executed = true;
        }

        @Override
        public void undo() {
            if (fail) {
                throw new IllegalStateException("Undo failed");
            }
            executed = false;
        }

        @Override
        public void redo() {
            if (fail) {
                throw new IllegalStateException("Redo failed");
            }
            executed = true;
        }
    }

    @Test
    void testInitialHistoryIsEmpty() {
        assertFalse(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void testCommandExecutionAndRecording() {
        TestCommand command = new TestCommand();

        history.executeCommand(command);

        assertTrue(command.executed);
        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void testUndoHistoryTransfer() {
        TestCommand command = new TestCommand();
        history.executeCommand(command);

        history.undo();

        assertFalse(command.executed);
        assertFalse(history.canUndo());
        assertTrue(history.canRedo());
    }

    @Test
    void testRedoHistoryTransfer() {
        TestCommand command = new TestCommand();
        history.executeCommand(command);
        history.undo();

        history.redo();

        assertTrue(command.executed);
        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void testUndoOrder() {
        TestCommand first = new TestCommand();
        TestCommand second = new TestCommand();

        history.executeCommand(first);
        history.executeCommand(second);

        history.undo();

        assertTrue(first.executed);
        assertFalse(second.executed);

        history.undo();

        assertFalse(first.executed);
        assertFalse(history.canUndo());
    }

    @Test
    void testRedoOrder() {
        TestCommand first = new TestCommand();
        TestCommand second = new TestCommand();

        history.executeCommand(first);
        history.executeCommand(second);

        history.undo();
        history.undo();

        history.redo();

        assertTrue(first.executed);
        assertFalse(second.executed);

        history.redo();

        assertTrue(second.executed);
        assertFalse(history.canRedo());
    }

    @Test
    void testNewCommandClearsRedoHistory() {
        history.executeCommand(new TestCommand());
        history.undo();

        history.executeCommand(new TestCommand());

        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void testUndoAndRedoWithEmptyHistory() {
        assertDoesNotThrow(() -> history.undo());
        assertDoesNotThrow(() -> history.redo());

        assertFalse(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void testNullCommand() {
        assertThrows(IllegalArgumentException.class,
                () -> history.executeCommand(null));

        assertFalse(history.canUndo());
        assertFalse(history.canRedo());
    }

    @Test
    void testFailedExecutionPreservesHistory() {
        history.executeCommand(new TestCommand());
        history.undo();

        TestCommand command = new TestCommand();
        command.fail = true;

        assertThrows(IllegalStateException.class, () -> history.executeCommand(command));

        assertFalse(history.canUndo());
        assertTrue(history.canRedo());
    }

    @Test
    void testFailedUndoPreservesHistory() {
        TestCommand command = new TestCommand();
        history.executeCommand(command);

        command.fail = true;

        assertThrows(IllegalStateException.class, () -> history.undo());

        assertTrue(history.canUndo());
        assertFalse(history.canRedo());
        assertTrue(command.executed);
    }

    @Test
    void testFailedRedoPreservesHistory() {
        TestCommand command = new TestCommand();
        history.executeCommand(command);
        history.undo();

        command.fail = true;

        assertThrows(IllegalStateException.class, () -> history.redo());

        assertFalse(history.canUndo());
        assertTrue(history.canRedo());
        assertFalse(command.executed);
    }

    @Test
    void testLargeOperationHistory() {
        int numberOfCommands = 1000;

        for (int i = 0; i < numberOfCommands; i++) {
            history.executeCommand(new TestCommand());
        }

        for (int i = 0; i < numberOfCommands; i++) {
            assertTrue(history.canUndo());
            history.undo();
        }

        assertFalse(history.canUndo());

        for (int i = 0; i < numberOfCommands; i++) {
            assertTrue(history.canRedo());
            history.redo();
        }

        assertFalse(history.canRedo());
        assertTrue(history.canUndo());
    }
}
