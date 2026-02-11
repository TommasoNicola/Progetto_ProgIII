package com.tommasonicola.mail.model;

import com.tommasonicola.mail.persistence.DataManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServerModel {

    // Mappa che associa un indirizzo email alla sua mailbox
    private final Map<String, MailBox> userMap;

    // Gestore della persistenza dei dati (salvataggio/caricamento)
    private DataManager dataManager;

    /**
     * Costruttore del ServerModel.
     * Inizializza utenti predefiniti e carica le mailbox salvate sul disco.
     */
    public ServerModel(DataManager dataManager) {
        this.userMap = new HashMap<>();
        this.dataManager = dataManager;

        // Crea utenti predefiniti
        createNewUser("user1@mail.com");
        createNewUser("user2@mail.com");
        createNewUser("user3@mail.com");

        // Carica le mailbox salvate per ogni utente
        loadAllMailBoxes();
    }

    /**
     * Crea una nuova mailbox per un utente.
     * @param emailAddress Indirizzo email dell'utente
     */
    private void createNewUser(String emailAddress) {
        userMap.put(emailAddress, new MailBox(emailAddress));
    }

    /**
     * Carica tutte le mailbox dal disco.
     * Questo permette di avere in memoria le email già salvate.
     */
    private void loadAllMailBoxes() {
        for (String email : userMap.keySet()) {
            MailBox loadedMailBox = dataManager.loadMailBox(email);

            // Copia tutte le email caricate nella mailbox in memoria
            for (var emailObj : loadedMailBox.getAllEmails()) {
                userMap.get(email).addEmail(emailObj);
            }
        }
    }

    /**
     * Verifica se un utente esiste.
     * @param emailAddress Indirizzo email da controllare
     * @return true se l'utente esiste, false altrimenti
     */
    public synchronized boolean userExists(String emailAddress) {
        return userMap.containsKey(emailAddress);
    }

    /**
     * Gestisce l'invio di una nuova email.
     * Controlla la validità del mittente e dei destinatari, salva le email sulle mailbox dei destinatari.
     * @param email Email da inviare
     * @param authenticatedUser Utente autenticato che sta inviando l'email
     * @return Lista dei destinatari inesistenti o messaggi di errore
     */
    public synchronized List<String> processNewEmail(Email email, String authenticatedUser) {
        List<String> failedRecipients = new ArrayList<>();

        // SICUREZZA: Il mittente deve corrispondere all'utente autenticato
        if (!email.getSender().equals(authenticatedUser)) {
            failedRecipients.add("SECURITY_ERROR: Mittente non autorizzato");
            return failedRecipients;
        }

        // VALIDAZIONE: Il mittente deve esistere
        if (!userExists(email.getSender())) {
            failedRecipients.add("SENDER_NOT_FOUND: " + email.getSender());
            return failedRecipients;
        }

        // Invia email a ciascun destinatario
        for (String recipient : email.getRecipients()) {
            if (userExists(recipient)) {
                // Aggiungi email alla mailbox del destinatario
                userMap.get(recipient).addEmail(email);

                // Salvataggio immediato su disco per persistenza
                dataManager.saveMailBox(userMap.get(recipient));
            } else {
                // Aggiungi destinatari inesistenti alla lista dei fallimenti
                failedRecipients.add(recipient);
            }
        }

        return failedRecipients;
    }

    /**
     * Restituisce la mailbox di un utente.
     * @param user Indirizzo email dell'utente
     * @return MailBox dell'utente
     */
    public synchronized MailBox getMailBox(String user) {
        return userMap.get(user);
    }

    /**
     * Elimina un'email dalla mailbox di un utente.
     * Aggiorna immediatamente il salvataggio su disco.
     * @param user Indirizzo email dell'utente
     * @param emailId ID dell'email da eliminare
     */
    public synchronized void deleteEmail(String user, String emailId) {
        if (userExists(user)) {
            userMap.get(user).removeEmail(emailId);

            // Salva subito le modifiche su disco
            dataManager.saveMailBox(userMap.get(user));
        }
    }
}