package edu.unisa.telerehab.view;

import edu.unisa.telerehab.model.IntensityLevel;
import edu.unisa.telerehab.model.ProtocolExercise;
import edu.unisa.telerehab.model.RehabilitationExercise;
import javafx.scene.control.ListCell;

/**
 * Provides the list cells used to display exercises in the
 * exercise selection view.
 *
 * Each exercise is shown on one line, for example:
 * "Knee Extension - Knee | 30 s | MEDIUM | max 120 BPM".
 * @author Francesco
 */
public final class ExerciseListCells {

    private ExerciseListCells() {
        // Utility class: not instantiable
    }

    /**
     * List cell for the exercises available for selection.
     */
    public static class RehabilitationExerciseCell extends ListCell<RehabilitationExercise> {
        @Override
        protected void updateItem(RehabilitationExercise exercise, boolean empty) {
            super.updateItem(exercise, empty);
            setText(empty || exercise == null ? null
                    : format(exercise.getName(), exercise.getAnatomicalDistrict(),
                             exercise.getDuration(), exercise.getTargetRepetitions(),
                             exercise.getIntensityLevel(), exercise.getMaxSafeHeartRate()));
        }
    }

    /**
     * List cell for the exercises already added to the protocol.
     * The position in the sequence is shown before the exercise.
     */
    public static class ProtocolExerciseCell extends ListCell<ProtocolExercise> {
        @Override
        protected void updateItem(ProtocolExercise exercise, boolean empty) {
            super.updateItem(exercise, empty);
            setText(empty || exercise == null ? null
                    : (getIndex() + 1) + ". "
                      + format(exercise.getName(), exercise.getAnatomicalDistrict(),
                               exercise.getDuration(), exercise.getTargetRepetitions(),
                               exercise.getIntensityLevel(), exercise.getMaxSafeHeartRate()));
        }
    }

    /**
     * Builds the one-line text shown for an exercise.
     * Shows the duration in seconds or the target repetitions,
     * depending on which one is specified.
     */
    static String format(String name, String district, Integer duration,
                         Integer repetitions, IntensityLevel intensity, Integer maxHeartRate) {
        String amount = (duration != null) ? duration + " s" : repetitions + " reps";
        return name + " - " + district + " | " + amount + " | " + intensity
               + " | max " + maxHeartRate + " BPM";
    }
}
