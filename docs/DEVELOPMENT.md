# Trascrizione Messaggi Vocali WhatsApp — 1.4.0-beta01 (test locale)

Evoluzione di VocalText 1.0.0-alpha01. App Android indipendente per trascrivere vocali WhatsApp e altri audio in italiano. Nessuna affiliazione con WhatsApp/Meta. Nessun account, pubblicità, abbonamento o API a pagamento. L'elaborazione audio avviene localmente dopo aver scaricato il modello.

## Compila su Windows

1. Estrai questo archivio in una nuova cartella, conservando il precedente APK funzionante.
2. Fai doppio clic su `COMPILA.bat`. Lo script riutilizza Java, Android SDK, NDK, CMake, Gradle e Git già presenti. Se mancano alcuni componenti, viene chiesta conferma per i download.
3. Il file in uscita è `Trascrizione-Messaggi-Vocali-1.4.0-beta01.apk`. Se fallisce la compilazione, invia `errore-compilazione.txt`.
4. Installa sopra la vecchia app sullo stesso telefono, **senza disinstallarla**. Application ID invariato (`it.vocaltext.app`), versionCode 7. La firma debug deve essere la stessa; se Android rifiuta l'aggiornamento, non disinstallare prima di verificare la chiave.

## Novità 1.1.2

- Barra inferiore fissa con icone vettoriali Home, Storico e Impostazioni; evidenzia la pagina attiva e supporta il tema scuro.
- Accelerazione sperimentale dei vocali fino a 20 secondi, attiva con Turbo (disattivabile separatamente): contesto audio ridotto con margine di almeno quattro secondi, senza tagliare l'audio. Modello, lingua e numero di candidati rimangono invariati. In caso di errore restituito dal motore o testo vuoto riprova con la finestra standard. La qualità può cambiare; confrontare con l'opzione disattivata. Gli audio lunghi usano la finestra standard.
- Anteprima in diretta delle ipotesi testuali del decoder, anche prima della conferma del segmento: aggiornamenti limitati a circa 5 al secondo, nessuna seconda inferenza e nessuna modifica dei punteggi. Il testo può cambiare fino alla conferma; durante caricamento e codifica non esiste ancora testo da mostrare. Disponibile in overlay e a schermo intero.
- Diagnostica tempi di caricamento e inferenza in logcat (tag VocalTextPerf; nessun contenuto audio o testo nei log aggiunti).

## Funzioni e novità

- Condivisione da WhatsApp e importazione di file audio; fino a 12 file per invio; coda e risultati separati nell'overlay (massimo 24 nella stessa sessione).
- Whisper.cpp v1.7.6, lingua forzata italiano, progressi reali dal motore, segmenti parziali e animazione di elaborazione.
- Sei modelli (tre quantizzati Q5_1: Tiny 32 MB, Base 60 MB, Small 190 MB, e tre originali: Tiny 78 MB, Base 148 MB, Small 488 MB). Mantiene i download e la selezione precedenti. Nuovi utenti: Base Q5_1. Verifica SHA256 e dimensione esatta. Modalità Turbo predefinita: fino a 6 thread e meno candidati; disattivandola i modelli Base/Small tornano a 5 candidati e fino a 4 thread. Un solo modello in memoria, liberato dopo 60 secondi di inattività. Cronometro nella finestra flottante. GPU ancora disabilitata. Le ottimizzazioni possono influire sulla precisione e sulla temperatura; confrontare sullo stesso vocale.
- Overlay trascinabile, ridimensionabile, minimizzabile in una bolla; copia, condivisione, ascolto originale, riassunto estrattivo, esportazione TXT. Riassunto seleziona fino a 3 frasi originali (non è generativo).
- Schermo intero: testo modificabile e azioni rapide. Importazione multipla a schermo intero produce testo combinato; ascolto disponibile per il singolo file. Nella finestra flottante ogni audio resta riproducibile durante la sessione.
- Storico locale opzionale (disattivato inizialmente): testo, data, durata, ricerca, cancellazione singola/totale, fino a 200 voci. Non salva gli audio originali. Audio temporanei cancellati alla chiusura del risultato, o ripuliti al successivo avvio dopo 24 ore in caso di arresto improvviso.
- Dimensione font, trasparenza leggera della scheda flottante, tema chiaro/scuro, vibrazione opzionale.
- Controllo aggiornamenti facoltativo: manuale o all'avvio (una volta al giorno) con URL HTTPS configurato dall'utente. Nessun server preimpostato; vedere `version.example.json`. L'APK non viene installato automaticamente.

