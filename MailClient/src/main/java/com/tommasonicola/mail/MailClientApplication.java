package com.tommasonicola.mail;

import com.tommasonicola.mail.controller.ClientController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MailClientApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MailClientApplication.class.getResource("client-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 800, 600);

        // AGGIUNGI QUESTE RIGHE:
        ClientController controller = fxmlLoader.getController();
        stage.setOnCloseRequest(event -> {
            controller.shutdown();
        });

        stage.setTitle("Mail Client");
        stage.setScene(scene);
        stage.show();
    }
}
