# Mail Client / Mail Server

Progetto di laboratorio composto da due applicazioni JavaFX distinte che comunicano tramite socket Java.

## Struttura del progetto

```
├── MailClient/   # Applicazione client per la gestione della posta
└── MailServer/   # Applicazione server che gestisce le caselle di posta
```

## Descrizione

### Mail Server

Il server gestisce le caselle di posta elettronica degli utenti registrati. Mantiene la persistenza dei messaggi su file (txt, binari o JSON) e dispone di un'interfaccia grafica che mostra il log degli eventi: apertura/chiusura connessioni, invio messaggi, errori di consegna.

Il server ha un numero fisso di account precompilati (3 per la demo) e non supporta la registrazione di nuovi utenti da client. La verifica dell'esistenza degli indirizzi email è responsabilità del server.

### Mail Client

Il client permette a ciascun utente di gestire la propria inbox. All'avvio chiede l'indirizzo email come unica forma di autenticazione, ne verifica la correttezza sintattica tramite regex e poi si connette al server per verificarne l'esistenza.

#### Funzionalità della GUI

- Visualizzazione e scorrimento della lista messaggi in inbox
- Visualizzazione dettagliata di un singolo messaggio
- Composizione e invio di nuovi messaggi (con uno o più destinatari)
- Risposta al mittente (Reply) o a tutti i destinatari (Reply All)
- Inoltro di messaggi (Forward)
- Eliminazione di messaggi dalla inbox
- Aggiornamento automatico della inbox e notifica all'arrivo di nuovi messaggi
- Indicatore dello stato di connessione con il server (connesso/non connesso)

## Architettura

Entrambe le applicazioni sono basate su **JavaFX** e seguono il pattern **MVC**. Non è prevista comunicazione diretta tra View e Model: ogni interazione è mediata dal Controller o supportata dal pattern Observer/Observable tramite le classi JavaFX (Properties, ObservableLists, ecc.).

Client e server girano su **JVM distinte** e comunicano esclusivamente tramite **socket Java** con trasmissione di dati testuali. Le connessioni sono stateless (come HTTP): il client apre una connessione per ogni operazione, senza mantenere socket permanenti.

Il sistema è progettato per parallelizzare le attività non sequenziali e gestire correttamente la mutua esclusione sulle risorse condivise.

## Gestione degli errori e resilienza

- Il client non va in crash se il server viene spento
- In caso di disconnessione, il client si riconnette automaticamente quando il server torna disponibile
- Gli errori vengono segnalati all'utente tramite la GUI

## Requisiti tecnici

- Java con JavaFX
- Maven (wrapper incluso: `mvnw` / `mvnw.cmd`)
- Nessun database: la persistenza è gestita tramite file
