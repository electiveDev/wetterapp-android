# Roadmap

## Phase 6 – erster nativer Client

- [x] Compose-App, Navigation, Hell-/Dunkelmodus und Einstellungen.
- [x] Radar-Metadaten, Nowcast-Karten und Punktprognose an das echte Backend anbinden.
- [x] Keine erfundenen Temperatur-, Regen- oder Wahrscheinlichkeitswerte.
- [x] Tests für Koordinaten, API-Modelltrennung und Tile-URL-Auflösung.
- [x] Open-Meteo aktuelle Bedingungen, Stunden- und Tagesvorhersage mit Best-Match-, Cache- und Lizenzmetadaten.
- [x] Vorhersageoberfläche mit getrennten DWD-Nowcast- und Modellprognoseansichten.
- [ ] Installation und Laufzeitprüfung der Forecast-Ansicht auf einem echten Android-Gerät im LAN/VPN.

## Danach

1. Auf einem Gerät im eigenen VPN Karte, Taps, Attribution und lokale API-Verbindung prüfen.
2. Mit repräsentativen, backendseitig erzeugten RADOLAN-Kacheln Farblegende und Animationsgeschwindigkeit abstimmen.
3. Forecast-Qualität anhand echter Beobachtungen auswerten; keine Genauigkeitsversprechen aus Einzelabrufen ableiten.
4. Installationspaket für Release-Signierung vorbereiten, sobald Signierschlüssel und Verteilungsweg festgelegt sind.
