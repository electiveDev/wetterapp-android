# Engineering rules

- Read the relevant source before changing behavior.
- Keep the app pointed at the existing private Wetterapp backend; do not change backend files from this project.
- Use only values returned by a real provider/API. Never add production mock weather, synthetic probabilities, guessed frame times, or guessed raster paths.
- Keep observation, nowcast prediction, quality and uncertainty clearly separated in data and UI.
- Keep Open-Meteo model forecasts separate from the DWD 0–120-minute nowcast; show Best Match/provider, stale age and CC BY 4.0 attribution, and do not claim a specific model per hour unless the backend reports it.
- Keep backend access within the configured origin; do not put credentials or tokens in source, preferences, logs, or the APK.
- Preserve the explicit DWD and basemap attribution.
- Prefer the smallest change and the smallest meaningful test. Run `testDebugUnitTest` and `assembleDebug` for behavior/build changes.
- Keep app-screen refreshes in the foreground lifecycle. The requested home-screen widget may use network-constrained WorkManager refreshes while a widget is present, with no permanent service or background location polling. Do not add Android accounts, ads, or public backend endpoints.
- Do not edit the unrelated `D:\Codex\wetterblick-maicha` project.
