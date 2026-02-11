package com.tommasonicola.mail.persistence;

import com.tommasonicola.mail.model.Email;
import com.tommasonicola.mail.model.MailBox;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Gestisce la persistenza delle mailbox su file.
 * Salvataggio e caricamento sono thread-safe grazie a lock per ogni file.
 */
public class DataManager {

    // Cartella dove vengono salvati i dati
    private static final String DATA_FOLDER = "data";

    // Lock per sincronizzare l'accesso ai file.
    // Un lock per ogni indirizzo email (file)
    private final ConcurrentHashMap<String, ReentrantLock> fileLocks;

    public DataManager() {
        this.fileLocks = new ConcurrentHashMap<>();

        // Crea la cartella data se non esiste
        try {
            Files.createDirectories(Paths.get(DATA_FOLDER));
        } catch (IOException e) {
            System.err.println("Errore creazione cartella data: " + e.getMessage());
        }
    }

    /**
     * Restituisce il lock associato a un determinato file.
     * Se non esiste ancora, lo crea.
     */
    private ReentrantLock getLockForFile(String emailAddress) {
        return fileLocks.computeIfAbsent(emailAddress, k -> new ReentrantLock());
    }

    /**
     * Salva la mailbox di un utente su file in modo sicuro e thread-safe.
     * Usa un file temporaneo per garantire l'atomicità del salvataggio.
     */
    public void saveMailBox(MailBox mailBox) {
        String emailAddress = mailBox.getUserEmailAddress();
        ReentrantLock lock = getLockForFile(emailAddress);

        // Sincronizza l'accesso al file specifico
        lock.lock();
        try {
            String filename = DATA_FOLDER + File.separator + emailAddress + ".dat";

            // Salvataggio su file temporaneo per evitare corruzione
            String tempFilename = filename + ".tmp";

            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(tempFilename))) {
                oos.writeObject(mailBox.getAllEmails()); // Serializza solo le email
                oos.flush();
            }

            // Operazione atomica: rinomina il file temporaneo
            File tempFile = new File(tempFilename);
            File actualFile = new File(filename);

            // Rimuove il vecchio file se esiste
            if (actualFile.exists() && !actualFile.delete()) {
                System.err.println("Warning: impossibile eliminare il vecchio file " + filename);
            }

            // Rinomina il file temporaneo a quello definitivo
            if (!tempFile.renameTo(actualFile)) {
                throw new IOException("Impossibile rinominare il file temporaneo");
            }

        } catch (IOException e) {
            System.err.println("Errore salvataggio mailbox " + emailAddress + ": " + e.getMessage());
            e.printStackTrace();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Carica la mailbox di un utente dal file.
     * Se il file non esiste, restituisce una mailbox vuota.
     */
    public MailBox loadMailBox(String emailAddress) {
        ReentrantLock lock = getLockForFile(emailAddress);

        lock.lock();
        try {
            String filename = DATA_FOLDER + File.separator + emailAddress + ".dat";
            MailBox mailBox = new MailBox(emailAddress);
            File file = new File(filename);

            if (!file.exists()) {
                return mailBox; // mailbox vuota se non esiste il file
            }

            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filename))) {
                @SuppressWarnings("unchecked")
                List<Email> emails = (List<Email>) ois.readObject();
                // Aggiunge le email lette dal file alla mailbox
                for (Email email : emails) {
                    mailBox.addEmail(email);
                }
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Errore caricamento mailbox " + emailAddress + ": " + e.getMessage());
                e.printStackTrace();
            }

            return mailBox;

        } finally {
            lock.unlock();
        }
    }
}