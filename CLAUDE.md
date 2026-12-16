# Audio-Transkript

Android-App (Kotlin, Jetpack Compose). Nimmt eine geteilte Sprachnachricht per
`ACTION_SEND` entgegen, schickt sie an einen Transkriptionsdienst und zeigt den
Text an, mit paralleler Wiedergabe über eine fest verankerte Player-Leiste.
Details zu Funktionen, Bildschirmaufbau und Datenschutz stehen in der README —
diese Datei ergänzt nur, was für die Arbeit am Repo selbst wichtig ist.

## Transkriptions-Provider

Es gibt genau einen: **OpenRouter** (`OpenRouterClient.kt`, `microsoft/mai-transcribe-2.5`).
Der Request verlangt `provider.zdr` und `data_collection: deny` und wiederholt ohne zulässigen
Endpunkt **nicht** ohne diese Vorgaben (Test in `OpenRouterClientTest`); striktes ZDR hängt
zusätzlich an den Kontoeinstellungen (`docs/anleitung-api-keys.md`).
`WizperClient.kt` kümmert sich um Stapel, Fehlermeldungen und Abbruch. Die früheren Fallbacks
Groq und Soniox sind im Dezember 2026 bewusst ausgebaut worden (MAI-Transcribe lief zuverlässig,
eine Datenschutzerklärung mit einem Anbieter ist einfacher); `Settings.dropObsoleteKeys` löscht
deren noch gespeicherte Keys. Nicht ohne Rücksprache wieder einbauen.

Ein `CancellationException` (Nutzer bricht ab) wird in `WizperClient.transcribe()`
bewusst nicht als Transkriptionsfehler behandelt, sondern durchgereicht — siehe den
Kommentar dort, falls das mal wieder auffällt.

## Verlauf (Persistenz)

`TranscriptHistory.kt` hält die letzten Transkriptionen in `filesDir/history/` – wie viele und
wie lange, steht in `HistoryLimits` (Einstellungen, Standard 10 / 7 Tage). Die Grenzen liest die
History über ein Lambda bei jedem Zugriff; der Einstellungsbildschirm speichert sie erst beim
Verlassen, damit `countDroppedBy` vorher warnen kann, statt dass schon das Durchklicken löscht. Das Audio muss **kopiert** werden: die `content://`-URI aus
einem `ACTION_SEND` trägt nur eine befristete, nicht persistierbare Lese-
berechtigung — ein `takePersistableUriPermission` gibt es dafür nicht. Deshalb
reicht `WizperClient` den bereits gelesenen `AudioPayload` an den Aufrufer durch,
statt die Datei für die Kopie ein zweites Mal zu lesen.

`MainActivity` läuft mit `launchMode="singleTask"`, damit die App eine eigene
Karte in den „letzten Apps" bekommt statt im Task der teilenden App zu landen —
zweite geteilte Nachrichten kommen dadurch über `onNewIntent` herein und müssen
dort verarbeitet werden. Dabei wird nicht die URI allein in den State gelegt,
sondern zusammen mit einem hochzählenden `deliveryId`: Compose-State vergleicht
über `equals`, und dieselbe Nachricht zweimal geteilt sähe sonst wie „keine
Änderung" aus und würde still ignoriert. Der Verlauf ist in `backup_rules.xml` /
`data_extraction_rules.xml` vom Cloud-Backup ausgenommen.

## Einstellungen

`SettingsScreen.kt` ist keine eigene Activity, sondern wird in `AppScreen` per `settingsOpen`
anstelle des Hauptbildschirms gezeichnet (per frühem `return`, `BackHandler` zum Schließen). So
bleiben Player, laufende Transkription und Zustand des Hauptbildschirms einfach in `AppScreen`
liegen; der `scrollState` ist dafür nach oben gezogen. Keys und Sprache speichern beim Tippen.
Beim Schließen liest `closeSettings` die Keys getrimmt zurück und wendet neue Verlaufs-Grenzen an;
fällt dabei (oder durch Löschen per langem Druck) der Eintrag weg, der gerade zu sehen ist, räumt
`dropIfGone` den Bildschirm – dessen Audio-Kopie ist dann gelöscht.

## Stapel: „Zwischenspeichern" / „Transkript starten"

