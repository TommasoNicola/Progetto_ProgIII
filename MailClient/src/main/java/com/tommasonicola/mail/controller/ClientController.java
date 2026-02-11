package com.tommasonicola.mail.controller;

import com.tommasonicola.mail.model.ClientModel;
import com.tommasonicola.mail.model.Email;
import com.tommasonicola.mail.network.ServerConnection;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Controller principale dell'applicazione client di posta elettronica.
 * Gestisce l'interfaccia utente JavaFX e coordina le interazioni tra il model
 * (ClientModel) e la connessione al server (ServerConnection).
 *
 * Responsabilità principali:
 * - Gestione del login dell'utente
 * - Visualizzazione e gestione della casella di posta in arrivo
 * - Composizione e invio di nuove email
 * - Sincronizzazione automatica con il server
 * - Gestione dello stato di connessione e riconnessione automatica
 */
public class ClientController {

    // --- SEZIONE LOGIN ---
    // Componenti UI per la schermata di login
    @FXML private VBox loginBox;
    @FXML private TextField emailLoginField;
    @FXML private Button loginButton;
    @FXML private Label loginErrorLabel;

    // --- SEZIONE PRINCIPALE ---
    // Componenti UI per l'interfaccia principale (visibile dopo il login)
    @FXML private VBox mainBox;
    @FXML private Label userEmailLabel;
    @FXML private Label connectionStatusLabel;

    // --- SEZIONE INBOX ---
    // Componenti UI per la visualizzazione e gestione della posta in arrivo
    @FXML private ListView<Email> emailListView;
    @FXML private TextArea emailDetailArea;
    @FXML private Button deleteButton;
    @FXML private Button replyButton;
    @FXML private Button replyAllButton;
    @FXML private Button forwardButton;

    // --- SEZIONE COMPOSIZIONE ---
    // Componenti UI per la composizione di nuove email
    @FXML private TextField recipientsField;
    @FXML private TextField subjectField;
    @FXML private TextArea messageTextArea;
    @FXML private Button sendButton;

    // Model che gestisce i dati del client
    private ClientModel model;

    // Gestore della connessione al server
    private ServerConnection serverConnection;

    // Timer per l'aggiornamento automatico periodico
    private Timer updateTimer;

    // Formatter per la visualizzazione delle date nel formato italiano
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * Metodo di inizializzazione chiamato automaticamente da JavaFX dopo il caricamento dell'FXML.
     * Inizializza il model, la connessione al server e configura l'interfaccia iniziale.
     */
    public void initialize() {
        model = new ClientModel();
        serverConnection = new ServerConnection();

        // Inizialmente mostra solo la schermata di login
        mainBox.setVisible(false);
        mainBox.setManaged(false);

        setupLoginHandlers();
        setupInboxHandlers();
        setupComposeHandlers();
    }

    // ========== GESTIONE LOGIN ==========

    /**
     * Configura gli event handler per la schermata di login.
     * Permette il login sia tramite click del bottone che premendo Enter.
     */
    private void setupLoginHandlers() {
        loginButton.setOnAction(e -> handleLogin());
        emailLoginField.setOnAction(e -> handleLogin());
    }

