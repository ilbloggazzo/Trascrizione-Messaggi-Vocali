# Changelog

## 1.4.3-beta01 — Compact Home (pre-release Vulkan)
- Titolo completo della Home su una riga, con dimensione adattiva allo spazio disponibile.
- Motore, azioni e impostazioni invariati.
- APK Vulkan sperimentale disponibile su GitHub (Android 12+ ARM64, firma debug); APK CPU pubblico ancora alla versione 1.4.0.

## 1.4.2-beta01 — Compact UI (test locale)
- Riassunto ed Esporta TXT sostituiti dalle icone Modifica testo e Informazioni nel testo in entrambe le interfacce.
- Testo integrale ripristina la trascrizione; Copia e Condividi mantengono il testo completo.
- Rimossa la matita duplicata accanto al titolo.

## 1.4.1-beta01 — Compact UI (test locale)
- Rimossa la funzione Informazioni nel testo dall’app e dalla finestra flottante.
- Modifica testo tramite icona a matita a destra del titolo, con area tattile di 48 dp.
- Formattazione, salvataggio delle correzioni e motore di trascrizione invariati.

## 1.4.0-beta01 — Smart Assistant (pre-release)
- Annullamento cooperativo del vocale in corso (app e overlay), con controllo anche durante importazione e decodifica; latenza variabile secondo il backend.
- Formattazione locale con anteprima, paragrafi e rimozione facoltativa degli intercalari. Il testo originale non viene sovrascritto senza conferma.
- Estrazione indicativa di date, riferimenti temporali, orari, telefoni ed email presenti nel testo; nessuna generazione di appuntamenti.
- Storico raggruppato per data e conservazione facoltativa (24 ore, 7 o 30 giorni), applicata all’accesso.
- Importazione video con traccia audio supportata da Android; stessi limiti dei file audio.
- Protezione facoltativa delle schermate tramite FLAG_SECURE e collegamento alle Issues GitHub.
- Mantiene nome, crediti Stefano Bruno, identificativo, aggiornamenti GitHub e le funzioni della 1.3.0 di test.

## 1.3.0-beta01 — Smart Transcription (test locale)
- Nuovo nome visualizzato: Trascrizione Messaggi Vocali WhatsApp.
- Crediti sviluppatore nella Home e nelle Impostazioni: Stefano Bruno.
- Scelta intelligente dei modelli già scaricati, disattivata di default.
- Stima indicativa del tempo residuo e bolla con avanzamento.
- Controllo aggiornamenti via GitHub Releases (APK CPU), facoltativo all’avvio.
- Notifiche di completamento facoltative, correzioni del testo (anche nella finestra flottante) e salvataggio nello storico, se attivo.
- Timestamp dei segmenti Whisper, frase corrente durante l’ascolto, seek e velocità 1×/1,5×/2×.
- Vulkan sperimentale: verifica preliminare compatibilità e protezione da ripetizione del tentativo dopo arresto nativo.

## 1.2.1-beta01 — Minimal UI
- Six compact vector action icons, scrollable if the overlay is narrow.
- Separate minimize and close controls; confirmation while a transcription is running.
- Play/pause, copy feedback, tooltips and dark-theme support.
- CPU engine unchanged from 1.2.0; experimental Vulkan build fixes and API 31 minimum for that variant.

## 1.2.0-beta01 — Smart Performance
- CPU thread benchmark, timing diagnostics, custom vocabulary, optional high-pass filter and edge-silence trimming.
- Persistent overlay position and size; separate experimental Vulkan build.

## 1.1.2-beta01 — Live
- Progressive decoder preview, vector navigation and experimental short-audio context optimization.

## 1.1.1-beta01 — Performance
- Quantized model options, Turbo mode, cached model and timing.

## 1.1.0-beta01
- Overlay, history, extractive summaries, TXT export, queue and settings.
