package edu.unisa.telerehab.service;

import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;

/**
 * Provides services for executing a single rehabilitation exercise.
 *
 * <p>Only one exercise session can be active at a time. When an exercise starts,
 * the provided telemetry simulation engine is activated with the selected
 * patient profile.</p>
 */
public class ExerciseSessionService {

    /** Default simulation seed (the seed selection is covered by US1.21). */
    public static final long DEFAULT_SEED = 42L;

    private final long seed;

    private ExerciseSession currentSession;

    /** Telemetry simulator of the current session. */
    private PatientTelemetrySimulator telemetrySimulator;

    /**
     * Creates a session service using the default simulation seed.
     */
    public ExerciseSessionService() {
        this(DEFAULT_SEED);
    }

    /**
     * Creates a session service using the given simulation seed.
     * The same seed always produces the same telemetry.
     *
     * @param seed the seed used by the telemetry simulator
     */
    public ExerciseSessionService(long seed) {
        this.seed = seed;
    }

    /**
     * Creates and starts a new session for the selected exercise and patient profile,
     * and activates the telemetry simulation with the selected profile.
     *
     * @param exercise       the rehabilitation exercise to execute
     * @param patientProfile the simulated patient profile
     * @return the started exercise session
     * @throws IllegalArgumentException if the exercise is null or invalid,
     *                                  or if no patient profile is selected
     * @throws IllegalStateException    if another session is still active
     */
    public ExerciseSession startExercise(RehabilitationExercise exercise,
                                         ClinicalProfileType patientProfile) {

        //Prevent two sessions from running at the same time
        if (hasActiveSession()) {
            throw new IllegalStateException("Another exercise session is already active.");
        }

        //Create the session (validates exercise and profile) and start it
        ExerciseSession session = new ExerciseSession(exercise, patientProfile);
        session.start();

        //Activate the telemetry simulation with the selected patient profile
        telemetrySimulator = new PatientTelemetrySimulator(patientProfile, seed);
        session.updateTelemetry(telemetrySimulator.getCurrentSample());

        currentSession = session;
        return session;
    }

    /**
     * Advances the current session by the given amount of time and generates
     * the corresponding physiological telemetry, using the selected patient
     * profile and the prescribed exercise intensity.
     * Called periodically while the exercise is running.
     *
     * @param deltaSeconds the time step in seconds (must be greater than zero)
     * @return the new telemetry sample
     * @throws IllegalStateException if no session is running
     */
    public TelemetrySample advanceSession(int deltaSeconds) {
        if (currentSession == null) {
            throw new IllegalStateException("No exercise session has been started.");
        }

        //Advance the exercise (it may be completed in this step)
        int elapsedBefore = currentSession.getElapsedSeconds();
        currentSession.advance(deltaSeconds);

        //Simulate only the time actually executed, so telemetry and progress stay aligned
        int executedSeconds = currentSession.getElapsedSeconds() - elapsedBefore;
        int intensity = currentSession.getExercise().getIntensityLevel().getSimulatorIntensity();

        TelemetrySample sample = telemetrySimulator.step(executedSeconds, intensity, false);
        currentSession.updateTelemetry(sample);
        return sample;
    }

    /**
     * Returns the last started session.
     *
     * @return the current session, or null if no session has been started
     */
    public ExerciseSession getCurrentSession() {
        return currentSession;
    }

    /**
     * Returns the latest telemetry sample of the current session.
     * Right after the start it contains the patient's baseline values.
     *
     * @return the latest telemetry sample, or null if no session has been started
     */
    public TelemetrySample getCurrentTelemetry() {
        return currentSession == null ? null : currentSession.getLatestTelemetry();
    }

    /**
     * Returns the seed used by the telemetry simulator.
     *
     * @return the simulation seed
     */
    public long getSeed() {
        return seed;
    }

    /**
     * Checks whether a session is currently running or paused.
     *
     * @return true if there is an active session
     */
    public boolean hasActiveSession() {
        return currentSession != null && currentSession.isActive();
    }
}