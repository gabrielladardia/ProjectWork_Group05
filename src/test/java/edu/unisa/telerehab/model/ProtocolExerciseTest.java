package edu.unisa.telerehab.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the creation of independent protocol exercises.
 * @author alisiaromano
 */
class ProtocolExerciseTest {

    //Helper method to create a valid exercise
    private RehabilitationExercise createValidExercise() {
        return new RehabilitationExercise("Knee Extension", "Knee", 30, null,IntensityLevel.MEDIUM, 120);
    }

    @Test
    void testExerciseParametersCopy() {

        RehabilitationExercise exercise = createValidExercise();
        ProtocolExercise protocolExercise = new ProtocolExercise(exercise);

        assertEquals(exercise.getName(), protocolExercise.getName());
        assertEquals(exercise.getAnatomicalDistrict(), protocolExercise.getAnatomicalDistrict());
        assertEquals(exercise.getDuration(), protocolExercise.getDuration());
        assertEquals(exercise.getTargetRepetitions(), protocolExercise.getTargetRepetitions());
        assertEquals(exercise.getIntensityLevel(), protocolExercise.getIntensityLevel());
        assertEquals(exercise.getMaxSafeHeartRate(), protocolExercise.getMaxSafeHeartRate());
    }

    @Test
    void testOriginalExerciseReference() {

        RehabilitationExercise exercise = createValidExercise();
        ProtocolExercise protocolExercise = new ProtocolExercise(exercise);

        assertSame(exercise, protocolExercise.getOriginalExercise());
    }

    @Test
    void testIndependentExerciseCopy() {

        RehabilitationExercise exercise = createValidExercise();
        ProtocolExercise protocolExercise = new ProtocolExercise(exercise);

        //Modify the original exercise
        exercise.setName("Modified Exercise");
        exercise.setAnatomicalDistrict("Lower Limb");
        exercise.setDuration(null);
        exercise.setTargetRepetitions(15);
        exercise.setIntensityLevel(IntensityLevel.HIGH);
        exercise.setMaxSafeHeartRate(140);

        //Check that the copy remains unchanged
        assertEquals("Knee Extension", protocolExercise.getName());
        assertEquals("Knee", protocolExercise.getAnatomicalDistrict());
        assertEquals(30, protocolExercise.getDuration());
        assertNull(protocolExercise.getTargetRepetitions());
        assertEquals(IntensityLevel.MEDIUM, protocolExercise.getIntensityLevel());
        assertEquals(120, protocolExercise.getMaxSafeHeartRate());
    }

    @Test
    void testInvalidExercise() {

        RehabilitationExercise exercise = createValidExercise();
        exercise.setTargetRepetitions(15);

        assertThrows(IllegalArgumentException.class,
                () -> new ProtocolExercise(exercise));
    }

    @Test
    void testNullExercise() {

        assertThrows(IllegalArgumentException.class,
                () -> new ProtocolExercise(null));
    }
    
    @Test
    void testCopyWithOnlyRepetitions() {

        RehabilitationExercise exercise = createValidExercise();
        exercise.setDuration(null);
        exercise.setTargetRepetitions(15);

        ProtocolExercise protocolExercise = new ProtocolExercise(exercise);

        assertNull(protocolExercise.getDuration());
        assertEquals(15, protocolExercise.getTargetRepetitions());
    }
    
    @Test
    void testToRehabilitationExercise() {

        RehabilitationExercise original = createValidExercise();
        ProtocolExercise protocolExercise = new ProtocolExercise(original);

        //Modify the original exercise
        original.setDuration(60);

        //Create an executable exercise
        RehabilitationExercise executable = protocolExercise.toRehabilitationExercise();

        //Verify independence and preservation of protocol parameters
        assertNotSame(original, executable);
        assertEquals(30, executable.getDuration());
        assertTrue(executable.isValid());
    }    
    
}