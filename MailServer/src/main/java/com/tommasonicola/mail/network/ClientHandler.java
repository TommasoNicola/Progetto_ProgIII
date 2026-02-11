package com.tommasonicola.mail.network;

import com.tommasonicola.mail.model.Email;
import com.tommasonicola.mail.model.ServerModel;
import com.tommasonicola.mail.persistence.DataManager;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gestisce la comunicazione con un singolo client.
 * Ogni connessione client viene gestita in un thread separato.
 */
public class ClientHandler implements Runnable {
    private Socket clientSocket;
    private ServerModel serverModel;
    private DataManager dataManager;
    private Consumer<String> logCallback;

    // Utente autenticato per la sessione corrente
    private String authenticatedUser = null;

    public ClientHandler(Socket clientSocket, ServerModel serverModel,
                         DataManager dataManager, Consumer<String> logCallback) {
        this.clientSocket = clientSocket;
        this.serverModel = serverModel;
        this.dataManager = dataManager;
        this.logCallback = logCallback;
    }

    @Override
    public void run() {
        long startTime = System.currentTimeMillis(); // Misura durata connessione
        int operationsCount = 0;                     // Conta le operazioni eseguite

        try {
            log("Nuova connessione da: " + clientSocket.getInetAddress());

            // --- 1. APERTURA STREAM ---
            // Stream per inviare oggetti al client
            ObjectOutputStream oos = new ObjectOutputStream(clientSocket.getOutputStream());
            oos.flush(); // Assicura che l'header venga inviato subito
            // Stream per leggere oggetti dal client
            ObjectInputStream ois = new ObjectInputStream(clientSocket.getInputStream());

            // --- 2. LETTURA COMANDO DAL CLIENT ---
            Object readObj = ois.readObject();
            if (!(readObj instanceof String)) {
                log("Errore: Ricevuto oggetto non valido (atteso comando String)");
                return;
            }
            String command = (String) readObj;

            // --- 3. GESTIONE COMANDI ---
            switch (command) {
                case "CHECK_USER":
                    handleCheckUser(ois, oos);  // Verifica se l'utente esiste
                    operationsCount++;
                    break;

                case "SEND_EMAIL":
                    handleSendEmail(ois, oos);  // Invia email con validazione e sicurezza
                    operationsCount++;
                    break;

                case "GET_NEW_EMAILS_SINCE":
                    handleGetNewEmailsSince(ois, oos); // Recupera email nuove da una data
                    operationsCount++;
                    break;

                case "DELETE_EMAIL":
                    handleDeleteEmail(ois, oos); // Elimina email specifica
                    operationsCount++;
                    break;

                default:
                    oos.writeObject("ERROR: Comando sconosciuto");
                    oos.flush();
                    log("Comando sconosciuto ricevuto: " + command);
            }
        } catch (IOException | ClassNotFoundException e) {
            log("Errore gestione client: " + e.getMessage());
        } finally {
            // --- 4. CHIUSURA CONNESSIONE ---
            try {
                if (clientSocket != null && !clientSocket.isClosed()) {
                    clientSocket.close();
                }
                long duration = System.currentTimeMillis() - startTime;
                log("Connessione chiusa. Durata: " + duration + "ms, Operazioni: " + operationsCount);
            } catch (IOException e) {
                log("Errore chiusura socket: " + e.getMessage());
            }
        }
    }

    /**
     * Gestisce la verifica se un utente esiste.
     * Se l'utente esiste, viene autenticato per la sessione.
     */
    private void handleCheckUser(ObjectInputStream ois, ObjectOutputStream oos)
            throws IOException, ClassNotFoundException {
        String emailAddress = (String) ois.readObject();
        boolean exists = serverModel.userExists(emailAddress);

        // Se l'utente esiste, autenticalo per questa sessione
        if (exists) {
            authenticatedUser = emailAddress;
        }

        oos.writeObject(exists ? "OK" : "ERROR");
        oos.flush();
        log("Verifica utente " + emailAddress + ": " + (exists ? "esistente" : "non trovato"));
    }

    /**
     * Gestisce l'invio di una nuova email.
     * Include validazione di lunghezza, controllo mittente e destinatari.
     */
    private void handleSendEmail(ObjectInputStream ois, ObjectOutputStream oos)
            throws IOException, ClassNotFoundException {
        Email email = (Email) ois.readObject();

        // VALIDAZIONE: Lunghezza massima dei campi
        if (email.getSubject().length() > 200) {
            oos.writeObject("ERROR: Oggetto troppo lungo (max 200 caratteri)");
            oos.flush();
            log("Email rifiutata: oggetto troppo lungo");
            return;
        }
        if (email.getText().length() > 10000) {
            oos.writeObject("ERROR: Testo troppo lungo (max 10000 caratteri)");
            oos.flush();
            log("Email rifiutata: testo troppo lungo");
            return;
        }

        // Usa l'utente autenticato per la validazione, se presente
        String userToValidate = authenticatedUser != null ? authenticatedUser : email.getSender();

        // Invia email tramite il server model
        List<String> failedRecipients = serverModel.processNewEmail(email, userToValidate);

        // Gestione esito invio
        if (failedRecipients.isEmpty()) {
            oos.writeObject("OK");
            log("Email inviata da " + email.getSender() + " a " + email.getRecipients());
        } else if (failedRecipients.get(0).startsWith("SECURITY_ERROR")) {
            oos.writeObject("ERROR: " + failedRecipients.get(0));
            log("SICUREZZA: Tentativo di spoofing da " + email.getSender() +
                    " (autenticato come " + userToValidate + ")");
        } else if (failedRecipients.get(0).startsWith("SENDER_NOT_FOUND")) {
            oos.writeObject("ERROR: Mittente non esistente");
            log("Email rifiutata: mittente " + email.getSender() + " non esiste");
        } else {
            oos.writeObject("ERROR: Destinatari non esistenti: " + String.join(", ", failedRecipients));
            log("Email NON inviata completamente: destinatari inesistenti " + failedRecipients);
        }
        oos.flush();
    }

    /**
     * Restituisce tutte le email ricevute da un utente da una certa data.
     */
    private void handleGetNewEmailsSince(ObjectInputStream ois, ObjectOutputStream oos)
            throws IOException, ClassNotFoundException {
        String userEmail = (String) ois.readObject();
        LocalDateTime since = (LocalDateTime) ois.readObject();

        List<Email> newEmails;
        if (!serverModel.userExists(userEmail)) {
            newEmails = new ArrayList<>();
            log("Richiesta email per utente inesistente: " + userEmail);
        } else {
            newEmails = serverModel.getMailBox(userEmail).getEmailsSince(since);
            String sinceStr = (since == null) ? "inizio" : since.toString();
            log("Inviate " + newEmails.size() + " nuove email a " + userEmail +
                    " (dal " + sinceStr + ")");
        }

        oos.writeObject(newEmails);
        oos.flush();
    }

    /**
     * Elimina un'email specifica per un utente.
     */
    private void handleDeleteEmail(ObjectInputStream ois, ObjectOutputStream oos)
            throws IOException, ClassNotFoundException {
        String userEmail = (String) ois.readObject();
        String emailId = (String) ois.readObject();

        serverModel.deleteEmail(userEmail, emailId);
        oos.writeObject("OK");
        oos.flush();
        log("Email " + emailId + " eliminata per " + userEmail);
    }

    /**
     * Metodo di utilità per il logging.
     * Invia i messaggi alla callback fornita dal ServerController.
     */
    private void log(String message) {
        if (logCallback != null) {
            logCallback.accept(message);
        }
    }
}