Im Teilen-Dialog gibt es zwei Ziele: der `SEND`-Filter von `MainActivity` (Label
„Transkript starten" am `intent-filter`) und `QueueShareActivity` („Zwischenspeichern").
Letztere ist unsichtbar, hat `taskAffinity=""` (sonst holt ihr `finish()` den Hauptbildschirm
nach vorne statt zum Chat zurückzukehren) und kopiert das Audio **vor** `finish()` nach
`filesDir/pending/` — die URI-Berechtigung stirbt mit der Activity. `MainActivity.deliver`
holt die Warteschlange per `PendingQueue.takeAll()` vor die geteilte Nachricht, und zwar
**nur einmal pro Share**: bei Neuerstellung (Drehen) kommt der Stapel aus dem
`savedInstanceState` zurück, und `AppScreen` merkt sich per `rememberSaveable`, welchen
Share (`deliveryId`) es schon verarbeitet hat — ein zweites `takeAll()` würde den laufenden
Stapel löschen. `readBatch` begrenzt einen Stapel auf `MAX_BATCH_BYTES` (50 MB);
`WizperClient.transcribeAll` macht einen Request pro Nachricht, `MessagePlayerController`
spielt die Dateien als eine durchgehende Zeitleiste. Ein Stapel ist im Verlauf ein Eintrag
(`audioFileNames`/`segments`); alte Einträge mit einzelnem `audio`-Feld werden weiter gelesen.
Ideen für später stehen in cotrack (Projekt `AT`).

## Wiedergabe-Benachrichtigung

`PlaybackNotifier` (Media-Session + `MediaStyle`) hängt über `onChange` am
`MessagePlayerController` und lebt so lange wie dieser (`rememberMessagePlayer`). `PlaybackService`
spielt selbst nichts ab, er hält nur die Benachrichtigung im Vordergrund – und nur **während** der
Wiedergabe; bei Pause `STOP_FOREGROUND_DETACH`, damit sie wegwischbar wird. Ab Android 12 darf eine
App im Hintergrund keinen Vordergrunddienst starten (z. B. Weiterspielen nach einem Anruf):
`PlaybackService.start` fängt das ab, dann wird die Benachrichtigung normal gepostet und die
Wiedergabe läuft trotzdem. Die Tasten kommen ab Android 13 aus den Custom Actions der Session
(Reihenfolge = Platz), davor aus den Notification-Actions; beide landen in `PlaybackNotifier.handle`.
Die Notification-Actions gehen an den **Manifest**-Receiver `PlaybackActionReceiver`, nicht an einen
dynamisch registrierten: eine pausierte Benachrichtigung kann den Prozess überleben, und ohne Player
dahinter nimmt der Receiver sie dann weg (ebenso jeder neue `PlaybackNotifier` beim Start).
Robolectric leitet Befehle eines `MediaControllerCompat` nicht an die Session weiter, deshalb testet
`PlaybackNotifierTest` die Tasten über die Broadcasts.

## Zusammenfassung

`SummaryClient.kt` fasst ein Transkript über OpenRouter (`/chat/completions`) mit
`deepseek/deepseek-v4.1-flash-1214` zusammen (seit 16.12.2026 nach synthetischem ZDR-Vergleich, README) – ursprünglich gewählt über die Benchmark-Heaven-API
(`https://benchmarkheaven.com/api/dataset`, Doku im GitHub-Repo `fstandhartinger/model-market-comparison`,
`API.md`), falls das Modell mal neu bewertet werden soll. Nur auf Tipp, nie automatisch; ab
`SUGGEST_FROM_MS` (2 min, Dauer vom `MessagePlayerController`) wird sie als Karte angeboten – schon
während der Transkription; ein Tipp dort setzt `summaryRequested`, und `startTranscription` startet
die Zusammenfassung nach Erfolg selbst. Der Request erzwingt `data_collection: deny` + `zdr: true`,
schaltet Reasoning ab und streamt (SSE; `onPartial` füllt `summaryDraft`, JSON-Antworten – Fehler,
oder ein Anbieter ohne Streaming – werden am Stück gelesen). Warum so: Messung mit
`.github/scripts/summary_latency.py` (Workflow „Zusammenfassung – Latenz- und Qualitätsvergleich",
nur von Hand), vor Änderungen an Modell/Routing/Reasoning erneut laufen lassen. Das Ergebnis landet per
`TranscriptHistory.setSummary` im Verlaufseintrag; `add()` für dieselbe Nachricht verwirft es.

## Build & Test

```bash
./gradlew assembleDebug     # Debug-APK
./gradlew assembleRelease   # Release-APK (Signierung s. u.)
./gradlew test              # Unit-Tests, offline, kein echter API-Key nötig
./gradlew testDebugUnitTest --tests '*ScreenshotTest*'   # UI-Screenshots via Robolectric
```

Beide API-Clients (OpenRouter, Summary) haben `internal var baseUrl`, damit Tests sie gegen einen
`MockWebServer` umbiegen können, statt echte Keys zu brauchen.

Das Android SDK ist in einer frischen Cloud-Session nicht vorinstalliert und
muss vor dem ersten Build geladen werden (Setup-Script in der Cloud-Umgebung
einrichten, um das künftig zu vermeiden — siehe unten).

