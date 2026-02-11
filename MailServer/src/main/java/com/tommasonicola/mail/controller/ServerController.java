package com.tommasonicola.mail.controller;

import com.tommasonicola.mail.model.ServerModel;
import com.tommasonicola.mail.network.ServerSocketManager;
import com.tommasonicola.mail.persistence.DataManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.TextArea;

/**
 * Controller principale dell'interfaccia server.
 * Gestisce l'inizializzazione del modello, la GUI dei log e l'avvio/arresto del server.
 */
public class ServerController {

    @FXML
    private TextArea logTextArea; // Area di testo GUI per mostrare i log del server

    private ServerModel serverModel;          // Modello server: gestisce utenti e mailbox
    private DataManager dataManager;          // Gestore della persistenza su disco
    private ServerSocketManager serverSocketManager; // Gestore della comunicazione client-server
    private Thread serverThread;              // Thread separato per il server

    /**
     * Metodo chiamato automaticamente da JavaFX dopo il caricamento della GUI.
     * Inizializza il DataManager, il modello e avvia il server in un thread separato.
     */
    public void initialize() {
        // Inizializza il gestore dei dati e il modello (carica le mailbox dal disco)
        dataManager = new DataManager();
        serverModel = new ServerModel(dataManager);

        log("Server inizializzato - Mailbox caricate dal disco");

        // Avvia il server TCP in un thread separato
        startServer();
    }

    /**
     * Avvia il ServerSocketManager in un thread separato.
     * Passa il metodo 'log' come callback per visualizzare messaggi nella GUI.
     */
    private void startServer() {
        serverSocketManager = new ServerSocketManager(
                serverModel,
                dataManager,
                this::log  // Passaggio di riferimento a metodo come callback (Consumer<String>)
        );

        // Il server viene eseguito in un thread separato
        serverThread = new Thread(serverSocketManager);
        serverThread.setDaemon(true); // Thread demone: si chiude automaticamente alla chiusura dell'app
        serverThread.start();
    }

    /**
     * Metodo per scrivere messaggi di log nella TextArea della GUI.
     * Usato come callback dai thread del server (ServerSocketManager, ClientHandler).
     * Esegue Platform.runLater per aggiornare la GUI da thread non JavaFX.
     */
    private void log(String message) {
        Platform.runLater(() -> { // Assicura l'esecuzione sul thread della GUI
            String timestamp = java.time.LocalDateTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
            logTextArea.appendText("[" + timestamp + "] " + message + "\n");
        });
    }

    /**
     * Chiamato alla chiusura dell'applicazione.
     * Ferma il server e chiude eventuali socket attivi.
     */
    public void shutdown() {
        if (serverSocketManager != null) {
            serverSocketManager.stop(); // Ferma il ServerSocket e thread pool
        }
    }
}