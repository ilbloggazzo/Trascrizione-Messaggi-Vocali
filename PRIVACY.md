# Informativa sulla privacy / Privacy notice

**Versione 1.4.3-beta01 · 21 dicembre 2026**

Trascrizione Messaggi Vocali WhatsApp è un'app Android indipendente. Il progetto è gestito dall'account GitHub `ilbloggazzo` ([contatti e segnalazioni](https://github.com/ilbloggazzo/Trascrizione-Messaggi-Vocali/issues)). Non inserire dati personali nelle segnalazioni pubbliche.

## Dati trattati e finalità

Gli audio e i video scelti dall'utente vengono copiati temporaneamente nella cache privata dell'app per trascriverli e riprodurli. La trascrizione in italiano, il dizionario e l’estrazione dei riferimenti sono elaborati localmente; il codice esaminato non contiene un servizio di upload delle registrazioni, telemetria pubblicitaria o account. Non vengono inviati audio o trascrizioni a un server dal motore di riconoscimento.

Lo storico è facoltativo e inizialmente disattivato. Se attivo, memorizza localmente testo, data e durata (fino a 200 voci). Si può eliminare una voce o l'intero storico. I file audio temporanei vengono eliminati al rilascio del risultato; i residui dovuti a interruzioni possono restare fino alla pulizia al successivo avvio dopo 24 ore. Nella 1.4.0 è possibile limitare la conservazione dello storico: le voci più vecchie vengono eliminate quando lo storico viene letto o aggiornato, non a un orario programmato. La formattazione è locale. L’estrazione dei riferimenti è locale e si attiva tramite l’icona Informazioni nel testo. La protezione facoltativa FLAG_SECURE limita screenshot e anteprime compatibilmente con Android; non equivale a cifratura o autenticazione. Modelli e preferenze sono conservati nello spazio privato dell'app. Il backup Android dell'app è disabilitato nel manifest.

## Connessioni Internet e condivisione

Il permesso Internet è usato per scaricare i modelli da Hugging Face e, su richiesta o con controllo automatico esplicitamente attivato, verificare gli aggiornamenti tramite GitHub oppure un indirizzo HTTPS configurato. I server contattati possono ricevere i normali metadati di connessione, come l'indirizzo IP. Si applicano anche le rispettive informative: [Hugging Face](https://huggingface.co/privacy) e quella del gestore dell'URL di aggiornamento scelto. GitHub gestisce il download dell'APK secondo la propria [informativa](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).

Copia e condivisione sono azioni esplicite: il testo può essere reso disponibile ad altre app o salvato nel percorso scelto. L'app non controlla il trattamento successivo da parte di tali servizi. Le notifiche di completamento sono facoltative e non mostrano il testo trascritto. Il permesso di sovrapposizione serve per mostrare il risultato sopra l'app di provenienza; può essere revocato nelle impostazioni Android.

## Controllo dell'utente

L'utente può disabilitare lo storico e il controllo aggiornamenti, cancellare lo storico, revocare il permesso di overlay o eliminare i dati dell'app dalle impostazioni Android. La cancellazione dei dati o la disinstallazione può rimuovere anche modelli e preferenze; i file esportati vanno eliminati separatamente. Non usare trascrizioni automatiche come unico riferimento per informazioni importanti.

## English summary

Audio and recognition are processed locally. Temporary audio is retained in app cache for playback and removed when released; orphaned files are cleaned on a later launch after 24 hours. Optional history (off by default) stores text, date and duration locally. Internet is used for model downloads and optional update checks via GitHub or a user-configured HTTPS address. Network providers may receive ordinary connection metadata. Sharing and clipboard actions are initiated by the user. No advertising SDK or remote transcription endpoint is present in the reviewed source. Delete history or app data through the app/Android settings; separately exported files are not removed automatically. Contact the project via GitHub without posting private content.
