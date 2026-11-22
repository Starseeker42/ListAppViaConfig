# Grundgerüst mit REST-Anbindung

## Was diese Version umsetzt

- Startbildschirm mit Listenauswahl und zwei Buttons.
- Listenauswahl aus GET /api/tables/Lists statt SQLite.
- Navigation per Callback zu Liste anzeigen und Neue Liste erstellen.
- Listen-ID als Argument der Anzeigeroute.
- Zurück-Pfeil über die vorhandene Drawable-Ressource; Navigation Compose verwaltet auch System-Zurück.
- Ladeanzeige, leere Listen, Fehleranzeige und Erneut laden.
- ViewModel und SavedStateHandle für Auswahl und Wiederherstellung.
- Unterschiedliche maximale Inhaltsbreiten für Compact, Medium und Expanded.
- Datenbank- und netzwerkfreie Previews mit Beispieldaten.

ListCreateScreen und ListViewScreen bleiben absichtlich sichtbare Platzhalter für dein ursprüngliches Ziel, zunächst das Grundgerüst herzustellen. Es werden noch keine Spalten oder Datensätze geladen und keine POST-Anfragen ausgeführt.

## Starten

1. ZIP in einen neuen Ordner entpacken und BaseAppViaTable in Android Studio öffnen.
2. Gradle synchronisieren. Die vorhandenen AGP-, Gradle-, Kotlin-, SDK-, Compose- und Navigation-Versionen wurden übernommen. Die vom Projekt konfigurierte Gradle-JVM ist Java 25; Java-Quellkompatibilität ist weiterhin 11.
3. app/src/main/java/com/example/baseappviatable/data/ApiConfig.kt prüfen. Die Basisadresse ist aus deinen POST-Beispielen übernommen:

   ```kotlin
   const val BASE_URL = "http://192.168.2.128:5010"
   ```

4. Debug-Build auf einem Gerät oder Emulator starten, das den Server erreichen kann. Für die private Server-IP wird eine passende Netzwerkverbindung beziehungsweise Route benötigt.
5. Liste wählen und Liste öffnen drücken. Auf dem Folgebildschirm werden zunächst Listenname und Tabellenname angezeigt.

Das Projektarchiv enthält Quellcode und Build-Konfiguration, aber keine Build-Ausgaben, IDE-Caches oder maschinenspezifische local.properties. Android Studio setzt den SDK-Pfad bei Bedarf neu. Die Kotlin-Dateien liegen jetzt direkt unter dem zu ihrem Paket passenden Verzeichnis; der doppelte Unterordner baseappviatable wurde entfernt.

## Dateien und Verantwortlichkeiten

| Datei | Aufgabe |
| --- | --- |
| MainActivity.kt | Einstieg, Theme, Fenstergrößenklasse |
| BaseApp.kt | ViewModel mit Factory, lifecycle-gerechte StateFlow-Beobachtung, Inhaltsbreite |
| ListAppScreen.kt | Scaffold, TopBar, NavHost und Route listView/{listId} |
| ui/StartScreen.kt | Dropdown und Buttons aus übergebenem UI-Zustand |
| ui/ListCreateScreen.kt | Platzhalter für spätere Erstellungsmaske |
| ui/ListViewScreen.kt | Gewählte Liste und Platzhalter für Datentabelle |
| ui/ListAppUiState.kt | Listen, Listen-ID, Ladezustand, Fehlermeldung |
| ui/ListViewmodel.kt | Listen laden, Auswahl ändern, SavedStateHandle, REST-Factory |
| data/ApiConfig.kt | API-Basisadresse |
| data/ListRepository.kt | Schnittstelle; DemoListRepository für Previews |
| data/RestListRepository.kt | HTTP-GET mit Timeouts auf Dispatchers.IO und Verbindungsfreigabe |
| data/ListJsonParser.kt | Mapping und Prüfung der API-Listenantwort |

RestListRepository verwendet HttpURLConnection und Androids org.json, sodass keine zusätzliche Netzwerkbibliothek benötigt wird. Die Lifecycle-Abhängigkeiten lifecycle-runtime-compose, lifecycle-viewmodel-compose und lifecycle-viewmodel-ktx wurden mit deiner vorhandenen Lifecycle-Version 2.6.1 ergänzt.

Die API liefert:

```json
[{"id":1,"list":"Artikel","table":"KHKArtikel"}]
```

Die bestehende Datenklasse besitzt hingegen id, liste, tabelle. Der Parser ordnet diese ausdrücklich zu und meldet fehlende beziehungsweise null-Textfelder oder doppelte IDs als ungültige Antwort.

Für einen erneuten Ladevorgang wird der vorherige Coroutine-Job abgebrochen. HttpURLConnection arbeitet blockierend auf Dispatchers.IO; ein laufender Socket-Zugriff kann bis zum gesetzten Timeout weiterlaufen. Durch die Coroutine-Abbruchsemantik wird sein altes Ergebnis nicht mehr in den UI-Zustand übernommen.

## Manifest und HTTP

INTERNET ist ergänzt. Im Hauptmanifest verweist networkSecurityConfig auf eine Konfiguration, die standardmäßig Klartextverkehr verbietet. Der Debug-Build überschreibt diese Ressource und erlaubt HTTP ausschließlich für 192.168.2.128.

