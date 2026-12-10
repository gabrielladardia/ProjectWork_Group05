package edu.unisa.telerehab.service;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;
import java.util.ArrayList;
import java.util.List;


/**
 * Provides services for executing a single rehabilitation exercise.
 *
 * <p>Only one exercise session can be active at a time. When an exercise starts,
 * the provided telemetry simulation engine is activated with the selected
 * patient profile. Every new telemetry sample is published to the registered
 * {@link TelemetryListener}s (Observer pattern).</p>
 */
public class ExerciseSessionService {

    /** Default simulation seed: gives a nominal (non-perturbed) session and reproducible telemetry. */
    public static final long DEFAULT_SEED = 42L;

    private final long seed;

    private ExerciseSession currentSession;

    /** Telemetry simulator of the current session (null when the simulation is not active). */
    private PatientTelemetrySimulator telemetrySimulator;

    /**
     * True for a single exercise (the simulation ends with the exercise),
     * false for a protocol exercise (the simulation continues with the next exercise).
     */
    private boolean terminateTelemetryOnCompletion = true;

    /** Components notified of every new telemetry sample (e.g. the Session Monitor). */
    private final List<TelemetryListener> telemetryListeners = new ArrayList<>();

    /**
     * Creates a session service using the default simulation seed.
     */
    public ExerciseSessionService() {
        this(DEFAULT_SEED);
    }

    /**
     * Creates a session service using the given simulation seed.
     * The same seed always produces the same telemetry (used by tests).
     *
     * @param seed the seed used by the telemetry simulator
     */
    public ExerciseSessionService(long seed) {
        this.seed = seed;
    }

    /**
     * Creates and starts a new session for the selected exercise and patient profile,
     * and activates a new telemetry simulation with the selected profile.
     * Used for the execution of a single exercise: the simulation is
     * terminated when the exercise is completed.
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

        ExerciseSession session = createAndStartSession(exercise, patientProfile);

        //A single exercise always starts a new simulation
        telemetrySimulator = new PatientTelemetrySimulator(patientProfile, seed);
        terminateTelemetryOnCompletion = true;

        return activateSession(session);
    }

    /**
     * Creates and starts a new session for an exercise of a therapy protocol.
     * The telemetry simulation started by the previous exercise of the protocol
     * is reused, so the patient's physiological state (heart rate, SpO2, fatigue)
     * continues from one exercise to the next. A new simulation is created only
     * for the first exercise of the protocol.
     *
     * <p>The simulation is not terminated when the exercise is completed:
     * the protocol must call {@link #terminateTelemetry()} when it is completed or stopped.</p>
     *
     * @param exercise       the protocol exercise to execute
     * @param patientProfile the target patient profile of the protocol
     * @return the started exercise session
     * @throws IllegalArgumentException if the exercise is null or invalid,
     *                                  or if no patient profile is selected
     * @throws IllegalStateException    if another session is still active, or if the
     *                                  active simulation uses a different patient profile
     */
    public ExerciseSession startProtocolExercise(RehabilitationExercise exercise,
                                                 ClinicalProfileType patientProfile) {

        ExerciseSession session = createAndStartSession(exercise, patientProfile);

        //The protocol keeps the same patient profile for all its exercises
        if (isTelemetryActive() && telemetrySimulator.getProfileType() != patientProfile) {
            throw new IllegalStateException(
                    "The active telemetry simulation uses a different patient profile.");
        }

        //Reuse the simulation of the protocol, or create it for the first exercise
        if (!isTelemetryActive()) {
            telemetrySimulator = new PatientTelemetrySimulator(patientProfile, seed);
        }
        terminateTelemetryOnCompletion = false;

        return activateSession(session);
    }

    /**
     * Validates the request, creates the session and starts it.
     */
    private ExerciseSession createAndStartSession(RehabilitationExercise exercise,
                                                  ClinicalProfileType patientProfile) {

        //Prevent two sessions from running at the same time
        if (hasActiveSession()) {
            throw new IllegalStateException("Another exercise session is already active.");
        }

        //Create the session (validates exercise and profile) and start it
        ExerciseSession session = new ExerciseSession(exercise, patientProfile);
        session.start();
        return session;
    }

