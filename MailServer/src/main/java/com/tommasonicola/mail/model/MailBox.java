package com.tommasonicola.mail.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Rappresenta una casella di posta di un utente.
 * Mantiene una lista di email inviate/ricevute e fornisce metodi di gestione.
 */
public class MailBox {

    // L'indirizzo email dell'utente proprietario della mailbox
    private String userEmailAddress;

    // Lista interna delle email. Sempre accessibile in modo thread-safe
    private List<Email> emailList;

    /**
     * Costruttore principale della mailbox.
     * Inizializza la lista interna come vuota.
     */
    public MailBox(String userEmailAddress) {
        this.userEmailAddress = userEmailAddress;
        this.emailList = new ArrayList<>();
    }

    public String getUserEmailAddress() {
        return userEmailAddress;
    }

    /**
     * Restituisce tutte le email ricevute/inviate **dopo una certa data**.
     *
     * @param since la data di riferimento; se null restituisce tutte le email
     * @return lista filtrata di email più recenti di 'since'
     */
    public synchronized List<Email> getEmailsSince(LocalDateTime since) {
        // Se la data non è specificata, restituisce tutte le email
        if (since == null) {
            return new ArrayList<>(emailList);
        }

        // Filtra le email usando lo stream:
        // mantiene solo quelle con date successive a 'since'
        return emailList.stream()
                .filter(email -> email.getDate().isAfter(since))
                .collect(Collectors.toList());
    }

    /**
     * Aggiunge una nuova email alla mailbox.
     * synchronized per garantire che più thread non modifichino la lista contemporaneamente.
     */
    public synchronized void addEmail(Email email) {
        this.emailList.add(email);
    }

    /**
     * Rimuove un'email dalla mailbox dato il suo ID.
     * Usa removeIf per rimuovere in modo efficiente senza dover scorrere manualmente.
     */
    public synchronized void removeEmail(String emailId) {
        emailList.removeIf(email -> email.getId().equals(emailId));
    }

    /**
     * Restituisce una copia di tutte le email della mailbox.
     * Restituisce una copia per proteggere la lista interna (encapsulation).
     */
    public synchronized List<Email> getAllEmails() {
        return new ArrayList<>(emailList);
    }

    /**
     * Restituisce il numero totale di email nella mailbox.
     */
    public synchronized int getEmailCount() {
        return emailList.size();
    }
}