## Collaudo richiesto

Questa revisione non è stata compilata con Android NDK/SDK né provata su smartphone. Verificare tempi a modello freddo e caldo, qualità e memoria. Conservare la versione stabile finché la beta non è collaudata.

Test consigliati: aggiornamento senza perdita del Base; condivisione di un vocale breve e uno lungo; confronto Base/Small sullo stesso messaggio; modalità aereo; copia e condivisione; riassunto; ascolto; trascinamento, ridimensionamento e minimizzazione; coda di due audio; storico abilitato e cancellazione; esportazione TXT; modalità scura; vibrazione. Le trascrizioni automatiche possono contenere errori. Il limite tecnico di durata rimane 30 minuti per audio, massimo 200 MiB per file, per contenere l'uso di memoria. Small consuma più RAM e può essere più lento. La finestra è sovrapposta, non integrata nelle chat.

## Scheda store proposta

Nome dell’app: **Trascrizione Messaggi Vocali WhatsApp** (37 caratteri). Titolo breve proposto per eventuale store: **Trascrizione Messaggi Vocali**. Descrizione breve: **Trascrivi vocali WhatsApp in italiano, offline e senza account.** App indipendente: il riferimento a WhatsApp descrive la compatibilità e non indica affiliazione. Pubblicazione Google Play non ancora effettuata; verificare i requisiti di distribuzione e dichiarazioni dei permessi prima di pubblicare.

## Motore e modelli

- https://github.com/ggml-org/whisper.cpp/tree/v1.7.6 — MIT
- https://huggingface.co/ggerganov/whisper.cpp — modelli Whisper convertiti

## Novità 1.2.0 beta01 — Smart Performance
- Compilazione CPU normale con COMPILA.bat. Variante Vulkan sperimentale separata: richiede Vulkan SDK Windows, glslc e toolchain C++ host; non verificata. La GPU si attiva dalle impostazioni solo nella variante dedicata. Se Whisper restituisce un errore, riprova su CPU; un crash nativo non è recuperabile in-process. Backend indicato come richiesto, non come misurato.
- Benchmark: attiva dalle impostazioni (Turbo acceso, GPU spenta), poi condividi un audio fino a 30 secondi. Esegue più prove; usa il numero di thread più veloce tra le prove con testo identico. Il risultato del primo passaggio non viene sostituito. Le misure sono indicative e dipendono da temperatura e carico.
- Diagnostica: tempi reali di preparazione, setup modello, inferenza e totale; copia senza audio o testo.
- Dizionario personale (prompt locale), filtro passa-alto 80 Hz e rimozione conservativa dei soli silenzi ai bordi, disattivati inizialmente. Non è un sistema di soppressione del rumore neurale o un VAD completo.
- Posizione e dimensione della finestra memorizzate. Nessun redesign della grafica.
- Conservare APK precedente. Nessuna garanzia di aumento di velocità; compilazione e test Android ancora necessari.

## Novità 1.2.1 beta01 — Minimal UI
- Sei icone vettoriali su una sola barra orizzontale, scorrevole nelle finestre strette. Etichette accessibili e tooltip con pressione prolungata.
- Copia con conferma visiva, ascolto con pausa/ripresa, evidenziazione testo/riassunto. Condividi ed esporta operano sul testo integrale; Copia opera sul testo integrale nell’overlay e sul testo visibile nella schermata interna.
- Controlli minimizza e chiudi distinti, conferma in finestra durante la trascrizione. Chiudendo, l'elaborazione già avviata termina in background e gli altri vocali in coda vengono rimossi.
- Motore e impostazioni 1.2.0 invariati. Compilazione CPU: COMPILA.bat. Variante Vulkan: COMPILA-VULKAN-SPERIMENTALE.bat (include le correzioni precedenti, minSdk 31 solo nella copia Vulkan).
- Build Android e test sul telefono non eseguiti in questo ambiente.
