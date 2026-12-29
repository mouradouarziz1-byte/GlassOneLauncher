# Arabia TV + Radio su TV Samsung

Per televisori Samsung con Tizen, dal 2016 in poi. Samsung non permette di installare app da chiavetta USB: servono un PC sulla stessa rete della TV e un account Samsung gratuito. La prima volta richiede circa un'ora, quasi tutta di download.

## 1. Prepara la TV
1. Apri **App** (Smart Hub) e poi **Impostazioni app**.
2. Digita **12345** con il telecomando o con il tastierino sullo schermo (tasto 123).
3. Attiva **Developer mode**, scrivi l'**indirizzo IP del PC** e conferma. Su Windows lo leggi con il comando `ipconfig`, alla voce "Indirizzo IPv4".
4. Spegni e riaccendi la TV. In App deve comparire "Develop Mode".
5. Annota l'**indirizzo IP della TV** (Impostazioni > Generali > Rete > Stato rete > Impostazioni IP).

## 2. Prepara il PC
1. Installa **Tizen Studio** dal sito Samsung Developers, nella cartella proposta `C:\tizen-studio`.
2. Alla fine si apre **Package Manager**: nella scheda **Extension SDK** installa **TV Extensions** e **Samsung Certificate Extension** (versione 2.0.73 o successiva).

## 3. Crea il certificato
1. Apri **Device Manager**, poi **Remote Device Manager** e **+**: inserisci l'IP della TV, porta 26101, e porta la connessione su **On**. Accetta l'eventuale richiesta sulla TV.
2. Apri **Certificate Manager**, premi **+**, scegli **Samsung** e poi **TV**.
3. Chiama il profilo **ArabiaTV**.
4. Crea un nuovo certificato autore e accedi con il tuo account Samsung. **Conserva il file e la password**: servono per aggiornare l'app.
5. Crea il certificato distributore, privilegio **Public**. Aggiungi il codice **DUID** della TV con il pulsante **+** accanto al dispositivo collegato.

## 4. Installa l'app
1. Estrai lo ZIP di Arabia TV sul PC.
2. Fai doppio clic su **installa-windows.bat**, scrivi l'IP della TV e premi Invio due volte.
3. L'app **Arabia TV + Radio** compare tra le app della TV.

Su Mac e Linux, dalla cartella estratta:

    sdb connect IP_DELLA_TV
    tizen package -t wgt -s ArabiaTV -o . -- app
    tizen install -n "Arabia TV + Radio.wgt" -s IP_DELLA_TV:26101 -- .

## Telecomando
| Tasto | Nell'elenco | Durante la visione |
|---|---|---|
| Frecce | Spostano la selezione | Su e giù cambiano canale |
| OK | Apre il canale | Mostra i comandi (pausa, preferiti, pagina ufficiale) |
| CH + / - | | Cambia canale |
| Indietro | Chiede se uscire | Torna all'elenco |

## Se qualcosa non va
- **La TV non risponde:** l'IP del PC è cambiato oppure la modalità sviluppatore si è disattivata. Ripeti il punto 1.
- **Errore di installazione 1010 o di certificato:** il DUID della TV manca nel certificato distributore. Ricrea il profilo.
- **L'app non si apre più dopo molto tempo:** i certificati hanno una scadenza. Rinnova il profilo e reinstalla.

## Limiti
- I canali "Diretta immediata" si vedono nell'app. Gli altri aprono la pagina ufficiale nel browser della TV, dove il video può non partire: dipende dal sito e dal modello.
- L'elenco dei canali si aggiorna da solo una volta al giorno.
- Playlist personali, sveglia e timer della versione per telefono non sono presenti.
- L'app è stata collaudata con una TV simulata, non su un televisore reale.