Wenn sich die Testserver-IP ändert, müssen sowohl ApiConfig.kt als auch app/src/debug/res/xml/network_security_config.xml angepasst werden. Release-Builds benötigen eine HTTPS-Adresse; die eingetragene HTTP-Testadresse ist dafür nicht freigegeben. Es werden keine Authentifizierungs-Header gesetzt, weil in den bereitgestellten Beispielen keine API-Authentifizierung angegeben ist.

## Einordnung deiner Endpunkte

| Endpunkt | Bedeutung / aktueller Stand |
| --- | --- |
| GET /api/tables | Verfügbare SQL-Tabellen; für die spätere Erstellungsmaske |
| GET /api/tables/{tableName}/columns | Spaltenmetadaten einer SQL-Tabelle; für die spätere Erstellungsmaske |
| GET /api/tables/Lists | Definierte Listen; in dieser Version angebunden |
| GET /api/tables/{listId}/ListFields | Laut deiner Klarstellung Spaltenkonfiguration der definierten Liste; noch nicht angebunden |
| GET /api/tables/{listId}/ListContent | Datensätze der definierten Liste; noch nicht angebunden |
| POST /api/tables/WriteLists | Listen speichern; noch nicht angebunden |
| POST /api/tables/WriteColumns | Konfigurierte Spalten speichern; noch nicht angebunden |

Für die nächsten Bildschirminhalte fehlt die echte JSON-Antwort von ListFields und eine Beispielantwort von ListContent. Das ursprünglich bei ListFields eingefügte Beispiel zeigt Datensätze und beschreibt daher nicht das bestätigte Konfigurationsformat. Bei ListContent ist keine Antwort angegeben.

Die bestehende, bislang ungenutzte ListFields-Datenklasse hat Eigenschaften feld und feldnummer. Deine POST-Namen sind dagegen spalte und spaltennummer. Sobald der tatsächliche GET-Vertrag vorliegt, wird dafür ein ausdrückliches Mapping ergänzt.

Für das spätere Speichern einer Liste mit mehreren Spalten sind außerdem die POST-Antworten wichtig: Die App muss die neue Listen-ID aus WriteLists erhalten, bevor WriteColumns aufgerufen werden kann. Dafür wird keine ID aus MAX(ID) clientseitig geschätzt.

## Was im vollständigen Upload aufgefallen ist

Der Upload enthielt weiterhin TableData-Aufrufe und unmittelbar ausgeführte navigate-Aufrufe. Deshalb wurden die zuvor erstellten Korrekturen in dieses vollständige Projekt übernommen.

- Callbacks passen nun zur jeweiligen Aktion: Erstellen ohne Argument, Öffnen mit Listen-ID.
- TableData und TableDataPreview wurden aus dem aktiven Quellcode entfernt.
- WindowStateUtils wurde entfernt, da die ursprünglichen Rail/Drawer-Enums keine sichtbare Navigation implementierten. Diese Version nutzt TopBar und Start-Buttons.
- Der NavHost wird nicht in einen weiteren vertikalen Scroll-Container eingebettet.
- Theme und vorhandene Titel-/Zurück-Ressourcen werden verwendet.
- Eine einzige ViewModel-Instanz wird in BaseApp erzeugt; die übrigen Bildschirme erhalten Zustand und Callbacks.

## Validierung

Quellstruktur, XML-Ressourcen, Manifest-Verweise, Versionskatalog-Aliase und ZIP-Integrität wurden statisch geprüft.

Acht JVM-Tests liegen unter app/src/test/java/com/example/baseappviatable/RestListRepositoryTest.kt. Sie prüfen das Mapping deiner Beispielantwort, ein leeres Array, null/fehlende Felder, doppelte IDs, GET-Route und Accept-Header, HTTP-Fehler, ungültiges JSON und Verbindungsfreigabe. Die Verbindung wird in diesen Tests simuliert; sie senden keine Anfrage an deine API. org.json:json:20240303 ist ausschließlich als testImplementation für JVM-Tests ergänzt.

Der Android-Buildversuch mit ./gradlew :app:compileDebugKotlin --no-daemon wurde beim Download von Gradle 9.6.0 durch Network is unreachable blockiert. Deshalb wurden weder Kotlin-Kompilierung noch JVM-Tests, Emulator, Gerätebetrieb, Previews oder Live-API hier erfolgreich ausgeführt. Auch die übernommenen Projektversionen konnten dadurch nicht per Gradle-Auflösung geprüft werden.

Bitte lokal ausführen:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Unter Windows:

```bat
gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Danach auf dem Gerät prüfen: Auswahl und Öffnen, beide Zurück-Möglichkeiten, Erstellen ohne Auswahl, Rotation, Netzwerkfehler mit Erneut laden und Previews ohne API-Verbindung.

## Offizielle Referenzen

- https://developer.android.com/develop/ui/compose/state
- https://developer.android.com/develop/ui/compose/state-hoisting
- https://developer.android.com/privacy-and-security/security-config
- https://developer.android.com/reference/java/net/HttpURLConnection