    /**
     * Makes the started session the current one and publishes its initial telemetry.
     */
    private ExerciseSession activateSession(ExerciseSession session) {
        session.updateTelemetry(telemetrySimulator.getCurrentSample());
        currentSession = session;

        //Publish the initial telemetry (baselines, or the last values of the previous exercise)
        notifyTelemetryListeners(session.getLatestTelemetry());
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
        ensureSessionExists();

        //Advance the exercise (it may be completed in this step)
        int elapsedBefore = currentSession.getElapsedSeconds();
        currentSession.advance(deltaSeconds);

        //Simulate only the time actually executed, so telemetry and progress stay aligned
        int executedSeconds = currentSession.getElapsedSeconds() - elapsedBefore;
        int intensity = currentSession.getExercise().getIntensityLevel().getSimulatorIntensity();

        TelemetrySample sample = telemetrySimulator.step(executedSeconds, intensity, false);
        currentSession.updateTelemetry(sample);

        //Make the new telemetry available to the Session Monitor
        notifyTelemetryListeners(sample);

        //Stop the simulation once a single exercise is completed
        //(in a protocol it continues with the next exercise)
        if (currentSession.isCompleted() && terminateTelemetryOnCompletion) {
            terminateTelemetry();
        }
        return sample;
    }
    
    /**
     * Pauses the current exercise session while preserving its progress
     * and telemetry simulation state.
     *
     * @throws IllegalStateException if no session has been started or the session is not running
     */
    public void pauseSession() {
        ensureSessionExists();
        currentSession.pause();
    }    

    /**
     * Resumes the current exercise session while preserving its progress
     * and telemetry simulation state.
     *
     * @throws IllegalStateException if no session has been started or the session is not paused
     */
    public void resumeSession() {
        ensureSessionExists();
        currentSession.resume();
    } 
    
    /**
     * Stops the current exercise session while preserving its progress
     * and terminating the associated telemetry simulation.
     *
     * @throws IllegalStateException if no session has been started or the session is not active
     */
    public void stopSession() {
        ensureSessionExists();
        currentSession.stop();
        terminateTelemetry();
    }

    /**
     * Skips a standalone exercise and terminates its telemetry simulation.
     */
    public void skipExercise() {

        ensureSessionExists();

        if (!terminateTelemetryOnCompletion) {
            throw new IllegalStateException("The exercise belongs to a protocol.");
        }

        currentSession.skip();
        terminateTelemetry();
    }

     /**
     * Checks whether the telemetry simulation is active.
     * It is active from the start of an exercise until its termination.
     *
     * @return true if telemetry is being simulated for the current session
     */
    public boolean isTelemetryActive() {
        return telemetrySimulator != null;
    }
    /**
     * Interrupts the current protocol exercise without terminating the
     * telemetry simulation.
     *
     * @throws IllegalStateException if no protocol exercise is running
     */
    void interruptCurrentProtocolExercise() {

        if (currentSession == null
                || currentSession.getState() != SessionState.RUNNING
                || terminateTelemetryOnCompletion) {

            throw new IllegalStateException(
                    "No protocol exercise is running.");
        }

        currentSession.stop();
    }
    /**
     * Terminates the telemetry simulation of the current session:
     * no further telemetry is generated or published.
     * The last sample remains available through {@link #getCurrentTelemetry()}.
     *
     * <p>Called automatically when a single exercise is completed. It must be called
     * when a protocol is completed (US1.18) and when a session or protocol is
     * stopped (US1.17). Calling it when no simulation is active has no effect.</p>
     */
    public void terminateTelemetry() {
        telemetrySimulator = null;
    }

    /**
     * Registers a component to be notified of every new telemetry sample.
     *
     * @param listener the listener to register
     * @throws IllegalArgumentException if the listener is null
     */
    public void addTelemetryListener(TelemetryListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("Invalid telemetry listener.");
        }
        if (!telemetryListeners.contains(listener)) {
            telemetryListeners.add(listener);
        }
    }

    /**
     * Unregisters a telemetry listener.
     *
     * @param listener the listener to remove
     */
    public void removeTelemetryListener(TelemetryListener listener) {
        telemetryListeners.remove(listener);
    }

    /**
     * Sends a telemetry sample to all registered listeners.
     * A copy of the list is used, so a listener can unregister itself while being notified.
     *
     * @param sample the telemetry sample to publish
     */
    private void notifyTelemetryListeners(TelemetrySample sample) {
        for (TelemetryListener listener : new ArrayList<>(telemetryListeners)) {
            listener.onTelemetryUpdate(sample);
        }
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
    
    /**
     * Ensures that an exercise session has been started.
     * @throws IllegalStateException if no session has been started
     */
    private void ensureSessionExists() {
        if (currentSession == null) {
            throw new IllegalStateException("No exercise session has been started.");
        }
    }

    
}