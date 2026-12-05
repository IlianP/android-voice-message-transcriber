# Audio-Transkript

Android-App, die geteilte **Sprachnachrichten / Audiodateien transkribiert**. Man teilt
eine Audiodatei (z. B. eine WhatsApp-Sprachnachricht) mit „Audio-Transkript", die App
schickt sie an einen Transkriptionsdienst und zeigt den Text an – zum Kopieren, Teilen
und **parallel Anhören**.

## Funktionen

- **Teilen → Transkribieren**: reagiert auf `ACTION_SEND` (und `ACTION_SEND_MULTIPLE`) mit
  `audio/*`. Im Teilen-Dialog stehen zwei Ziele zur Wahl: **„Transkript starten"** und
  **„Zwischenspeichern"** (siehe [Mehrere Nachrichten am Stück](#mehrere-nachrichten-am-stück)).
- **Transkription** über:
  - **OpenRouter** (`microsoft/mai-transcribe-2.5`) – primär. Microsofts MAI-Transcribe-2.5 ist der
    Nachfolger von MAI-Transcribe-2 (das den FLEURS-Benchmark anführte) und kostet ebenfalls
    0,10 $ pro Stunde Audio; OpenRouter reicht den
    Listenpreis von Microsoft durch, spart aber den Azure-Account. Audio geht base64-kodiert
    in einem einzigen Request raus, es bleibt nichts beim Anbieter liegen.
  - **Groq** (`whisper-large-v3-turbo`) – optionaler Fallback.
  - **Soniox** (`stt-async-v5`) – letzter Fallback (kurzer Upload, wird direkt nach dem
    Abruf des Texts wieder gelöscht; Soniox selbst löscht Uploads nie automatisch).
    Beim App-Start werden zusätzlich Reste abgeräumt, falls die App vorher abgestürzt ist –
    ausschließlich eigene Uploads, erkennbar an `client_reference_id`, und erst ab 10 Minuten
    Alter, damit eine laufende Transkription nicht getroffen wird.
- **▶️ Nachricht anhören** direkt beim Lesen, mit einstellbarem Tempo **1× / 1,5× / 2× / 2,5×**,
  Play/Pause, Fortschrittsleiste und Zeitanzeige.
- **Wiedergabe-Benachrichtigung** wie bei Spotify & Co.: solange eine Nachricht läuft, steht sie
  fest in der Benachrichtigungsleiste und auf dem Sperrbildschirm – mit Fortschrittsbalken,
  Play/Pause, **±5 s** und zwei Tacho-Tasten für **langsamer / schneller**. Kopfhörer-Tasten
  funktionieren ebenfalls.
