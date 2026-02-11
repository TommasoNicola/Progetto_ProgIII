module com.tommasonicola.mail {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.tommasonicola.mail to javafx.fxml;
    exports com.tommasonicola.mail;
    exports com.tommasonicola.mail.controller;
    opens com.tommasonicola.mail.controller to javafx.fxml;
}