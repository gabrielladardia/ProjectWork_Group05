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

/**
 * Entry point of the telerehabilitation application.
 * @author alisiaromano
 */

public class TelerehabApplication extends Application {

    private final ProtocolService protocolService = new ProtocolService();

    @Override
    public void start(Stage stage) throws Exception {

        //Load the therapy protocol view
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                        "/edu/unisa/telerehab/view/CreateProtocolView.fxml"));

        Tab protocolsTab = new Tab("Therapy Protocols", loader.load());

        //Set the shared protocol service
        CreateProtocolController controller = loader.getController();
        controller.setData(protocolService);

        //Create the application tabs
        TabPane tabPane = new TabPane(protocolsTab);
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        //Display the main window
        stage.setTitle("Telerehabilitation & Biofeedback Session Manager");
        stage.setScene(new Scene(tabPane, 900, 600));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
