# Android-Entwicklung

## Lokales Setup

1. JDK 17+ installieren.
2. Android SDK Platform 37 und Build Tools 36 installieren.
3. `ANDROID_HOME` auf das SDK-Verzeichnis setzen.
4. Im Projektordner `./gradlew.bat testDebugUnitTest assembleDebug` ausführen.

Der Build verwendet Temurin 21, Android Platform 37 und Gradle Wrapper 9.5.0. `AGP 9.3.1` und `Kotlin 2.4.21` werden über den Version Catalog bezogen. Der externe Kotlin-Gradle-Plugin-Pfad ist in `gradle.properties` eingeschaltet, weil Compose Compiler Plugin und Kotlin-Plugin zusammen verwendet werden. Prüfe beim Versionswechsel die jeweilige AGP-, Gradle-, Kotlin- und Compose-Kompatibilitätsmatrix.

## Projektstruktur

- `app/src/main/java/de/wetterapp/mobile/data`: API, Datenmodelle, lokale Einstellungen und Zeit-/Kachelpfadlogik.
- `app/src/main/java/de/wetterapp/mobile/ui`: Übersicht, Radarkarte, Einstellungen und Theme.
- `WeatherViewModel.kt`: Bildschirmzustand und lifecycle-gebundene Ladeaktionen.
- `app/src/test`: reine JVM-Tests für API-Modelle, Koordinaten, Zeit- und Kachelpfadlogik.

## Debug-Installation

Die Debug-APK wird unter `app/build/outputs/apk/debug/app-debug.apk` erstellt. Ein privates Backend ist aus einem Emulator nur erreichbar, wenn dessen Netzwerkroute ins LAN/VPN führt. Bei Nutzung des Android-Emulators kann die Host-IP oder VPN-Konfiguration abweichen; die Adresse lässt sich in den App-Einstellungen ändern.

## Netzwerk und Datenschutz

- HTTP ist für die private Backend-Adresse erlaubt; keine Router-Portfreigabe oder öffentliche Backend-Domain ist nötig.
- Backend-Adresse, Standort, Theme, Radar-Deckkraft und Intervall werden nur lokal mit Android SharedPreferences gespeichert.
- Der Standort ist zunächst leer und wird nur bei manuellem Aufruf der Standortfunktion oder beim Antippen der Karte verwendet. Es gibt keinen Standort- oder Aktualisierungsdienst im Hintergrund.
- Basiskartenkacheln werden über OpenFreeMap/MapLibre geladen. Die Kartenanbieter erhalten die für Kacheln nötigen Kartenausschnitt-Anfragen.
- Es werden keine Konten, Werbung, API-Schlüssel oder Zugangsdaten benötigt.

## Versionspflege

Versionen zentral in `gradle/libs.versions.toml` aktualisieren. Nach einem Upgrade zuerst `testDebugUnitTest`, dann `assembleDebug` ausführen. Neue Wetterwerte dürfen erst angezeigt werden, wenn ein echter Backend-Endpunkt und ein dokumentiertes Modell existieren.
