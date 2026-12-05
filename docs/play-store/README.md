# Google Play – Vorbereitung (Übersicht)

Ziel: „Audio-Transkript“ (`de.ilianp.audiotranskript`) zusätzlich über Google Play an mehrere
Menschen verteilen. Jeder Nutzer bringt seinen eigenen API-Key mit. GitHub-Releases und
Obtainium laufen parallel weiter.

Stand: 10.11.2026. Die Recherche stützt sich auf developer.android.com (gelesen) und Auszüge aus
der Play-Console-Hilfe (support.google.com war aus der Session nicht direkt abrufbar). Bei
Abweichungen gilt, was die Console beim Ausfüllen anzeigt.

| Teil | Inhalt |
|---|---|
| [01-registrierung.md](01-registrierung.md) | Checkliste Registrierung, Kontotyp, öffentliche Daten, Testpflicht 12 × 14 mit Testerplan, Entwicklerverifizierung |
| [02-technik.md](02-technik.md) | targetSdk 36, AAB, Play App Signing mit eigenem Schlüssel, Updates zwischen Play und GitHub, Vordergrunddienst-Erklärung |
| [03-store-eintrag.md](03-store-eintrag.md) | Store-Texte DE/EN, Grafiken, Datensicherheit, Inhaltseinstufung, App-Zugriff für Prüfer |
| [04-ablauf-bis-produktion.md](04-ablauf-bis-produktion.md) | Reihenfolge in der Play Console bis zur Veröffentlichung |
| [05-kritische-fragen.md](05-kritische-fragen.md) | Impressum, Haftung, Support, Keys, Name/Marke, Daten Dritter |
| [../anleitung-api-keys.md](../anleitung-api-keys.md) | Anleitung für Endnutzer: API-Key anlegen und eintragen |
| [../datenschutz.md](../datenschutz.md) | Datenschutzerklärung (**Entwurf**) |

## Das Wichtigste in fünf Sätzen

1. **Privates Konto** reicht (25 USD einmalig). Es verlangt aber vor dem Start einen
   **geschlossenen Test mit 12 Testern über 14 Tage**. Rechne mit gut drei Wochen von der
   Registrierung bis zur Veröffentlichung.
2. Als **Nicht-Händler** (EU-DSA) sind im Store nur E-Mail und Land sichtbar, nicht deine
   Adresse. Diese Erklärung ist neu und bis 1.2.2027 Pflicht.
3. **targetSdk muss auf 36** (seit 31.8.2026), und Play nimmt nur **AAB**. Beides steht im PR.
4. **Beim Anlegen der App den eigenen Release-Schlüssel als App-Signaturschlüssel hochladen,
   nicht den von Google erzeugten nehmen.** Nur dann können Play und GitHub/Obtainium dieselbe
   Installation aktualisieren. Diese Wahl ist endgültig.
5. Datenschutzerklärung (öffentliche URL **und** Link in der App), Datensicherheitsformular,
   Inhaltseinstufung, Vordergrunddienst-Video und ein Review-Key für die Prüfer sind Pflicht.
   Entwürfe liegen hier.

## Offene Punkte

Entscheidungen, Aufgaben, Ideen und Warnungen führt **cotrack** (Projekt `audio-transkript`,
Kürzel `AT`, Zuordnung in [`COTRACK.md`](../../COTRACK.md)). Kennungen wie D5, A10, I3 oder W1 in
diesen Dokumenten sind die von dort, zum Beispiel `AT:D5`. Hier steht bewusst keine Kopie der
Liste, damit sie nicht auseinanderläuft.
