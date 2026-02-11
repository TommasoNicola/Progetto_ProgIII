package com.tommasonicola.mail.network;

import com.tommasonicola.mail.model.ServerModel;
import com.tommasonicola.mail.persistence.DataManager;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class ServerSocketManager implements Runnable {

    private static final int PORT = 8080;  // Porta su cui il server ascolta
    private ServerSocket serverSocket;      // Socket del server
    private ServerModel serverModel;        // Modello del server per gestire utenti e email
    private DataManager dataManager;        // Gestore della persistenza
    private Consumer<String> logCallback;   // Callback per logging (GUI o console)
    private ExecutorService threadPool;     // Pool di thread per gestire più client
    private volatile boolean running;       // Flag per controllare lo stato del server

    /**
     * Costruttore del ServerSocketManager.
     * @param serverModel modello del server contenente utenti e mailbox
     * @param dataManager gestore della persistenza dei dati
     * @param logCallback funzione per loggare messaggi (console o GUI)
     */
    public ServerSocketManager(ServerModel serverModel, DataManager dataManager,
                               Consumer<String> logCallback) {
        this.serverModel = serverModel;
        this.dataManager = dataManager;
        this.logCallback = logCallback;
        // Executor con thread dinamici per gestire più client contemporaneamente
        this.threadPool = Executors.newCachedThreadPool();
        this.running = false;
    }

    /**
     * Metodo principale del thread del server.
     * Avvia il server socket e gestisce i client in arrivo.
     */
    @Override
    public void run() {
        try {
            // Crea il server socket sulla porta specificata
            serverSocket = new ServerSocket(PORT);
            running = true;
            log("Server avviato sulla porta " + PORT);

            // Ciclo principale del server: accetta connessioni in loop
            while (running) {
                try {
                    // Accetta un client in arrivo (bloccante)
                    Socket clientSocket = serverSocket.accept();

                    // Crea un handler dedicato per il client
                    ClientHandler handler = new ClientHandler(
                            clientSocket, serverModel, dataManager, logCallback
                    );

                    // Esegue l'handler in un thread separato dal pool
                    threadPool.execute(handler);

                } catch (IOException e) {
                    // Se il server è in esecuzione, logga l'errore di connessione
                    if (running) {
                        log("Errore accettazione connessione: " + e.getMessage());
                    }
                }
            }
        } catch (IOException e) {
            // Errore all'avvio del server (porta occupata o altro)
            log("Errore avvio server: " + e.getMessage());
        } finally {
            // Assicura che il server venga arrestato correttamente
            stop();
        }
    }

    /**
     * Ferma il server.
     * Chiude il server socket e arresta il thread pool.
     */
    public void stop() {
        running = false;
        try {
            // Chiude il server socket se aperto
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }

            // Arresta gradualmente il pool di thread
            threadPool.shutdown();

            log("Server arrestato");
        } catch (IOException e) {
            log("Errore chiusura server: " + e.getMessage());
        }
    }

    /**
     * Metodo di utilità per il logging.
     * Invia il messaggio alla callback se presente.
     */
    private void log(String message) {
        if (logCallback != null) {
            logCallback.accept(message);
        }
    }
}