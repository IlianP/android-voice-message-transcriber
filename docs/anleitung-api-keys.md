---
title: Audio-Transkript einrichten – eigenen API-Key anlegen
---

# Audio-Transkript einrichten: eigenen API-Key anlegen

Audio-Transkript schickt deine Sprachnachricht an einen **Transkriptionsdienst** und zeigt dir den
Text an. Die App hat keinen eigenen Server und kein Abo. Du meldest dich deshalb selbst beim
Dienst **OpenRouter** an und trägst dessen **API-Key** in der App ein. Ein API-Key ist ein langes Passwort,
an dem der Dienst erkennt, dass die Anfrage von dir kommt und über dein Konto abgerechnet wird.

> **Kurz gesagt:** Du brauchst einen Key von **OpenRouter**. Damit laufen Transkription und
> Zusammenfassung. 5 $ Guthaben reichen für viele Stunden Sprachnachrichten.

*Stand: November 2026. Preise und die Beschriftung der Webseiten ändern sich gelegentlich. Wenn
etwas anders aussieht als hier beschrieben, findest du den Punkt meist unter „API Keys“ oder
„Keys“ im Menü.*

---

## Was kostet das?

| | **OpenRouter** |
|---|---|
| Wofür in der App | Transkription **und Zusammenfassung** |
| Kosten | Guthaben im Voraus, ab 5 $ (zzgl. ca. 5,5 % Gebühr). Transkription rund **0,10 $ pro Stunde Audio** |
| Was kostet eine 1-Minuten-Nachricht? | ca. 0,2 Cent |
| Erkennungsqualität | sehr gut (Microsoft MAI-Transcribe-2.5) |
| Anmeldung | Google, GitHub oder E-Mail |

---

## OpenRouter-Key anlegen

1. Öffne **[openrouter.ai](https://openrouter.ai)** und tippe auf **„Sign in“**. Anmelden kannst du
   dich mit Google, GitHub oder E-Mail.
2. **Guthaben aufladen:** Menü → **„Credits“** → **„Add Credits“**. Der kleinste Betrag liegt
   bei 5 $. Dazu kommt eine Gebühr von rund 5,5 %. Bezahlen kannst du mit Karte und je nach Land
   mit weiteren Mitteln. Es gibt **kein Abo**: Abgebucht wird nur, was du benutzt. Nicht verbrauchtes Guthaben kann
   laut OpenRouter nach einem Jahr verfallen.
3. **Key anlegen:** Menü → **„Keys“** → **„Create Key“**. Gib ihm einen Namen, zum Beispiel
   `Audio-Transkript`.
4. **Tipp:** Setze beim Anlegen ein **Ausgabelimit** („Credit limit“), zum Beispiel 2 $. Gerät
   der Key in falsche Hände, kann damit nicht mehr ausgegeben werden.
5. Kopiere den Key. Er beginnt mit `sk-or-` und wird nur einmal angezeigt.
6. Trage ihn in der App ins Feld **„OpenRouter API-Key“** ein (siehe unten).

---

## Key in der App eintragen

1. Öffne **Audio-Transkript**.
2. Tippe auf **„Einstellungen öffnen“** oder auf das **Zahnrad** oben rechts.
3. Tippe lange in das Feld **„OpenRouter API-Key“** und wähle **„Einfügen“**.
4. Fertig. Der Key wird sofort gespeichert, einen Speichern-Knopf gibt es nicht. Mit dem Pfeil
   oben links kommst du zurück.

**Ausprobieren:** Öffne in WhatsApp (oder einer anderen App) eine Sprachnachricht. Tippe lange
darauf, dann auf **Teilen** und wähle **„Audio-Transkript → Transkript starten“**.

---

## Häufige Fragen

**Was kostet mich das im Monat?**
Bei OpenRouter etwa 0,10 $ pro Stunde Sprachnachrichten. Wer täglich zehn Nachrichten zu je einer
Minute bekommt, zahlt grob **2 Cent im Monat**. Eine Zusammenfassung kostet Bruchteile eines Cents.
Die 5 $ Startguthaben reichen also sehr lange.

**Wer sieht meine Sprachnachrichten?**
Nur OpenRouter (und Microsoft, dessen Modell dort läuft). Die App schickt das Audio direkt von
deinem Handy dorthin, ohne Umweg über einen Server des App-Entwicklers. Für die Verarbeitung
gelten die Datenschutzbestimmungen von OpenRouter. Details stehen in der
[Datenschutzerklärung](datenschutz.md).

**Ist mein Key sicher?**
Die App speichert ihn verschlüsselt auf deinem Gerät und schickt ihn nur an OpenRouter. Gib ihn trotzdem nicht weiter: Wer deinen Key hat, kann auf deine Kosten Anfragen stellen.
Ein Ausgabelimit begrenzt den möglichen Schaden.

**Ich habe meinen Key verloren oder vermute Missbrauch.**
Lösche den Key auf der Webseite von OpenRouter (gleiche Seite wie beim Anlegen) und lege einen neuen
an. Den neuen Key trägst du in der App ein, der alte ist damit wertlos.

**Kann ich den Key eines Freundes benutzen?**
Technisch ja, aber dann zahlt dein Freund für deine Nachrichten und sieht sie in seinem Verbrauch.
Besser legt jeder seinen eigenen Key an.

**Die App meldet einen Fehler mit „401“ oder „Unauthorized“.**
Der Key ist falsch eingefügt (Leerzeichen, abgeschnitten) oder wurde gelöscht. Kopiere ihn erneut
oder lege einen neuen an.

**Die App meldet „402“, „insufficient credits“ oder „rate limit“.**
Das Guthaben bei OpenRouter ist aufgebraucht oder das Ausgabelimit des Keys erreicht. Lade unter
„Credits“ auf oder erhöhe unter „Keys“ das Limit.
