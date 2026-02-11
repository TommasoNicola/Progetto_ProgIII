package com.tommasonicola.mail.network;

import com.tommasonicola.mail.model.Email;

import java.io.*;
import java.net.ConnectException;
import java.net.Socket;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Gestisce la connessione tra client e server email.
 * Fornisce metodi per:
 *  - verificare l'esistenza di un utente
 *  - inviare email
 *  - recuperare nuove email
 *  - eliminare email
 *  - testare la connessione
 *
 * Utilizza Socket e Object Streams per comunicare con il server.
 */
public class ServerConnection {

    // --- CONFIGURAZIONE SERVER ---
    private static final String SERVER_HOST = "localhost"; // Indirizzo del server
    private static final int SERVER_PORT = 8080;           // Porta su cui il server ascolta

    // --- CONFIGURAZIONE RETRY ---
    private static final int MAX_RETRY_ATTEMPTS = 3;      // Numero massimo di tentativi di connessione
    private static final long RETRY_DELAY_MS = 2000;     // Attesa tra un tentativo e l'altro (ms)

    /**
     * Apre una connessione socket verso il server.
     * Usa il metodo interno con retry automatico.
     *
     * @return Socket connesso
     * @throws IOException se la connessione fallisce
     */
    private Socket openSocket() throws IOException {
        return openSocketWithRetry(1);
    }

    /**
     * Apre una connessione socket con retry automatico in caso di fallimento.
     *
     * @param attempt numero del tentativo corrente
     * @return Socket connesso
     * @throws IOException se tutti i tentativi falliscono
     */
    private Socket openSocketWithRetry(int attempt) throws IOException {
        try {
            return new Socket(SERVER_HOST, SERVER_PORT); // Prova a connettersi
        } catch (ConnectException e) {
            if (attempt < MAX_RETRY_ATTEMPTS) {
                // Attesa prima del prossimo tentativo
                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Connessione interrotta durante retry");
                }
                // Retry ricorsivo incrementando il contatore
                return openSocketWithRetry(attempt + 1);
            } else {
                // Tutti i tentativi falliti
                throw new IOException("Impossibile connettersi al server dopo " + MAX_RETRY_ATTEMPTS + " tentativi");
            }
        }
    }

    /**
     * Verifica se un utente esiste sul server.
     *
     * @param emailAddress email da verificare
     * @return true se l'utente esiste, false altrimenti
     * @throws IOException in caso di errore di connessione o protocollo
     */
    public boolean checkUserExists(String emailAddress) throws IOException {
        try (Socket socket = openSocket();
             ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream ois = new ObjectInputStream(socket.getInputStream())) {

            oos.flush();

            oos.writeObject("CHECK_USER"); // Comando
            oos.writeObject(emailAddress); // Parametro
            oos.flush();

            String response = (String) ois.readObject(); // Risposta server
            return "OK".equals(response);
        } catch (ClassNotFoundException e) {
            throw new IOException("Errore protocollo: " + e.getMessage());
        }
    }

    /**
     * Invia una nuova email al server.
     *
     * @param email Email da inviare
     * @return Risposta del server
     * @throws IOException in caso di errore di connessione o protocollo
     */
    public String sendEmail(Email email) throws IOException {
        try (Socket socket = openSocket();
             ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream ois = new ObjectInputStream(socket.getInputStream())) {

            oos.flush();

            oos.writeObject("SEND_EMAIL"); // Comando
            oos.writeObject(email);        // Oggetto email
            oos.flush();

            Object responseObj = ois.readObject();
            if (responseObj == null) {
                throw new IOException("Il server ha restituito una risposta null");
            }
            return (String) responseObj; // "OK" oppure "ERROR: ..."
        } catch (ClassNotFoundException e) {
            throw new IOException("Errore protocollo: " + e.getMessage());
        }
    }

    /**
     * Recupera tutte le email arrivate dopo un certo timestamp.
     *
     * @param userEmail email dell'utente
     * @param since timestamp da cui recuperare le email (null = tutte)
     * @return lista di nuove email
     * @throws IOException in caso di errore di connessione o protocollo
     */
    @SuppressWarnings("unchecked")
    public List<Email> getNewEmailsSince(String userEmail, LocalDateTime since) throws IOException {
        try (Socket socket = openSocket();
             ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream ois = new ObjectInputStream(socket.getInputStream())) {

            oos.flush();

            oos.writeObject("GET_NEW_EMAILS_SINCE"); // Comando
            oos.writeObject(userEmail);             // Parametro utente
            oos.writeObject(since);                 // Timestamp
            oos.flush();

            return (List<Email>) ois.readObject();  // Lista email
        } catch (ClassNotFoundException e) {
            throw new IOException("Errore protocollo: " + e.getMessage());
        }
    }

    /**
     * Elimina un'email sul server.
     *
     * @param userEmail email dell'utente
     * @param emailId ID dell'email da eliminare
     * @throws IOException in caso di errore
     */
    public void deleteEmail(String userEmail, String emailId) throws IOException {
        try (Socket socket = openSocket();
             ObjectOutputStream oos = new ObjectOutputStream(socket.getOutputStream());
             ObjectInputStream ois = new ObjectInputStream(socket.getInputStream())) {

            oos.flush();

            oos.writeObject("DELETE_EMAIL"); // Comando
            oos.writeObject(userEmail);      // Utente
            oos.writeObject(emailId);        // ID email
            oos.flush();

            String response = (String) ois.readObject();
            if (!"OK".equals(response)) {
                throw new IOException("Errore eliminazione email: " + response);
            }
        } catch (ClassNotFoundException e) {
            throw new IOException("Errore protocollo: " + e.getMessage());
        }
    }

    /**
     * Metodo di utilità per testare la connessione al server senza inviare comandi.
     *
     * @return true se la connessione è possibile, false altrimenti
     */
    public boolean testConnection() {
        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT)) {
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}