    /**
     * Gestisce il processo di login dell'utente.
     *
     * Fasi del processo:
     * 1. Validazione sintattica dell'indirizzo email
     * 2. Verifica dell'esistenza dell'utente sul server (in background)
     * 3. Se valido, mostra l'interfaccia principale e avvia la sincronizzazione
     */
    private void handleLogin() {
        String email = emailLoginField.getText().trim();
        loginErrorLabel.setText("");

        // Validazione sintattica dell'indirizzo email
        if (!ClientModel.isValidEmailFormat(email)) {
            loginErrorLabel.setText("Formato email non valido");
            return;
        }

        // Verifica esistenza utente sul server (operazione in background per non bloccare l'UI)
        Task<Boolean> loginTask = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return serverConnection.checkUserExists(email);
            }
        };

        // Gestione del risultato positivo della verifica
        loginTask.setOnSucceeded(event -> {
            if (loginTask.getValue()) {
                model.setUserEmailAddress(email);
                showMainInterface();
                startAutoUpdate();
            } else {
                loginErrorLabel.setText("Utente non esistente sul server");
            }
        });

        // Gestione degli errori di connessione
        loginTask.setOnFailed(event -> {
            loginErrorLabel.setText("Impossibile connettersi al server");
        });

        new Thread(loginTask).start();
    }

    /**
     * Mostra l'interfaccia principale dopo un login riuscito.
     * Nasconde la schermata di login e configura i binding per lo stato di connessione.
     */
    private void showMainInterface() {
        // Nasconde la schermata di login
        loginBox.setVisible(false);
        loginBox.setManaged(false);

        // Mostra l'interfaccia principale
        mainBox.setVisible(true);
        mainBox.setManaged(true);

        userEmailLabel.setText("Utente: " + model.getUserEmailAddress());

        // Binding per l'aggiornamento automatico dello stato della connessione
        model.connectedProperty().addListener((obs, oldVal, newVal) -> {
            connectionStatusLabel.setText(newVal ? "● Connesso" : "○ Non connesso");
            connectionStatusLabel.setStyle(newVal ?
                    "-fx-text-fill: green;" : "-fx-text-fill: red;");
        });

        // Esegue la prima sincronizzazione con il server
        syncWithServer();
    }

    // ========== GESTIONE INBOX ==========

    /**
     * Configura gli event handler e il binding per la sezione inbox.
     * Imposta la visualizzazione delle email nella lista e i pulsanti di azione.
     */
    private void setupInboxHandlers() {
        // Collega la ListView all'ObservableList del model
        emailListView.setItems(model.getInbox());

        // Cell factory personalizzata per visualizzare le email nella lista
        emailListView.setCellFactory(lv -> new ListCell<Email>() {
            @Override
            protected void updateItem(Email email, boolean empty) {
                super.updateItem(email, empty);
                if (empty || email == null) {
                    setText(null);
                } else {
                    // Formattazione della visualizzazione: mittente, oggetto e data
                    String from = "Da: " + email.getSender();
                    String subject = "Oggetto: " + email.getSubject();
                    String date = email.getDate().format(DATE_FORMATTER);
                    setText(from + "\n" + subject + "\n" + date);
                }
            }
        });

        // Listener per la selezione di un'email: mostra i dettagli
        emailListView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> showEmailDetails(newVal)
        );

        // Configurazione degli event handler per i pulsanti di azione
        deleteButton.setOnAction(e -> handleDelete());
        replyButton.setOnAction(e -> handleReply(false));
        replyAllButton.setOnAction(e -> handleReply(true));
        forwardButton.setOnAction(e -> handleForward());
    }

    /**
     * Visualizza i dettagli completi di un'email selezionata.
     * Mostra mittente, destinatari, oggetto, data e corpo del messaggio.
     *
     * @param email Email da visualizzare, null se nessuna selezione
     */
    private void showEmailDetails(Email email) {
        if (email == null) {
            // Nessuna email selezionata: pulisce l'area dettagli e disabilita i pulsanti
            emailDetailArea.clear();
            deleteButton.setDisable(true);
            replyButton.setDisable(true);
            replyAllButton.setDisable(true);
            forwardButton.setDisable(true);
            return;
        }

        // Email selezionata: abilita i pulsanti di azione
        deleteButton.setDisable(false);
        replyButton.setDisable(false);
        replyAllButton.setDisable(false);
        forwardButton.setDisable(false);

        // Costruisce la visualizzazione dei dettagli
        StringBuilder details = new StringBuilder();
        details.append("Da: ").append(email.getSender()).append("\n");
        details.append("A: ").append(String.join(", ", email.getRecipients())).append("\n");
        details.append("Oggetto: ").append(email.getSubject()).append("\n");
        details.append("Data: ").append(email.getDate().format(DATE_FORMATTER)).append("\n");
        details.append("\n--- Messaggio ---\n\n");
        details.append(email.getText());

        emailDetailArea.setText(details.toString());
    }

    /**
     * Gestisce l'eliminazione di un'email.
     * Mostra un dialogo di conferma prima di procedere con l'eliminazione.
     */
    private void handleDelete() {
        Email selected = emailListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        // Dialogo di conferma per l'eliminazione
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Conferma eliminazione");
        alert.setHeaderText("Eliminare questo messaggio?");
        alert.setContentText("L'operazione non può essere annullata.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteEmailFromServerAndLocal(selected);
            }
        });
    }

    /**
     * Elimina un'email sia dal server che dal model locale.
     * L'operazione viene eseguita in background.
     *
     * @param email Email da eliminare
     */
    private void deleteEmailFromServerAndLocal(Email email) {
        Task<Void> deleteTask = new Task<>() {
            @Override
            protected Void call() throws Exception {
                serverConnection.deleteEmail(model.getUserEmailAddress(), email.getId());
                return null;
            }
        };

        // Gestione del successo dell'eliminazione
        deleteTask.setOnSucceeded(e -> {
            model.removeEmail(email);
            emailDetailArea.clear();
            showInfo("Email eliminata con successo");
        });

        // Gestione degli errori di eliminazione
        deleteTask.setOnFailed(e -> {
            showError("Errore eliminazione email dal server");
        });

        new Thread(deleteTask).start();
    }

    /**
     * Gestisce la risposta a un'email.
     * Pre-compila il form di composizione con i destinatari, l'oggetto e il messaggio originale.
     *
     * @param replyAll true per rispondere a tutti (mittente + destinatari), false per rispondere solo al mittente
     */
    private void handleReply(boolean replyAll) {
        Email selected = emailListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        // Imposta i destinatari in base al tipo di risposta
        if (replyAll) {
            // Reply All: mittente + tutti i destinatari originali (escluso se stesso)
            List<String> allRecipients = new ArrayList<>();
            allRecipients.add(selected.getSender());
            for (String recipient : selected.getRecipients()) {
                if (!recipient.equals(model.getUserEmailAddress())) {
                    allRecipients.add(recipient);
                }
            }
            recipientsField.setText(String.join(", ", allRecipients));
        } else {
            // Reply: solo al mittente
            recipientsField.setText(selected.getSender());
        }

        // Imposta l'oggetto con prefisso "Re:" se non già presente
        String replySubject = selected.getSubject().startsWith("Re: ") ?
                selected.getSubject() : "Re: " + selected.getSubject();
        subjectField.setText(replySubject);

        // Pre-compila il messaggio con il testo originale
        messageTextArea.setText("\n\n--- Messaggio originale ---\n" + selected.getText());
        messageTextArea.positionCaret(0);

        // Sposta il focus sul campo del messaggio
        messageTextArea.requestFocus();
    }

    /**
     * Gestisce l'inoltro di un'email.
     * Pre-compila il form di composizione con l'oggetto e il messaggio originale.
     */
    private void handleForward() {
        Email selected = emailListView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        // Pulisce il campo destinatari (da compilare manualmente)
        recipientsField.clear();

        // Imposta l'oggetto con prefisso "Fwd:" se non già presente
        String fwdSubject = selected.getSubject().startsWith("Fwd: ") ?
                selected.getSubject() : "Fwd: " + selected.getSubject();
        subjectField.setText(fwdSubject);

        // Pre-compila il messaggio con le informazioni dell'email originale
        messageTextArea.setText("\n\n--- Messaggio inoltrato ---\n" +
                "Da: " + selected.getSender() + "\n" +
                "Oggetto: " + selected.getSubject() + "\n\n" +
                selected.getText());
        messageTextArea.positionCaret(0);

        // Sposta il focus sul campo destinatari
        recipientsField.requestFocus();
    }

    // ========== GESTIONE COMPOSIZIONE EMAIL ==========

    /**
     * Configura gli event handler per la sezione di composizione email.
     */
    private void setupComposeHandlers() {
        sendButton.setOnAction(e -> handleSend());
    }

    /**
     * Gestisce l'invio di una nuova email.
     *
     * Fasi del processo:
     * 1. Validazione dei campi obbligatori
     * 2. Parsing e validazione dei destinatari
     * 3. Creazione dell'oggetto Email
     * 4. Invio al server (in background)
     * 5. Aggiornamento dell'interfaccia in base al risultato
     */
    private void handleSend() {
        String recipientsText = recipientsField.getText().trim();
        String subject = subjectField.getText().trim();
        String text = messageTextArea.getText().trim();

        // Validazione: almeno un destinatario è obbligatorio
        if (recipientsText.isEmpty()) {
            showError("Inserire almeno un destinatario");
            return;
        }

        // Parsing dei destinatari (separati da virgola o punto e virgola)
        List<String> recipients = new ArrayList<>();
        for (String recipient : recipientsText.split("[,;]")) {
            String trimmed = recipient.trim();
            if (!trimmed.isEmpty()) {
                recipients.add(trimmed);
            }
        }

        // Validazione sintattica di ogni indirizzo email destinatario
        for (String recipient : recipients) {
            if (!ClientModel.isValidEmailFormat(recipient)) {
                showError("Formato email non valido: " + recipient);
                return;
            }
        }

        // Creazione dell'oggetto Email
        Email email = new Email(model.getUserEmailAddress(), recipients, subject, text);

        // Invio dell'email al server (operazione in background)
        Task<String> sendTask = new Task<>() {
            @Override
            protected String call() throws Exception {
                return serverConnection.sendEmail(email);
            }
        };

        // Gestione del risultato dell'invio
        sendTask.setOnSucceeded(e -> {
            String response = sendTask.getValue();
            if (response.startsWith("OK")) {
                showInfo("Email inviata con successo");
                clearComposeForm();
                syncWithServer();
                model.setConnected(true);
            } else {
                // Il server ha restituito un errore
                showError(response.replace("ERROR: ", ""));
            }
        });

        // Gestione degli errori di connessione durante l'invio
        sendTask.setOnFailed(e -> {
            model.setConnected(false);
            showError("Errore invio email: impossibile contattare il server.\nRitentare più tardi.");
        });

        new Thread(sendTask).start();
    }

    /**
     * Pulisce il form di composizione email.
     * Utilizzato dopo l'invio riuscito di un'email.
     */
    private void clearComposeForm() {
        recipientsField.clear();
        subjectField.clear();
        messageTextArea.clear();
    }

    // ========== AGGIORNAMENTO AUTOMATICO ==========

    /**
     * Avvia il timer per l'aggiornamento automatico periodico.
     * Ogni 5 secondi sincronizza con il server e tenta la riconnessione se disconnesso.
     */
    private void startAutoUpdate() {
        updateTimer = new Timer(true);
        updateTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                syncWithServer();
                // Se disconnesso, tenta la riconnessione
                if (!model.isConnected()) {
                    attemptReconnection();
                }
            }
        }, 5000, 5000); // Primo aggiornamento dopo 5 secondi, poi ogni 5 secondi
    }

    /**
     * Tenta di ristabilire la connessione con il server.
     * Viene chiamato automaticamente quando il client è in stato disconnesso.
     */
    private void attemptReconnection() {
        Task<Boolean> reconnectTask = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return serverConnection.testConnection();
            }
        };

        // Gestione del risultato del test di connessione
        reconnectTask.setOnSucceeded(e -> {
            if (reconnectTask.getValue()) {
                // Connessione riuscita: sincronizza con il server
                syncWithServer();
            } else {
                // Connessione fallita: incrementa il contatore dei tentativi
                model.incrementFailedReconnectionAttempts();
            }
        });

        // Gestione degli errori durante il test di connessione
        reconnectTask.setOnFailed(e -> {
            model.incrementFailedReconnectionAttempts();
        });

        new Thread(reconnectTask).start();
    }

    /**
     * Sincronizza la casella di posta con il server.
     * Scarica le nuove email ricevute dall'ultima sincronizzazione riuscita.
     * Aggiorna lo stato di connessione in base al risultato.
     */
    private void syncWithServer() {
        Task<List<Email>> syncTask = new Task<>() {
            @Override
            protected List<Email> call() throws Exception {
                return serverConnection.getNewEmailsSince(
                        model.getUserEmailAddress(),
                        model.getLastSuccessfulSync()
                );
            }
        };

        // Gestione del successo della sincronizzazione
        syncTask.setOnSucceeded(e -> {
            List<Email> newEmails = syncTask.getValue();
            if (!newEmails.isEmpty()) {
                model.addAllEmails(newEmails);
                showNotification("Ricevuti " + newEmails.size() + " nuovi messaggi");
            }

            // Aggiorna lo stato di connessione
            boolean wasDisconnected = !model.isConnected();
            model.setConnected(true);

            // Se era disconnesso, aggiorna l'UI per mostrare la riconnessione
            if (wasDisconnected) {
                Platform.runLater(() -> {
                    connectionStatusLabel.setText("● Connesso");
                    connectionStatusLabel.setStyle("-fx-text-fill: green;");
                });
            }
        });

        // Gestione degli errori di sincronizzazione
        syncTask.setOnFailed(e -> {
            boolean wasConnected = model.isConnected();
            model.setConnected(false);

            // Se era connesso, aggiorna l'UI per mostrare la disconnessione
            if (wasConnected) {
                Platform.runLater(() -> {
                    connectionStatusLabel.setText("○ Non connesso - Tentativo di riconnessione...");
                    connectionStatusLabel.setStyle("-fx-text-fill: orange;");
                });
            }
        });

        new Thread(syncTask).start();
    }

    // ========== METODI DI UTILITÀ ==========

    /**
     * Mostra un dialogo di errore all'utente.
     *
     * @param message Messaggio di errore da visualizzare
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Errore");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Mostra un dialogo informativo all'utente.
     *
     * @param message Messaggio informativo da visualizzare
     */
    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Informazione");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Mostra una notifica temporanea (auto-chiusura dopo 3 secondi).
     * Utilizzata principalmente per notificare l'arrivo di nuove email.
     *
     * @param message Messaggio di notifica da visualizzare
     */
    private void showNotification(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Nuovi messaggi");
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.show();

            // Timer per chiudere automaticamente la notifica dopo 3 secondi
            new Timer().schedule(new TimerTask() {
                @Override
                public void run() {
                    Platform.runLater(() -> alert.close());
                }
            }, 3000);
        });
    }

    /**
     * Metodo di pulizia chiamato alla chiusura dell'applicazione.
     * Ferma il timer di aggiornamento automatico per evitare memory leak.
     */
    public void shutdown() {
        if (updateTimer != null) {
            updateTimer.cancel();
        }
    }
}