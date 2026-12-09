package edu.unisa.telerehab.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the mapping of the exercise intensity levels
 * to the telemetry simulator 0..10 scale (US1.13).
 */
class IntensityLevelTest {

    private static final int SIMULATOR_MIN_INTENSITY = 0;
    private static final int SIMULATOR_MAX_INTENSITY = 10;

    @Test
    void testIntensityMapping() {
        assertEquals(3, IntensityLevel.LOW.getSimulatorIntensity());
        assertEquals(6, IntensityLevel.MEDIUM.getSimulatorIntensity());
        assertEquals(9, IntensityLevel.HIGH.getSimulatorIntensity());
    }

    @Test
    void testAllLevelsAreWithinSimulatorScale() {
        for (IntensityLevel level : IntensityLevel.values()) {
            int intensity = level.getSimulatorIntensity();
            assertTrue(intensity > SIMULATOR_MIN_INTENSITY,
                    level + " must not use 0, which is reserved for rest");
            assertTrue(intensity <= SIMULATOR_MAX_INTENSITY,
                    level + " must not exceed the simulator maximum intensity");
        }
    }

    @Test
    void testIntensityIncreasesWithLevel() {
        assertTrue(IntensityLevel.LOW.getSimulatorIntensity()
                < IntensityLevel.MEDIUM.getSimulatorIntensity());
        assertTrue(IntensityLevel.MEDIUM.getSimulatorIntensity()
                < IntensityLevel.HIGH.getSimulatorIntensity());
    }
}
