# Architektur

```text
Compose screens
      │ state/events
      ▼
WeatherViewModel (StateFlow, lifecycle-scope)
      │
      ├── Retrofit WeatherApi ── /health
      │                        ├─ /radar/metadata
      │                        ├─ /nowcast/metadata
      │                        ├─ /nowcast/point?lat=&lon=
      │                        └─ /weather/forecast?lat=&lon=
      │
      └── SettingsStore (Android SharedPreferences)

Radar screen ── MapLibre Native ── DWD RADOLAN / Nowcast raster templates
                              └── OpenFreeMap basemap (HTTPS)

Glance widget ── WeatherWidgetSnapshotStore ── WorkManager ── /weather/forecast
```

## Zuständigkeiten

- `WeatherApi` beschreibt ausschließlich die bestätigten API-Aufrufe. Der nicht implementierte Sammelendpunkt `/api/v1/nowcast` wird nicht verwendet.
- Gson-Modelle halten DWD-Beobachtung, DWD-Nowcast und Open-Meteo-Modellvorhersage mit Zeitstempeln, Quelle, Qualität und Cache-Alter getrennt.
- `WeatherViewModel` lädt Radarmetadaten, Nowcast-Metadaten, den gewählten Punkt und die Modellvorhersage parallel. Fehler der Wettervorhersage bleiben von Radar und Nowcast getrennt.
- `SettingsStore` speichert Einstellungen lokal. Änderungen an Backend oder Standort lösen eine neue Datenabfrage aus.
- `widget` zeigt Open-Meteo-Bedingungen und drei Folgetage in einem responsiven Glance-Widget. Ein Netzwerk-Worker liest den Standort aus `SettingsStore`, speichert nur die dargestellten Wetterwerte und markiert einen alten Stand nach einem fehlgeschlagenen Abruf als veraltet.
- `WeatherMapView` hängt direkt an der Activity-Lifecycle. Kachel-URL, Zoomgrenzen, Größe und Frame-Auswahl stammen aus Backend-Metadaten. Der Renderer verwirft URLs, deren Ursprung nicht zum eingestellten Backend passt.
- Die Vorhersageoberfläche zeigt aktuelle Modellbedingungen, bis zu 48 Stundenwerte und bis zu sieben Tageswerte. Fehlende Felder bleiben leer; sie werden nicht aus benachbarten Werten abgeleitet.
- Stunden- und Tageszeiten werden anhand der vom Backend gelieferten IANA-Zeitzone dargestellt. Die lokale Tagesaggregation berücksichtigt Sommerzeit.
- Die Vorhersage wird als Open-Meteo Best Match gekennzeichnet. ICON-D2/ICON-EU können in Mitteleuropa je nach Abdeckung, Variable und Horizont verwendet werden; der Dienst gibt keine Modellidentität pro Zeitwert zurück. Niederschlagswahrscheinlichkeiten stammen aus Ensemble-Modellen.

## Aktualisierung und Fehler

Die App-Oberfläche aktualisiert sich nur im Vordergrund. Solange mindestens ein Widget vorhanden ist, plant WorkManager eine netzgebundene Aktualisierung ungefähr stündlich; zusätzlich wird nach einer Änderung von Standort oder Backend-Adresse eine Aktualisierung eingereiht. Android darf diese Arbeit aus Akku- und Systemgründen verzögern. Es gibt keinen permanenten Dienst und keine Hintergrund-Standortabfrage. Netzwerkaufrufe haben begrenzte Timeouts und aktivierte Verbindungswiederholung. Verbindungsfehler bleiben getrennt nach Radar, Nowcast und Modellvorhersage sichtbar. Veraltete Daten behalten ihren Cache-Status und ihr Datenalter; ein fehlgeschlagener Widget-Refresh lässt den letzten erfolgreichen Snapshot sichtbar.

## Quellen und Übertragung

RADOLAN- und Nowcast-Daten werden vom privaten Backend bezogen; die DWD-Attribution bleibt sichtbar. Das Backend fragt Open-Meteo für den gespeicherten Standort ab; die Open-Meteo-Attribution nach CC BY 4.0 wird in Vorhersage und Widget angezeigt. OpenFreeMap liefert den Kartenhintergrund. Daher werden beim Verschieben/Zoomen der Karte Kartenkachel-Anfragen über HTTPS an den Basiskartenanbieter gesendet. Backend-Wetterabfragen gehen an die konfigurierte Adresse im LAN/VPN.
