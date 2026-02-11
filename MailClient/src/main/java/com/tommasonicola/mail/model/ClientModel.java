package com.tommasonicola.mail.model;

import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Rappresenta il modello lato client per la gestione dell'email.
 * Mantiene informazioni sullo stato di connessione, la casella di posta in arrivo
 * e fornisce funzionalità di validazione e gestione dei tentativi di riconnessione.
 */
public class ClientModel {

    // Pattern regex per validare la sintassi di un indirizzo email
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    // Proprietà dell'indirizzo email dell'utente
    private SimpleStringProperty userEmailAddress;

    // Casella di posta in arrivo (inbox) osservabile per aggiornamenti automatici nell'interfaccia
    private ObservableList<Email> inbox;

    // Proprietà boolean che indica lo stato della connessione (true = connesso, false = disconnesso)
    private SimpleBooleanProperty connected;

    // Timestamp dell'ultima sincronizzazione riuscita con il server
    private LocalDateTime lastSuccessfulSync;

    // Numero di tentativi falliti di riconnessione
    private int failedReconnectionAttempts;

    /**
     * Costruttore del ClientModel.
     * Inizializza le proprietà e la casella di posta vuota.
     */
    public ClientModel() {
        this.userEmailAddress = new SimpleStringProperty("");
        this.inbox = FXCollections.observableArrayList();
        this.connected = new SimpleBooleanProperty(false);
        this.lastSuccessfulSync = null;
        this.failedReconnectionAttempts = 0;
    }

    /**
     * Verifica se un indirizzo email ha un formato sintatticamente valido.
     * @param email Indirizzo email da validare
     * @return true se l'email è valida, false altrimenti
     */
    public static boolean isValidEmailFormat(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    // --- GESTIONE EMAIL UTENTE ---

    public String getUserEmailAddress() {
        return userEmailAddress.get();
    }

    public void setUserEmailAddress(String email) {
        this.userEmailAddress.set(email);
    }

    public SimpleStringProperty userEmailAddressProperty() {
        return userEmailAddress;
    }

    // --- GESTIONE INBOX ---

    /**
     * Restituisce la lista osservabile di email in arrivo.
     * @return Inbox dell'utente
     */
    public ObservableList<Email> getInbox() {
        return inbox;
    }

    /**
     * Aggiunge una singola email alla inbox.
     * @param email Email da aggiungere
     */
    public void addEmail(Email email) {
        inbox.add(email);
    }

    /**
     * Aggiunge più email alla inbox.
     * Utile per il caricamento di email storiche o sincronizzazioni multiple.
     * @param emails Lista di email da aggiungere
     */
    public void addAllEmails(List<Email> emails) {
        inbox.addAll(emails);
    }

    /**
     * Rimuove una email dalla inbox.
     * @param email Email da rimuovere
     */
    public void removeEmail(Email email) {
        inbox.remove(email);
    }

    // --- GESTIONE CONNESSIONE ---

    public boolean isConnected() {
        return connected.get();
    }

    /**
     * Imposta lo stato di connessione.
     * Se la connessione è riuscita, resetta i tentativi falliti e aggiorna l'ultima sincronizzazione.
     * @param value true = connesso, false = disconnesso
     */
    public void setConnected(boolean value) {
        this.connected.set(value);
        if (value) {
            failedReconnectionAttempts = 0;
            lastSuccessfulSync = LocalDateTime.now();
        }
    }

    public SimpleBooleanProperty connectedProperty() {
        return connected;
    }

    // --- GESTIONE RICONNESSIONE ---

    /**
     * Restituisce il timestamp dell'ultima sincronizzazione riuscita.
     * @return LocalDateTime dell'ultima sincronizzazione, null se mai sincronizzato
     */
    public LocalDateTime getLastSuccessfulSync() {
        return lastSuccessfulSync;
    }

    /**
     * Restituisce il numero di tentativi falliti consecutivi di riconnessione.
     * @return numero di tentativi falliti
     */
    public int getFailedReconnectionAttempts() {
        return failedReconnectionAttempts;
    }

    /**
     * Incrementa il contatore dei tentativi falliti.
     * Da chiamare ogni volta che la connessione non riesce.
     */
    public void incrementFailedReconnectionAttempts() {
        this.failedReconnectionAttempts++;
    }

    /**
     * Resetta il contatore dei tentativi falliti.
     * Da chiamare dopo una connessione riuscita o manualmente.
     */
    public void resetFailedReconnectionAttempts() {
        this.failedReconnectionAttempts = 0;
    }
}