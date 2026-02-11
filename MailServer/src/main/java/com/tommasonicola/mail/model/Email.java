package com.tommasonicola.mail.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Classe che rappresenta un'email.
 * Implementa Serializable per poter essere salvata su file,
 * inviata in rete o deserializzata da framework.
 */
public class Email implements Serializable {

    // Identificatore di versione per la serializzazione
    // Serve a garantire compatibilità tra versioni della classe
    private static final long serialVersionUID = 1L;

    // Identificativo univoco dell'email
    private String id;

    // Mittente dell'email
    private String sender;

    // Lista dei destinatari
    private List<String> recipients;

    // Oggetto dell'email
    private String subject;

    // Corpo del messaggio
    private String text;

    // Data di creazione/invio dell'email
    private LocalDateTime date;

    /**
     * Costruttore vuoto.
     * Necessario per la deserializzazione
     * Qui inizializziamo SOLO le parti tecniche,
     * senza logica di business.
     */
    public Email() {
        // Genera un ID univoco automaticamente
        this.id = UUID.randomUUID().toString();

        // Inizializza la lista per evitare NullPointerException
        this.recipients = new ArrayList<>();

        // NON impostiamo la data qui perchè se no
        // durante la deserializzazione verrebbe sovrascritta
    }

    /**
     * Costruttore principale per creare una nuova email valida.
     */
    public Email(String sender, List<String> recipients, String subject, String text) {

        // Richiama il costruttore vuoto per riutilizzare
        // l'inizializzazione di id e recipients
        this();

        // Validazione del mittente
        if (sender == null || sender.trim().isEmpty()) {
            throw new IllegalArgumentException("Sender cannot be null or empty");
        }

        // Validazione dei destinatari
        if (recipients == null || recipients.isEmpty()) {
            throw new IllegalArgumentException("Recipients cannot be null or empty");
        }

        this.sender = sender;

        // Copia difensiva per evitare modifiche esterne alla lista
        this.recipients = new ArrayList<>(recipients);

        // Evita valori null per subject e text
        this.subject = subject != null ? subject : "";
        this.text = text != null ? text : "";

        // Imposta la data SOLO se non è già presente
        // per distinguere nuova creazione vs deserializzazione
        if (this.date == null) {
            this.date = LocalDateTime.now();
        }
    }

    // --- GETTERS & SETTERS ---

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSender() {
        return sender;
    }

    public void setSender(String sender) {
        this.sender = sender;
    }

    /**
     * Restituisce una copia della lista dei destinatari
     * per proteggere lo stato interno dell'oggetto.
     */
    public List<String> getRecipients() {
        return new ArrayList<>(recipients);
    }

    /**
     * Imposta i destinatari usando una copia difensiva.
     * Se la lista è null, ne crea una vuota.
     */
    public void setRecipients(List<String> recipients) {
        this.recipients = recipients != null
                ? new ArrayList<>(recipients)
                : new ArrayList<>();
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public void setDate(LocalDateTime date) {
        this.date = date;
    }

    /**
     * Rappresentazione testuale utile per debug e logging.
     * Non include il testo completo dell'email per sicurezza.
     */
    @Override
    public String toString() {
        return "Email{" +
                "id='" + id + '\'' +
                ", sender='" + sender + '\'' +
                ", recipients=" + recipients +
                ", subject='" + subject + '\'' +
                ", date=" + date +
                '}';
    }
}