## Release-Signierung

`app/build.gradle.kts` liest die Signing-Config aus `keystore.properties`
(lokal, nicht committet) oder aus `KEYSTORE_*`-Umgebungsvariablen (CI). Fehlen
beide, fällt der Build **mit Warnung** auf den Debug-Key zurück — so ein APK
lässt sich nicht über eine bestehende Installation aktualisieren, ist also
niemals zum Verteilen gedacht.

`versionCode`/`versionName` kommen aus `VERSION_CODE`/`VERSION_NAME`; lokal
ohne diese Variablen baut Gradle als `1` / `1.0-dev`.

**Erwarteter Release-Signatur-Fingerabdruck** (SHA-256, verifiziert am APK von
Release v1.0.1):

```
E3:D1:59:C1:A7:E1:66:45:DD:D8:5F:04:1A:BB:F8:EB:2D:AA:CD:82:B9:55:54:86:73:B5:E1:22:5E:CC:11:F1
```

Weicht der Fingerabdruck eines Release-APKs hiervon ab, wurde es nicht mit dem
richtigen Keystore signiert — dann Repository-Secrets (`KEYSTORE_BASE64` u. a.)
prüfen, bevor irgendwer das APK installiert. Ausführliche Anleitung inkl.
Keystore-Erzeugung (auch ohne Rechner, über Termux) steht in der README unter
„Release-Signierung einrichten".

## Automatische Pruefungen

`.github/workflows/tests.yml` laeuft bei **jedem Pull Request** (und von Hand
ueber „Run workflow") und fuehrt `./gradlew test assembleDebug` aus — Unit-Tests
inklusive der Robolectric-Screenshot-Tests, plus Debug-Build fuer Manifest- und
Ressourcen-Fehler. Kein Keystore, kein Release; das bleibt `release.yml`
vorbehalten, das **keine** Tests ausfuehrt. Ein Fehler laesst den PR rot werden,
die Testberichte haengen dann als Artefakt am Lauf.

## Releases

`.github/workflows/release.yml` baut bei jedem Push auf `main` automatisch ein
signiertes APK und veröffentlicht es als GitHub Release (`v1.0.<Lauf-Nummer>`,
Release-Notes automatisch generiert). Ein `paths-ignore` überspringt den Build,
wenn ein Push ausschließlich Markdown-Dateien, `.claude/**` oder `.github/**`
ändert — reine Doku-/Tooling-Commits erzeugen so kein Leerlauf-Release. Manuell
geht der Workflow weiterhin über „Run workflow".

Der `/release-check`-Skill (siehe `.claude/skills/release-check/`) prüft ein
fertiges Release: Signatur kryptografisch verifiziert (nicht nur ausgelesen),
Fingerabdruck-Abgleich gegen den oben hinterlegten Wert, sowie versionCode
(nicht nur versionName) gegen das vorherige Release. Er prüft **nicht**, ob
die konfigurierten Transkriptions-Provider erreichbar sind — das wurde hier
ursprünglich fälschlich behauptet und war nie Teil des Skills.

## Google Play (in Vorbereitung)

Unterlagen unter `docs/play-store/`, offene Punkte in cotrack (Projekt `AT`). Für den Code wichtig: `targetSdk` 36 ist
Play-Pflicht (AGP 8.5.2 baut es nur mit `android.suppressUnsupportedCompileSdk`; Robolectric
läuft per `robolectric.properties` auf API 35). `release.yml` baut neben dem APK ein AAB aus
**demselben Lauf** (gleicher versionCode = `run_number`, Workflow daher nie umbenennen) und
hängt es als Artefakt an. Play soll mit dem **hochgeladenen Release-Key** signieren, damit Play-
und GitHub-Installationen einander aktualisieren. Das AAB selbst signiert optional ein Upload-Key
(`UPLOAD_*`-Secrets). Links zu Anleitung und Datenschutzerklärung in der App: `HelpLinks.kt`.

## Cloud-Umgebung beschleunigen (optional)

`.github/scripts/cloud-setup.sh` installiert das Android SDK nach `/opt/android-sdk` (~20 s statt
~7 min Handarbeit). Wirkt nur, wenn sein Inhalt in der Cloud-Umgebung als Setup-Script eingetragen
ist (claude.ai/code → Umgebung → Bearbeiten → „Setup script“) – das geht nur über die Oberfläche,
nicht aus einer Session heraus. Ist `ANDROID_HOME` in der Shell trotzdem leer:
`echo sdk.dir=/opt/android-sdk > local.properties`. Maven Central antwortet in Cloud-Sessions
gelegentlich mit 429; dann `./gradlew` einfach erneut starten, bereits Geladenes bleibt im Cache.
