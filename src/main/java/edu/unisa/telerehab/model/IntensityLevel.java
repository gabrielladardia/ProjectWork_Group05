/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab.model;

/**
 * Represents the intensity level of a rehabilitation exercise.
 * 
 * Each level indicates the physical effort required by the patient
 * and the corresponding workload intensity used by the telemetry
 * simulator, on its 0..10 scale.
 * @author Anna
 * 
 */
public enum IntensityLevel {
    /** Low physical effort.*/
    LOW(3),
    /** Moderate physical effort.*/
    MEDIUM(6),
    /** High physical effort.*/
    HIGH(9);

    /** Workload intensity on the simulator 0..10 scale. */
    private final int simulatorIntensity;

    IntensityLevel(int simulatorIntensity) {
        this.simulatorIntensity = simulatorIntensity;
    }

    /**
     * Returns the workload intensity used by the telemetry simulator.
     *
     * @return the intensity on the simulator 0..10 scale
     */
    public int getSimulatorIntensity() {
        return simulatorIntensity;
    }
}