> **Versione 1.4.3-beta01 — APK Vulkan sperimentale disponibile.** Build di test Android 12+ ARM64, firmata Android Debug. La versione CPU pubblica 1.4.0-beta01 rimane disponibile separatamente.

<div align="center">
<img src="docs/logo.svg" alt="Logo Trascrizione Messaggi Vocali WhatsApp" width="96" />

# Trascrizione Messaggi Vocali WhatsApp

**Vocali in italiano, direttamente sul tuo Android.**

**Sviluppata da Stefano Bruno**

[![Download Vulkan 1.4.3](https://img.shields.io/badge/Download-APK%20Vulkan%201.4.3-087F70?style=for-the-badge)](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases/download/v1.4.3-beta01/Trascrizione-Messaggi-Vocali-1.4.3-beta01-Vulkan.apk)

[![Download APK CPU](https://img.shields.io/badge/Download-APK%20CPU%201.4.0-546D67?style=for-the-badge)](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases/tag/v1.4.0-beta01)

[![Android](https://img.shields.io/badge/Android-10%2B-3DDC84)](#compatibilità) [![Licenza](https://img.shields.io/badge/License-MIT-blue)](LICENSE) [![Stato](https://img.shields.io/badge/Status-Beta-orange)](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases)

[Scarica i sorgenti 1.4.3 (ZIP)](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/archive/refs/tags/v1.4.3-beta01.zip)

[Italiano](#italiano) · [English](#english) · [Privacy](PRIVACY.md) · [Changelog](CHANGELOG.md)
</div>

## Anteprime dell'app / App previews

| Home | Trascrizione | Finestra flottante |
| :---: | :---: | :---: |
| [![Home](./docs/preview-home.svg)](./docs/preview-home.svg) | [![Trascrizione](./docs/preview-transcription.svg)](./docs/preview-transcription.svg) | [![Finestra flottante](./docs/preview-overlay.svg)](./docs/preview-overlay.svg) |

Apri le immagini a dimensione intera: [Home](./docs/preview-home.svg) · [Trascrizione](./docs/preview-transcription.svg) · [Finestra flottante](./docs/preview-overlay.svg).

*Anteprime illustrative della versione 1.4.3 Beta con testo di esempio, non screenshot acquisiti da uno smartphone. / Illustrative UI previews of version 1.4.3 Beta with sample text, not device screenshots.*

### Informazioni nel testo · 1.4.3

[![Anteprima Smart Assistant](./docs/preview-smart-assistant.svg)](./docs/preview-smart-assistant.svg)

*Mockup illustrativo, non screenshot del dispositivo.*

## Italiano

Trascrivi vocali condivisi da WhatsApp e altri file audio in italiano. Dopo il download iniziale del modello, la trascrizione avviene **offline sul dispositivo**, senza account, pubblicità o abbonamenti. È un progetto indipendente, non affiliato a WhatsApp o Meta.

### Funzionalità

- Condivisione di un vocale all'app o importazione audio.
- Finestra flottante trascinabile, ridimensionabile e minimizzabile.
- Anteprima progressiva della trascrizione, stato e cronometro; il testo provvisorio può cambiare.
- Copia, condivisione, ascolto dell'audio, modifica del testo, informazioni nel testo e testo integrale.
- Storico locale facoltativo, ricerca e cancellazione.
- Sei modelli Whisper Tiny/Base/Small, originali e quantizzati; Turbo, benchmark CPU e diagnostica.
- Dizionario personale, filtro passa-alto e rimozione facoltativa dei silenzi ai bordi.
- Tema chiaro/scuro, icone compatte e impostazioni della finestra.

### Funzioni introdotte nella 1.3.0 di test

- Scelta intelligente tra i modelli già scaricati e stima indicativa del tempo residuo.
- Bolla con avanzamento e indicatore di completamento.
- Correzione del testo, timestamp, barra audio e velocità di ascolto.
- Notifiche facoltative e controllo aggiornamenti tramite GitHub Releases.
- Vulkan sperimentale, con fallback su errori gestibili; non sui crash nativi.

### Novità della 1.4.3 Beta – Compact Home

- Titolo completo della Home su una sola riga, con dimensione del carattere adattiva.

### Novità della 1.4.2 Beta – Compact UI

- Annullamento cooperativo del vocale in corso (app e overlay), con controllo anche durante importazione e decodifica; latenza variabile secondo il backend.
- Formattazione locale con anteprima, paragrafi e rimozione facoltativa degli intercalari. Il testo originale non viene sovrascritto senza conferma.
- Rimossi i comandi Riassunto ed Esporta TXT dalla barra delle azioni.
- Le sei icone della barra sono Copia, Condividi, Ascolta, Modifica testo (matita), Informazioni nel testo (i) e Testo integrale. I riferimenti individuati automaticamente vanno verificati.
- Storico raggruppato per data e conservazione facoltativa (24 ore, 7 o 30 giorni), applicata all’accesso.
- Importazione video con traccia audio supportata da Android; stessi limiti dei file audio.
- Protezione facoltativa delle schermate tramite FLAG_SECURE e collegamento alle Issues GitHub.
- Mantiene nome, crediti Stefano Bruno, identificativo, aggiornamenti GitHub e le funzioni della 1.3.0 di test.

### Installazione

1. Scegli [Vulkan 1.4.3 sperimentale](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases/download/v1.4.3-beta01/Trascrizione-Messaggi-Vocali-1.4.3-beta01-Vulkan.apk) (Android 12+ ARM64, build debug) oppure [CPU 1.4.0](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases/tag/v1.4.0-beta01).
2. Consenti temporaneamente l'installazione da questa fonte Android e installa il file.
3. Avvia l'app, scarica un modello (Base Q5_1 consigliato per iniziare), autorizza la finestra flottante se la desideri.
4. In WhatsApp, tieni premuto un vocale, scegli **Condividi** e seleziona **Trascrizione Messaggi Vocali WhatsApp**.

Gli aggiornamenti richiedono la stessa firma. Una build di sviluppo firmata con una chiave diversa non è aggiornabile direttamente: conserva prima i dati importanti. Il primo download del modello necessita di Internet. La finestra è un overlay, non un'integrazione nativa nella chat.

### Compatibilità

| Variante | Requisiti | Stato |
|---|---|---|
| CPU | Android 10+ (API 29), ARM64 | APK pubblico 1.4.0; sorgenti 1.4.3 |
| Vulkan | Android 12+ (API 31), ARM64, GPU compatibile | APK 1.4.3 sperimentale (firma debug) |

I tempi e l'accuratezza dipendono da dispositivo, modello e qualità audio. Le trascrizioni automatiche possono contenere errori. Il limite corrente è 30 minuti e 200 MiB per file.

### Compilazione e contributi

Su Windows estrai/clona il progetto e avvia `COMPILA.bat` per la build CPU di sviluppo. Per la build Vulkan avvia `COMPILA-VULKAN-SPERIMENTALE.bat` (richiede Vulkan SDK e Visual Studio Build Tools già installati). L’APK di test viene salvato nella cartella del progetto. Per dettagli: [guida tecnica](docs/DEVELOPMENT.md). Per compilare e firmare localmente una release: `PREPARA-APK-PUBBLICO.bat`.

Segnala problemi o idee in [Issues](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/issues/new/choose). Non allegare audio privati, trascrizioni, password o chiavi di firma. Consulta [Privacy](PRIVACY.md) e [Licenze di terze parti](THIRD_PARTY_NOTICES.md).

## English

An independent Android app for transcribing Italian voice messages shared from WhatsApp and other audio files. After downloading a speech model, recognition runs locally on your phone. No account, ads or subscription. Not affiliated with WhatsApp or Meta.

**Features:** floating overlay, progressive transcription preview, copy/share/playback, text editing, reference extraction, full text, optional local history, six Whisper models, CPU benchmark, custom vocabulary and light/dark themes.

**Install:** download the [experimental 1.4.3 Vulkan APK](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases/download/v1.4.3-beta01/Trascrizione-Messaggi-Vocali-1.4.3-beta01-Vulkan.apk) or the [1.4.0 CPU APK](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/releases/tag/v1.4.0-beta01), allow installation from the chosen Android source, download a model, and share an audio message to the app. CPU requires Android 10+ and ARM64. Vulkan requires Android 12+ and compatible hardware; its debug-signed test build cannot directly update differently signed APKs. Recognition is currently limited to Italian. An Internet connection is required to download models and for optional update checks; transcription itself is local.

**1.4.3 beta:** the full Home title fits on a single line using adaptive text sizing.

**1.4.2 beta:** cooperative cancellation (backend-dependent), local text formatting, compact edit and reference actions replacing summary and TXT export, history grouped by date, optional retention on access, video audio import and optional screenshot protection.

**Build:** run `COMPILA.bat` on Windows, or `COMPILA-VULKAN-SPERIMENTALE.bat` for the experimental Vulkan build. The 1.4.3 experimental Vulkan APK and source are available; the public CPU APK remains at version 1.4.0. The source is licensed under MIT; dependencies retain their own licenses. See [Privacy](PRIVACY.md), [Changelog](CHANGELOG.md) and [Issues](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/issues/new/choose).