- Transkript **kopieren** / **teilen**, Text ist markierbar.
- **Zusammenfassung** auf Wunsch (siehe [Zusammenfassung](#zusammenfassung)): ab 2 Minuten
  Gesamtdauer bietet die App sie von selbst an, bei kürzeren Nachrichten reicht ein Tipp auf
  „Zusammenfassung erstellen". Läuft über denselben OpenRouter-Key.
- **Verlauf**: die letzten Transkriptionen bleiben samt Audio auf dem Gerät – wie viele und wie
  lange, stellt man in den Einstellungen ein (Standard: 10 Einträge, 7 Tage). Beim Öffnen aus
  dem App-Drawer ist die zuletzt transkribierte Nachricht wieder da, ältere holt man über die
  Liste zurück – jeweils ohne erneuten API-Aufruf. Langes Drücken auf einen Eintrag löscht ihn
  (mit Rückfrage).
- **Eigener Eintrag in der Übersicht der laufenden Apps** – auch wenn die App aus einer
  Sprachnachricht heraus geöffnet wurde.
- Sprache wählbar: automatisch / Deutsch / Englisch.
- API-Keys werden lokal in `SharedPreferences` gespeichert.

## Aufbau des Bildschirms

Keys trägt man einmal ein, danach geht es nur noch um Transkript und Player. Der Bildschirm ist
entsprechend sortiert:

1. **Kopfzeile** – eine einzige Zeile: links der zugeklappte **Verlauf** („Verlauf (3) · vor
   5 Minuten"), rechts ein Ordner-Symbol („Audiodatei auswählen") und das Zahnrad für die
   **Einstellungen**. Kein App-Titel, keine Einstellungszeile – der Platz gehört dem Transkript.
   Aufgeklappt zeigt der Verlauf eine Liste, aus der sich jede gespeicherte Nachricht mit Text
   und Audio zurückholen lässt; langes Drücken bietet das Löschen des Eintrags an. Solange noch
   kein Key gesetzt ist, steht darunter eine Karte „Einstellungen öffnen".
2. **Einstellungen** (`SettingsScreen.kt`) – ein eigener Bildschirm hinter dem Zahnrad, statt einer
   aufklappbaren Zeile: API-Keys, Sprache, Verlaufs-Grenzen (Anzahl, Tage), belegter Speicher und
   „Verlauf löschen", ganz unten die installierte Version. Keys und Sprache werden beim Tippen gespeichert. Die Verlaufs-Grenzen gelten
   erst beim Verlassen – vorher zeigt der Bildschirm, wie viele Einträge dadurch wegfallen würden,
   und das Durchklicken der Stufen löscht nichts auf dem Weg.
3. **Zusammenfassung** – direkt über dem Transkript, nur mit OpenRouter-Key: als Angebot, als
   aufklappbare Karte mit Stichpunkten oder, bei kurzen Nachrichten, als schlichter Textknopf.
4. **Transkript** – der eigentliche Inhalt, mit Kopieren / Teilen / Neu. Scrollt frei.
5. **Player** – als `bottomBar` des `Scaffold` fest am unteren Rand verankert. Er bleibt sichtbar
   und bedienbar, egal wie weit das Transkript darüber gescrollt ist, und liegt in Daumenreichweite.
   Die Leiste zeichnet ihr eigenes `navigationBarsPadding()`, weil die App unter Android 15
   zwangsweise edge-to-edge läuft.

Der Player erscheint nur, wenn tatsächlich eine Audiodatei geteilt, ausgewählt oder aus dem
Verlauf geladen wurde – sonst gibt es keine bottomBar und der Inhalt bekommt die volle Höhe.

## Verlauf und Wiedervorlage

`TranscriptHistory.kt` legt jede fertige Transkription unter `filesDir/history/` ab: den Text in
einer kleinen `index.json`, das Audio als Kopie daneben. Die Kopie ist nötig, weil die
`content://`-URI einer geteilten WhatsApp-Nachricht nur eine befristete Leseberechtigung mitbringt,
die mit dem Task verfällt und sich nicht dauerhaft übernehmen lässt (`ACTION_SEND` vergibt keine
persistierbare Berechtigung). Ohne Kopie gäbe es beim Zurückholen also nichts mehr abzuspielen.
Die Bytes liegen für den Upload ohnehin schon im Speicher, deshalb reicht `WizperClient` sie als
`AudioPayload` durch, statt die Datei ein zweites Mal zu lesen.

Aufgeräumt wird beim Lesen und Schreiben nach den `HistoryLimits` aus den Einstellungen
(Standard 10 Einträge / 7 Tage, wählbar in Stufen bis 100 Einträge / 365 Tage), und Audiodateien, auf die kein Eintrag mehr zeigt, verschwinden mit. Wird
dieselbe Nachricht erneut transkribiert, ersetzt das ihren Eintrag (erkannt am SHA-256 der Audio-
Bytes), statt eine zweite Kopie anzulegen.

Der Verlauf wird ausdrücklich **nicht** ins Cloud-Backup übernommen: `backup_rules.xml` und
`data_extraction_rules.xml` schließen das Verzeichnis aus, sodass Transkripte und Sprachnachrichten
das Gerät nicht verlassen.

## Zusammenfassung

`SummaryClient.kt` fasst ein fertiges Transkript über OpenRouters Chat-Endpunkt zusammen, mit
**DeepSeek V4.1 Flash** (`deepseek/deepseek-v4.1-flash`, 0,10 $ / 0,50 $ pro Mio. Tokens Ein-/
Ausgabe – eine Zusammenfassung kostet Bruchteile eines Cents). Ausgewählt anhand der
[Benchmark-Heaven-API](https://benchmarkheaven.com) (September 2026): nahe der Preis-/Leistungs-
Pareto-Front, jung, und mit ~235 Tokens/s deutlich schneller als das noch etwas günstigere
GLM 5.3 Flash – man wartet ja am Bildschirm darauf.

- **Nie automatisch.** Ab `SummaryClient.SUGGEST_FROM_MS` (2 Minuten, Einzelnachricht oder
  Stapel insgesamt) erscheint über dem Transkript eine Karte „Lange Nachricht · 4:32 –
  Zusammenfassen"; darunter nur ein Textknopf. Die Dauer kommt vom Player, der sie für die
  durchgehende Zeitleiste ohnehin ermittelt.
- **Schon während der Transkription angeboten.** Die Karte steht da, sobald die Länge bekannt
  ist. Ein Tipp merkt die Zusammenfassung vor („Wird zusammengefasst, sobald das Transkript
  fertig ist …"); sie startet dann von selbst, sobald der Text da ist.
- **Gestreamt und ohne Reasoning.** Der erste Stichpunkt erscheint nach typisch 0,3–0,5 s, die
  übrigen bauen sich beim Lesen auf. Grundlage ist eine Messung
  (`.github/scripts/summary_latency.py`, Workflow „Zusammenfassung – Latenz- und
  Qualitätsvergleich"): Mit Reasoning dachte das Modell 300–1.700 Tokens lang nach, bevor das
  erste Wort kam – meist 3–6 s, einmal 22 s –, bei dreifachen Kosten und ohne bessere
  Zusammenfassung. Streaming kostet dasselbe wie eine Antwort am Stück.
- **Routing „günstig, aber schnell":** nach Preis sortiert, aber Anbieter bevorzugt, die im
  Median binnen 1,5 s anfangen und ≥ 80 Tokens/s liefern (`preferred_max_latency` /
  `preferred_min_throughput`). In der Messung so teuer wie reines Sortieren nach Tempo.
- **3–7 Stichpunkte in der Sprache des Transkripts.** Ein Stapel geht mit nummerierten
  Nachrichten hinein. Das Transkript wird als Inhalt übergeben, nicht als Anweisung.
- **Datenschutz-Routing:** der Request verlangt `data_collection: deny` und `zdr: true` –
  OpenRouter leitet nur an Anbieter weiter, die weder trainieren noch speichern.
- **Im Verlauf gespeichert** (Feld `summary` im Eintrag), damit sie beim erneuten Öffnen nicht
  noch einmal bezahlt wird. Wird dieselbe Nachricht neu transkribiert, fällt die alte
  Zusammenfassung weg – sie gehörte zu einem anderen Text.

## Mehrere Nachrichten am Stück

Schickt jemand mehrere Sprachnachrichten hintereinander, müssen sie nicht einzeln transkribiert
werden. Die App meldet sich im Teilen-Dialog mit **zwei Zielen** an – Android zeigt sie als Auswahl
unter dem App-Symbol, so wie bei Dropbox:

- **Zwischenspeichern** – die Nachricht wird nur geparkt. Die App öffnet sich dabei nicht; ein
  kurzer Toast („2 Nachrichten zwischengespeichert …") bestätigt es, und man bleibt im Chat.
- **Transkript starten** – transkribiert diese Nachricht **zusammen mit allen zwischengespeicherten**,
  in der Reihenfolge, in der sie geteilt wurden. Ohne zwischengespeicherte Nachrichten ist das
  genau das bisherige Verhalten.

Ablauf also: alle bis auf die letzte Nachricht mit „Zwischenspeichern" teilen, die letzte mit
„Transkript starten". Werden mehrere Nachrichten auf einmal markiert und geteilt
(`ACTION_SEND_MULTIPLE`), ist das ebenfalls ein Stapel; auch „Audiodatei auswählen" (Ordner-Symbol
oben) nimmt mehrere Dateien.

**Transkription:** ein Request pro Nachricht (höchstens drei gleichzeitig), kein Zusammenschneiden
von Audio. Das Ergebnis ist *ein* Transkript: auf dem Bildschirm mit einer Überschrift „Nachricht
1 / 2 / 3" vor jedem Teil, beim Kopieren/Teilen ebenso nummeriert („Nachricht 1:" …), damit
man auch beim Empfänger sieht, wo eine Nachricht endet.
Scheitert eine Nachricht, meldet der Fehler, welche („Nachricht 2 von 3: …").

**Wiedergabe:** die Player-Leiste läuft **durchgehend** vom Anfang der ersten bis zum Ende der
letzten Nachricht – Fortschrittsbalken, Gesamtdauer und ±10 s gelten über alle hinweg, eine
Nachricht geht nahtlos in die nächste über, und unter dem Balken steht „Nachricht 2 von 3".
Zusätzlich **springt** ein Tipp auf eine Überschrift „▶ Nachricht N" im Transkript direkt an deren
Anfang.

**Liegen gebliebenes:** Wurde auch die letzte Nachricht versehentlich nur zwischengespeichert,
zeigt der Hauptbildschirm eine Karte „N Nachrichten zwischengespeichert" mit **Jetzt
transkribieren** und **Verwerfen**. Nach 24 Stunden verfallen zwischengespeicherte Nachrichten von
selbst, damit sie nicht Tage später in ein fremdes Gespräch rutschen.

Technisch: `QueueShareActivity` ist unsichtbar (transluzent, eigene leere `taskAffinity`) und
kopiert das Audio nach `filesDir/pending/` (`PendingQueue.kt`), bevor sie sich beendet – die
Leseberechtigung einer geteilten URI endet mit der Activity. Ein Stapel ist im Verlauf **ein**
Eintrag mit einer Audiodatei pro Nachricht.

## Eigener Eintrag in den „letzten Apps"

Ohne Zutun landet eine per `ACTION_SEND` gestartete Activity **im Task der teilenden App** – die
App taucht dann in der Übersicht der laufenden Apps nicht als eigene Karte auf, sondern nur unter
WhatsApp. `MainActivity` läuft deshalb mit `android:launchMode="singleTask"`: sie bekommt einen
eigenen Task und damit eine eigene Karte, und eine zweite geteilte Nachricht erreicht dieselbe
Instanz über `onNewIntent` (statt eine weitere zu starten) – mitgezählt über eine `deliveryId`,
damit auch dieselbe Nachricht zweimal hintereinander zwei Durchläufe auslöst. Die neue Nachricht ersetzt dort die
angezeigte und wird sofort transkribiert; ein einfacher Start aus dem App-Drawer bringt dagegen die
zuletzt gespeicherte Nachricht zurück.

## Der Player (neu)

`MessagePlayer.kt` kapselt einen `MediaPlayer` in `MessagePlayerController` und stellt den
Zustand (Position, Dauer, Tempo, Play/Pause) als Compose-State bereit. `MessagePlayerBar`
rendert die Bedienelemente als fixierte Leiste am unteren Bildschirmrand, sobald eine
Sprachnachricht geteilt wurde. Das Tempo wird über `MediaPlayer.playbackParams.setSpeed(...)` gesetzt
(API 23+). Damit lässt sich die Nachricht **gleichzeitig lesen und hören**.

### Wiedergabe-Benachrichtigung

`PlaybackNotifier.kt` spiegelt den Player in eine `MediaSessionCompat` und eine `MediaStyle`-
Benachrichtigung. Sie erscheint beim ersten Abspielen – egal ob die App vorne ist oder minimiert –
und verschwindet, wenn die Nachricht zu Ende gehört ist oder der Bildschirm den Player freigibt
(neue Nachricht, App geschlossen).

- **Tasten**: −5 s · Play/Pause · +5 s · langsamer · schneller. Die Tempo-Tasten sind ein Tacho mit
  Zeiger nach links bzw. rechts und gehen die Stufen 1× → 2,5× durch; das aktuelle Tempo steht als
  Untertitel („Tempo 1,5×") und wird wie ein Tipp in der App für die nächste Nachricht gemerkt.
- **Ab Android 13** baut das System die Mediensteuerung aus der Session statt aus der
  Benachrichtigung: ±5 s sind die ersten beiden Custom Actions und belegen damit die Plätze von
  „zurück/weiter", die Tempo-Tasten die beiden Plätze danach. Der Fortschrittsbalken (ab Android 10)
  kommt ebenfalls aus der Session und läuft mit dem Tempo mit, ohne dass die App ihn aktualisiert.
- **Nicht wegwischbar, solange sie läuft**: `PlaybackService` hält die Benachrichtigung als
  Vordergrunddienst (`mediaPlayback`) – das schützt eine lange Nachricht im Hintergrund auch davor,
  dass Android die App beendet. Pausiert verlässt der Dienst den Vordergrund; die Benachrichtigung
  bleibt zum Weiterhören stehen, lässt sich dann aber wegwischen.
- Keine Berechtigungsabfrage: Medien-Benachrichtigungen sind von `POST_NOTIFICATIONS` ausgenommen.

## Projektstruktur

```
app/src/main/java/de/ilianp/audiotranskript/
├── MainActivity.kt      # UI (Compose): Scaffold, Kopfzeile mit Verlauf, Transkriptions-Panel
├── SettingsScreen.kt    # Einstellungen hinter dem Zahnrad: Keys, Sprache, Verlaufs-Grenzen
├── MessagePlayer.kt     # ▶️ Audio-Player mit Tempo 1×–2,5×, fix am unteren Rand
├── PlaybackNotifier.kt  # Media-Session + Wiedergabe-Benachrichtigung (±5 s, Tempo)
├── PlaybackService.kt   # Vordergrunddienst, hält die Benachrichtigung während der Wiedergabe
├── TranscriptHistory.kt # Verlauf: Transkripte + Audiokopien in filesDir, Grenzen einstellbar
├── PendingQueue.kt      # „Zwischenspeichern": geparkte Nachrichten bis zur letzten
├── QueueShareActivity.kt # unsichtbares Teilen-Ziel „Zwischenspeichern"
├── WizperClient.kt      # Orchestrierung: OpenRouter, dann Groq, dann Soniox
├── OpenRouterClient.kt  # OpenRouter STT API (MAI-Transcribe-2.5)
├── SummaryClient.kt     # Zusammenfassung über OpenRouter (DeepSeek V4.1 Flash)
├── GroqClient.kt        # Groq Whisper API
├── SonioxClient.kt      # Soniox Async API (Upload → Job → Poll → Ergebnis → Aufräumen)
├── AudioInput.kt        # Liest die geteilte Audiodatei + MIME-/Endungs-Erkennung
├── Settings.kt          # SharedPreferences + Sprachoptionen
└── DebugLog.kt          # Soniox-Job-Log (nur Debug-Builds)
```

## Installation

Fertige APKs liegen unter [Releases](../../releases). Zwei Wege:

**Empfohlen: Obtainium** (automatische Updates)

1. [Obtainium](https://github.com/ImranR98/Obtainium/releases) installieren.
2. In Obtainium auf „Add App" und die URL dieses Repos einfügen.
3. Ab jetzt meldet Obtainium jedes neue Release und installiert es auf Tippen.

**Manuell**

Neuestes `Audio-Transkript-*.apk` von der Releases-Seite laden und öffnen. Android
fragt einmalig nach der Erlaubnis, Apps aus dieser Quelle zu installieren.

Ein Deinstallieren der alten Version ist nicht nötig – alle Releases sind mit
demselben Schlüssel signiert und installieren sich als reguläres Update.

## Build

```bash
./gradlew assembleDebug     # Debug-APK   -> app/build/outputs/apk/debug/
./gradlew assembleRelease   # Release-APK -> app/build/outputs/apk/release/
./gradlew test              # Unit-Tests (offline, kein API-Key nötig)
./gradlew testDebugUnitTest --tests '*ScreenshotTest*'   # Screenshots -> app/build/screenshots/
```

- `minSdk` 26, `targetSdk`/`compileSdk` 36 (Google-Play-Pflicht seit 31.08.2026)
- Jetpack Compose (Material 3), OkHttp, Kotlin Coroutines
- `versionCode`/`versionName` kommen aus den Umgebungsvariablen `VERSION_CODE`
  und `VERSION_NAME`; ohne sie baut Gradle als `1` / `1.0-dev`.

## Releases

`.github/workflows/tests.yml` prüft jeden Pull Request mit `./gradlew test
assembleDebug`, bevor etwas nach `main` geht – am PR steht dann ein grünes Häkchen
oder ein rotes Kreuz.

`.github/workflows/release.yml` baut bei jedem Push auf `main` ein signiertes
Release-APK und veröffentlicht es unter einem Tag `v1.0.<Lauf-Nummer>`. Die
Release-Notes werden aus den Commits seit dem letzten Tag erzeugt. Derselbe Lauf baut zusätzlich ein
AAB für Google Play und hängt es als Artefakt an den Workflow-Lauf, nicht ans Release (siehe
[docs/play-store/02-technik.md](docs/play-store/02-technik.md)). Der Workflow
lässt sich in den Actions auch manuell starten.

### Release-Signierung einrichten

Einmalig nötig, sonst bricht der Workflow mit einer Fehlermeldung ab.

**1. Keystore erzeugen** – lokal, nicht in einer Cloud-Session:

```bash
keytool -genkeypair -v -keystore release.jks -alias release \
  -keyalg RSA -keysize 2048 -validity 10000
```

> **Diese Datei und die Passwörter gut sichern.** Geht der Schlüssel verloren,
> lässt sich für die bestehende Installation nie wieder ein Update ausliefern –
> Nutzer müssten die App deinstallieren und neu einrichten. Ein Backup an einem
> Ort, der nicht das Repo ist (Passwortmanager, verschlüsseltes Backup).

**2. Als Base64 kodieren:**

```bash
base64 -w0 release.jks    # macOS: base64 -i release.jks
```

**3. Repository-Secrets anlegen** unter *Settings → Secrets and variables →
Actions → New repository secret*:

| Secret | Inhalt |
|---|---|
| `KEYSTORE_BASE64` | die Base64-Ausgabe aus Schritt 2 |
| `KEYSTORE_PASSWORD` | Passwort des Keystores |
| `KEY_ALIAS` | `release` |
| `KEY_PASSWORD` | Passwort des Schlüssels (oft identisch mit dem Keystore-Passwort) |

**Lokal signiert bauen** (optional): eine `keystore.properties` neben
`settings.gradle.kts` anlegen – sie ist über `.gitignore` ausgeschlossen:

```properties
storeFile=/absoluter/pfad/zu/release.jks
storePassword=...
keyAlias=release
keyPassword=...
```

Fehlt beides, fällt der Release-Build auf den Debug-Schlüssel zurück und warnt
dabei. Solche APKs eignen sich zum Testen, aber nicht zum Verteilen.

## Tests

### Optische Tests (Screenshots ohne Emulator)

`app/src/testDebug/.../ScreenshotTest.kt` rendert den echten Bildschirm auf der JVM und legt
PNGs unter `app/build/screenshots/` ab:

```bash
./gradlew testDebugUnitTest --tests '*ScreenshotTest*'
```

Möglich macht das Robolectric im `NATIVE`-Graphics-Modus – echte Pixel, kein Emulator, keine
Hardwarebeschleunigung nötig. Damit lässt sich ein UI-Umbau auch dort ansehen und in CI prüfen,
wo kein Gerät und kein KVM verfügbar ist. Der Ablauf ist der echte: der Transkriptionsaufruf geht
gegen einen `MockWebServer` (über `OpenRouterClient.baseUrl`), der Player bekommt über
`ShadowMediaPlayer` eine Dauer, und die Einstellungen kommen aus den echten `SharedPreferences`.

Abgedeckte Zustände: Erststart ohne Key, Kopfzeile, Einstellungsbildschirm (auch mit Warnung
beim Kürzen des Verlaufs), Verlaufsliste und Löschen per langem Druck, Transkript mit fixierter
Player-Leiste sowie der gescrollte Zustand. Dialoge laufen in einem eigenen Fenster und fehlen
deshalb auf den Bildern; sie werden per Assertion geprüft. Die Bilder sind Review-Artefakte, keine Golden Files – geprüft wird per
Assertion nur, was ein Bild allein nicht zeigt, etwa dass die letzte Inhaltszeile über der
Player-Leiste endet und nicht dahinter verschwindet.

**Grenze:** Robolectric meldet keine System-Bar-Insets. Statusleiste und Gestenleiste tauchen in
den Screenshots also nicht auf, und das `navigationBarsPadding()` der Player-Leiste lässt sich
damit nicht nachweisen – das bleibt ein Check am echten Gerät.

Die Tests liegen im `testDebug`-Source-Set: die Host-Activity stammt aus `ui-test-manifest`, einer
reinen Debug-Abhängigkeit.

`app/src/test/.../OpenRouterClientTest.kt` deckt `OpenRouterClient` gegen einen `MockWebServer` ab:
Request-Form (Modell, base64-Audio, Format-Mapping, Sprache), beide OpenRouter-Fehlerformen
(HTTP-Fehler und `error`-Objekt mit HTTP 200) sowie leere und kaputte Antworten.
`SummaryClientTest.kt` macht dasselbe für die Zusammenfassung, inklusive Datenschutz-Routing
und nummerierter Stapel.

`app/src/test/.../SonioxClientTest.kt` deckt `SonioxClient` gegen einen `MockWebServer` ab:
Upload → Poll → Transkript → Aufräumen im Erfolgsfall, beide Soniox-Fehlerformen (HTTP-Fehler
mit `message`-Feld und `status: error`), Timeout, sowie alle Filterregeln des Start-Sweeps
(`cleanUpLeftovers`) – eigener vs. fremder `client_reference_id`, Alters-Schwelle, laufende
Jobs, Pagination. Läuft komplett offline über `./gradlew test`, ohne echten Soniox-Key.
`SonioxClient.baseUrl`/`pollIntervalMs`/`timeoutMs` sind dafür `internal var` statt `const val`,
damit Tests sie umbiegen können.

## Einrichtung

Beim ersten Start über „Einstellungen öffnen" (oder das Zahnrad oben rechts) einen API-Key
eintragen – gespeichert wird beim Tippen. Danach eine Sprachnachricht aus einer anderen App mit
„Audio-Transkript" teilen.

Welcher Anbieter, was er kostet und wie man den Key Schritt für Schritt anlegt, steht in der
**[Anleitung: eigenen API-Key anlegen](docs/anleitung-api-keys.md)**. Kurzfassung: kostenlos
geht es mit Groq, die beste Erkennung und die Zusammenfassung gibt es mit OpenRouter.

Die Keys werden ausschließlich in der App eingegeben und verschlüsselt auf dem Gerät
abgelegt – sie stehen an keiner Stelle im Code oder im Build.

## Datenschutz

Die App hat keinen eigenen Server. Geteilte Audiodateien werden zur Transkription direkt an den
ersten Anbieter gesendet, für den ein Key eingetragen ist – **OpenRouter** (MAI-Transcribe-2.5),
sonst bzw. als Fallback **Groq**, zuletzt **Soniox**; dort gelten deren Datenschutzbestimmungen. Soniox-Uploads löscht die App direkt nach
dem Abruf des Transkripts wieder, Reste werden beim nächsten App-Start abgeräumt.
API-Keys und Einstellungen bleiben lokal auf dem Gerät. Es findet keine Analyse,
kein Tracking und keine Übertragung an Dritte darüber hinaus statt.

Eine **Zusammenfassung** schickt den Transkript-Text (nicht das Audio) über OpenRouter an
DeepSeek V4.1 Flash – nur auf ausdrücklichen Tipp, und nur an Anbieter, die laut OpenRouter weder
mit den Daten trainieren noch sie speichern.

Per „Zwischenspeichern" geparkte Sprachnachrichten liegen bis zur Transkription, höchstens aber
24 Stunden, unter `filesDir/pending/` – ebenfalls privat und vom Backup ausgenommen.

Für den Verlauf speichert die App Transkripte **und Kopien der Sprachnachrichten** im privaten
App-Verzeichnis (`filesDir/history/`), auf das andere Apps keinen Zugriff haben. Beides wird nach
der eingestellten Zeit automatisch gelöscht (Standard sieben Tage), spätestens aber wenn die
eingestellte Anzahl überschritten ist (Standard zehn); langes Drücken löscht einen einzelnen
Eintrag, „Verlauf löschen" in den Einstellungen räumt sofort alles weg. Vom Cloud-Backup und von der Geräteübertragung ist das
Verzeichnis ausgenommen. Beim Deinstallieren verschwindet es mit den übrigen App-Daten.

Ausführlicher, als Entwurf für den Play Store: [docs/datenschutz.md](docs/datenschutz.md).

## Google Play (in Vorbereitung)

Die Verteilung über Google Play ist vorbereitet, aber noch nicht umgesetzt. Checkliste, Technik,
Store-Texte und Hintergründe: [docs/play-store/](docs/play-store/README.md); die offenen Punkte stehen in cotrack.
