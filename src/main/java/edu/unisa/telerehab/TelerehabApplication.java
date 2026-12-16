/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.unisa.telerehab;

import edu.unisa.telerehab.controller.CreateProtocolController;
import edu.unisa.telerehab.service.ProtocolService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import edu.unisa.telerehab.controller.ExerciseCreationController;
import edu.unisa.telerehab.service.ExerciseService;
import edu.unisa.telerehab.controller.ExerciseLibraryController;
import edu.unisa.telerehab.controller.ExerciseSessionController;
import edu.unisa.telerehab.service.ExerciseSessionService;
import edu.unisa.telerehab.controller.ProtocolSessionController;
import edu.unisa.telerehab.service.ProtocolSessionService;

/**
 * Entry point of the telerehabilitation application.
 * @author alisiaromano
 */

public class TelerehabApplication extends Application {

    private final ProtocolService protocolService = new ProtocolService();
    private final ExerciseService exerciseService = new ExerciseService();
    private final ExerciseSessionService sessionService = new ExerciseSessionService();
    private final ProtocolSessionService protocolSessionService = new ProtocolSessionService(sessionService);

    @Override
    public void start(Stage stage) throws Exception {

        //Load the therapy protocol view
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                        "/edu/unisa/telerehab/view/CreateProtocolView.fxml"));

        Tab protocolsTab = new Tab("Therapy Protocols", loader.load());

        //Set the shared services
        CreateProtocolController controller = loader.getController();
        controller.setData(protocolService);
        controller.setExerciseService(exerciseService);

        //Load the exercise library view
        FXMLLoader libraryLoader = new FXMLLoader(
                getClass().getResource(
                        "/edu/unisa/telerehab/view/ExerciseLibraryView.fxml"));

        Tab libraryTab = new Tab("Exercise Library", libraryLoader.load());

        //Set the shared exercise service
        ExerciseLibraryController libraryController = libraryLoader.getController();
        libraryController.setData(exerciseService, protocolService);

        //Load the exercise creation view
        FXMLLoader exerciseLoader = new FXMLLoader(
                getClass().getResource(
                        "/edu/unisa/telerehab/view/ExerciseCreationView.fxml"));

        Tab exercisesTab = new Tab("Create Exercise", exerciseLoader.load());

        //Set the shared exercise service
        ExerciseCreationController exerciseController = exerciseLoader.getController();
        exerciseController.setData(exerciseService);


        //Load the exercise session view
        FXMLLoader sessionLoader = new FXMLLoader(
                getClass().getResource(
                        "/edu/unisa/telerehab/view/ExerciseSessionView.fxml"));

        Tab sessionTab = new Tab("Exercise Session", sessionLoader.load());

        //Set the shared exercise and session services
        ExerciseSessionController sessionController = sessionLoader.getController();
        sessionController.setData(exerciseService, sessionService);

        //Load the protocol session view
        FXMLLoader protocolSessionLoader = new FXMLLoader(getClass().getResource("/edu/unisa/telerehab/view/ProtocolSessionView.fxml"));

        Tab protocolSessionTab = new Tab("Protocol Session", protocolSessionLoader.load());

        //Set the shared protocol, exercise and session services
        ProtocolSessionController protocolSessionController = protocolSessionLoader.getController();

        protocolSessionController.setData(protocolService, protocolSessionService, sessionService, exerciseService);

        //Create the application tabs
        TabPane tabPane = new TabPane(libraryTab, exercisesTab,protocolsTab, sessionTab, protocolSessionTab);
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        //Refresh the exercise library when its tab is selected
        libraryTab.setOnSelectionChanged(event -> {
            if (libraryTab.isSelected()) {
                libraryController.refreshExerciseList();
            }
        });

        //Refresh the exercises available for execution when the session tab is selected
        sessionTab.setOnSelectionChanged(event -> {
            if (sessionTab.isSelected()) {
                sessionController.refreshExerciseList();
            }
        });

        //Refresh the protocols and exercises available for execution
        protocolSessionTab.setOnSelectionChanged(event -> {
            if (protocolSessionTab.isSelected()) {
                protocolSessionController.refreshProtocolList();
            }
        });

        //Display the main window
        stage.setTitle("Telerehabilitation & Biofeedback Session Manager");
        Scene scene = new Scene(tabPane, 900, 600);
        scene.getStylesheets().add(
                getClass().getResource(
                        "/edu/unisa/telerehab/view/Application.css")
                        .toExternalForm());
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}