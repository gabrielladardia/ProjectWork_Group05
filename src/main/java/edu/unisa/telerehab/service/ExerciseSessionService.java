package edu.unisa.telerehab.service;
import edu.unisa.telerehab.model.SessionState;
import edu.unisa.medsim.ClinicalProfileType;
import edu.unisa.medsim.PatientTelemetrySimulator;
import edu.unisa.medsim.TelemetrySample;
import edu.unisa.telerehab.model.ExerciseSession;
import edu.unisa.telerehab.model.RehabilitationExercise;
import java.util.ArrayList;
import java.util.List;
import edu.unisa.telerehab.model.SafetyViolation;
import edu.unisa.telerehab.service.safety.SafetyViolationDetector;
import edu.unisa.telerehab.service.safety.RuleBasedSafetyViolationDetector;
import java.util.function.Consumer;
import edu.unisa.telerehab.service.safety.SafetyThresholds;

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
    
    /** Detector used to evaluate physiological safety conditions. */
    private final SafetyViolationDetector safetyViolationDetector;

    /** Violations that triggered the current safety pause. */
    private List<SafetyViolation> safetyPauseViolations = List.of();    

    /** Violations detected in the latest evaluated telemetry sample. */
    private List<SafetyViolation> currentSafetyViolations = List.of();
    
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

    /** Observers of safety-related session transitions. */
    private final List<SafetySessionListener> safetySessionListeners =
            new ArrayList<>();

    /** Safety events awaiting publication after state synchronization. */
    private final List<Consumer<SafetySessionListener>> pendingSafetyEvents =
            new ArrayList<>();

    /**
     * Creates a session service using the default simulation seed.
     */
    public ExerciseSessionService() {
        this(DEFAULT_SEED);
    }

    /**
     * Creates a session service using the given simulation seed
     * and the standard safety rules.
     *
     * @param seed the seed used by the telemetry simulator
     */
    public ExerciseSessionService(long seed) {
        this(seed, RuleBasedSafetyViolationDetector.createDefault());
    }

    /**
     * Creates a session service with the given simulation seed
     * and safety violation detector.
     *
     * @param seed the seed used by the telemetry simulator
     * @param safetyViolationDetector the detector used to evaluate telemetry
     * @throws IllegalArgumentException if the detector is null
     */
    public ExerciseSessionService(long seed,
            SafetyViolationDetector safetyViolationDetector) {

        if (safetyViolationDetector == null) {
            throw new IllegalArgumentException("Invalid safety violation detector.");
        }

        this.seed = seed;
        this.safetyViolationDetector = safetyViolationDetector;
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
     * Makes the started session the current one, evaluates its
     * initial physiological conditions and publishes its telemetry.
     */
    private ExerciseSession activateSession(ExerciseSession session) {

        currentSession = session;
        safetyPauseViolations = List.of();
        currentSafetyViolations = List.of();
        
        session.updateTelemetry(telemetrySimulator.getCurrentSample());

        evaluateSafety(session.getLatestTelemetry());

        notifyTelemetryListeners(session.getLatestTelemetry());

        return session;
    }

    /**
     * Advances exercise execution or generates recovery telemetry
     * while the session is safety-paused.
     *
     * <p>Exercise progress advances only when no safety violations
     * are detected. Recovery telemetry does not modify exercise
     * progress or reset the simulation.</p>
     *
     * @param deltaSeconds the time step in seconds
     * @return the new telemetry sample
     * @throws IllegalArgumentException if deltaSeconds is not positive
     * @throws IllegalStateException if the session is neither
     *         running nor safety-paused
     */
    public TelemetrySample advanceSession(int deltaSeconds) {

        ensureSessionExists();

        if (deltaSeconds <= 0) {
            throw new IllegalArgumentException(
                    "Time step must be greater than zero.");
        }

        if (currentSession.getState() == SessionState.SAFETY_PAUSED) {
            return advanceRecoveryTelemetry(deltaSeconds);
        }

        if (currentSession.getState() != SessionState.RUNNING) {
            throw new IllegalStateException(
                    "The session is not running.");
        }

        int executedSeconds = Math.min(deltaSeconds,
                currentSession.getRemainingExecutionSeconds());

        int intensity = currentSession.getExercise()
                .getIntensityLevel().getSimulatorIntensity();

        TelemetrySample sample = telemetrySimulator.step(
                executedSeconds, intensity, false);

        currentSession.updateTelemetry(sample);

        if (!evaluateSafety(sample)) {
            currentSession.advance(executedSeconds);
        }

        notifyTelemetryListeners(sample);

        if (currentSession.isCompleted()
                && terminateTelemetryOnCompletion) {
            terminateTelemetry();
        }

        return sample;
    }
    
    /**
     * Generates recovery telemetry and evaluates current safety
     * violations without advancing exercise progress or
     * resetting the telemetry simulator.
     *
     * @param deltaSeconds the recovery time step in seconds
     * @return the new recovery telemetry sample
     */
    private TelemetrySample advanceRecoveryTelemetry(int deltaSeconds) {

        TelemetrySample sample = telemetrySimulator.step(
                deltaSeconds, 0, true);

        currentSession.updateTelemetry(sample);

        updateCurrentSafetyViolations(sample);

        notifyTelemetryListeners(sample);

        List<SafetyViolation> detectedViolations =
                currentSafetyViolations;

        queueSafetyEvent(listener ->
                listener.onSafetyViolationsUpdated(detectedViolations));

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
     * Checks whether a safety-paused session can be resumed
     * according to its latest physiological telemetry.
     *
     * @return true if valid telemetry is available and no
     *         safety violations are detected
     */
    public boolean canResumeSafely() {

        if (currentSession == null
                || currentSession.getState() != SessionState.SAFETY_PAUSED
                || !isTelemetryActive()) {
            return false;
        }

        TelemetrySample sample = getCurrentTelemetry();

        if (!isValidTelemetrySample(sample)) {
            return false;
        }

        return safetyViolationDetector.evaluate(
                sample, currentSession.getExercise()).isEmpty();
    } 
    
    /**
     * Checks whether the telemetry sample contains valid values.
     *
     * @param sample the telemetry sample to validate
     * @return true if the sample is available and valid
     */
    private boolean isValidTelemetrySample(TelemetrySample sample) {

        return sample != null
                && sample.getElapsedSeconds() >= 0
                && Double.isFinite(sample.getHeartRateBpm())
                && sample.getHeartRateBpm() > 0
                && Double.isFinite(sample.getSpo2Percentage())
                && sample.getSpo2Percentage() >= SafetyThresholds.MIN_PERCENTAGE
                && sample.getSpo2Percentage() <= SafetyThresholds.MAX_PERCENTAGE
                && Double.isFinite(sample.getFatigueIndex())
                && sample.getFatigueIndex() >= 0
                && sample.getFatigueIndex() <= 10
                && sample.getPainScore() >= SafetyThresholds.MIN_PAIN_SCORE
                && sample.getPainScore() <= SafetyThresholds.MAX_PAIN_SCORE;
    }   
    
    /**
     * Resumes a safety-paused session following explicit
     * clinical confirmation and successful safety validation.
     *
     * <p>Preserves exercise progress and physiological
     * simulation state.</p>
     *
     * @throws IllegalStateException if resumption is not permitted
     */
    public void resumeAfterSafetyConfirmation() {

        if (!canResumeSafely()) {
            throw new IllegalStateException(
                    "Safety conditions do not allow resumption.");
        }

        currentSession.resumeAfterSafetyConfirmation();

        safetyPauseViolations = List.of();
        currentSafetyViolations = List.of();

        queueSafetyEvent(
                SafetySessionListener::onSafetyPauseEnded);
    }    
    
    /**
     * Stops the current exercise session while preserving its
     * progress and terminating telemetry simulation.
     *
     * @throws IllegalStateException if no session is active
     */
    public void stopSession() {

        ensureSessionExists();

        boolean wasSafetyPaused =
                currentSession.getState() == SessionState.SAFETY_PAUSED;

        currentSession.stop();
        terminateTelemetry();

        if (wasSafetyPaused) {
            queueSafetyEvent(SafetySessionListener::onSafetyPauseEnded);
        }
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
        safetyPauseViolations = List.of();
        currentSafetyViolations = List.of();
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
     * Registers an observer of safety-related session transitions.
     *
     * @param listener the listener to register
     */
    public void addSafetySessionListener(SafetySessionListener listener) {
        if (listener == null) {
            throw new IllegalArgumentException("Invalid safety session listener.");
        }

        if (!safetySessionListeners.contains(listener)) {
            safetySessionListeners.add(listener);
        }
    }

    /**
     * Unregisters a safety session listener.
     *
     * @param listener the listener to remove
     */
    public void removeSafetySessionListener(SafetySessionListener listener) {
        safetySessionListeners.remove(listener);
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
     * Returns the violations that triggered the current safety pause.
     *
     * @return the original safety violations
     */
    public List<SafetyViolation> getSafetyPauseViolations() {
        return safetyPauseViolations;
    }

    /**
     * Returns the violations detected in the latest evaluated sample.
     *
     * @return the current safety violations
     */
    public List<SafetyViolation> getCurrentSafetyViolations() {
        return currentSafetyViolations;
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
     * Checks whether a session is currently active.
     *
     * @return true if the current session is running,
     *         paused or safety-paused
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
    
    /**
     * Evaluates the sample and stores the current safety violations.
     *
     * @param sample the telemetry sample to evaluate
     */
    private void updateCurrentSafetyViolations(TelemetrySample sample) {

        currentSafetyViolations = List.copyOf(
                safetyViolationDetector.evaluate(
                        sample, currentSession.getExercise()));
    }
    
    /**
     * Evaluates telemetry and suspends execution if safety
     * violations are detected.
     *
     * @param sample the telemetry sample to evaluate
     * @return true if the session enters the Safety-Paused state
     */
    private boolean evaluateSafety(TelemetrySample sample) {

        updateCurrentSafetyViolations(sample);

        if (currentSafetyViolations.isEmpty()) {
            return false;
        }

        currentSession.safetyPause();

        safetyPauseViolations = currentSafetyViolations;

        List<SafetyViolation> detectedViolations =
                safetyPauseViolations;

        queueSafetyEvent(listener ->
                listener.onSafetyPaused(detectedViolations));

        return true;
    }        
    
    /**
     * Queues a safety event for publication.
     * Standalone exercise events are published immediately.
     * Protocol events are deferred until state synchronization.
     */
    private void queueSafetyEvent(Consumer<SafetySessionListener> event) {
        pendingSafetyEvents.add(event);

        if (terminateTelemetryOnCompletion) {
            publishPendingSafetyEvents();
        }
    }

    /**
     * Publishes pending safety events after session state
     * synchronization.
     */
    public void publishPendingSafetyEvents() {
        List<Consumer<SafetySessionListener>> events =
                new ArrayList<>(pendingSafetyEvents);

        pendingSafetyEvents.clear();

        for (Consumer<SafetySessionListener> event : events) {
            for (SafetySessionListener listener :
                    new ArrayList<>(safetySessionListeners)) {
                event.accept(listener);
            }
        }
    }
}