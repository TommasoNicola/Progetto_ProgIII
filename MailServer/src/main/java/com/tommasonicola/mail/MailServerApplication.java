package com.tommasonicola.mail;

import com.tommasonicola.mail.controller.ServerController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MailServerApplication extends Application {

    private ServerController controller;

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader fxmlLoader = new FXMLLoader(
                MailServerApplication.class.getResource("/com/tommasonicola/mail/server-view.fxml")
        );

        Scene scene = new Scene(fxmlLoader.load(), 800, 600);

        controller = fxmlLoader.getController();

        stage.setTitle("Mail Server");
        stage.setScene(scene);
        stage.setOnCloseRequest(event -> {
            controller.shutdown();
        });
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}