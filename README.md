# Wetterapp Android

Native, werbefreie Android-App für das private Wetterapp-Backend. Die Oberfläche ist auf Deutsch und unterstützt Hell-, Dunkel- und Systemdarstellung.

## Funktionen

- Übersicht mit standortbezogener Niederschlagsmessung, Regenfenster und gemessener Nowcast-Zeitreihe.
- MapLibre-Regenradar mit DWD-RADOLAN-Frames, Nowcast-Karten bis +120 Minuten, Zeitregler und Wiedergabe.
- Standort per Kartentipp, manueller Koordinate oder optionaler letzter Geräteposition.
- Einstellungen für Backend-Adresse, Aktualisierung im Vordergrund und Radar-Deckkraft.
- Aktuelle Bedingungen, 48-Stunden-Stundenübersicht und Sieben-Tage-Tagesvorhersage aus Open-Meteo Best Match.
- Startbildschirm-Widget mit aktuellen Bedingungen und den nächsten drei Tagen.

Alle Wetterwerte und Frame-Zeitpunkte stammen aus echten Backend- oder Provider-Antworten. Fehlen Werte, bleiben sie leer; die App zeigt keine simulierten Niederschläge oder Wahrscheinlichkeiten. Der DWD-Nowcast für 0–120 Minuten und die stündliche Open-Meteo-Modellvorhersage bleiben getrennte Datenprodukte.
Beim ersten Start ist kein Standort voreingestellt; die Punktprognose beginnt erst nach einer manuellen Auswahl oder einer ausdrücklich angefragten Standortfreigabe.

## Voraussetzungen

- JDK 17 oder neuer (der Build wurde mit Temurin 21 geprüft).
- Android SDK mit Platform 37 und Build Tools 36.0.0.
- Windows PowerShell: `ANDROID_HOME` auf das SDK setzen.

Gradle Wrapper und Android-Abhängigkeiten werden beim ersten Build aus den offiziellen Maven-/Gradle-Repositories geladen. Das Android-Projekt und APK liegen auf dem Windows-Entwicklungsrechner; auf dem Backend-LXC werden keine Android-Werkzeuge installiert.

## Build und Tests

```powershell
./gradlew.bat testDebugUnitTest assembleDebug
```

Instrumentierungstests auf einem angeschlossenen Gerät:

```powershell
./gradlew.bat connectedDebugAndroidTest
```

Installierbare Debug-APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Auf einem angeschlossenen Android-Gerät installieren:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Verbindung zum Backend

Standardadresse: `http://192.168.2.127:8000`. Das Backend ist nur über das eigene LAN oder VPN erreichbar; das Android-Gerät muss sich ebenfalls in diesem Netz befinden. Die Adresse lässt sich in der App ändern. Die App legt keine Zugangsdaten ab und verwendet keine öffentliche Backend-Domain.

Das Backend ruft Open-Meteo serverseitig ab und liefert Provider-, Best-Match-, Cache- und Attributionsmetadaten. Das Smartphone kontaktiert Open-Meteo nicht direkt. Der im Backend ausgewählte Standort wird an Open-Meteo weitergereicht. Open-Meteo-Daten erfordern CC BY 4.0 Attribution; der kostenlose API-Zugang ist auf nicht-kommerzielle Nutzung ohne Abonnement/Werbung beschränkt.

Die Basiskarte wird von OpenFreeMap über HTTPS geladen. Bei der Nutzung der Kartenansicht gehen daher Kartenausschnitt-Anfragen an den Basiskartenanbieter. RADOLAN, Nowcast und Gesundheitsprüfung werden direkt vom konfigurierten Backend geladen. Quellenangaben für DWD und Basiskarte bleiben in der Karte sichtbar.

## Startbildschirm-Widget

Das Jetpack-Glance-Widget verwendet den in der App gespeicherten Standort und ruft die vorhandene Forecast-API ab. Es speichert dafür nur die angezeigten Wetterwerte lokal, keine Standortkoordinaten. Ein netzgebundener WorkManager-Job aktualisiert das Widget ungefähr stündlich und nach einer Änderung von Standort oder Backend-Adresse; Android kann die Ausführung aus Akku- und Systemgründen verzögern. Bei Fehlern bleibt der letzte erfolgreiche Stand sichtbar und wird als veraltet markiert. Es gibt keinen permanenten Dienst und keine Standortabfrage im Hintergrund. Das Widget wird über den Widget-Picker des Launchers zum Startbildschirm hinzugefügt.

## Versionshinweis

Das Projekt verwendet Gradle Kotlin DSL, Jetpack Compose/Material 3, Retrofit, Coroutines/StateFlow und MapLibre Native Android. Die konkreten Versionen stehen zentral in `gradle/libs.versions.toml`.
