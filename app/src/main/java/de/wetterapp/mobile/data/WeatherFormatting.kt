package de.wetterapp.mobile.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val localTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMANY)
private val localDateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM. · HH:mm", Locale.GERMANY)

fun formatLocalTime(utc: String?, zone: ZoneId = ZoneId.systemDefault()): String? =
    parseUtc(utc)?.let { localTimeFormatter.format(it.atZone(zone)) }

fun formatLocalDateTime(utc: String?, zone: ZoneId = ZoneId.systemDefault()): String? =
    parseUtc(utc)?.let { localDateTimeFormatter.format(it.atZone(zone)) }

fun rainWindowMessage(event: RainEvent?): String = when {
    event == null -> "Regenbeginn und -ende nicht verfügbar"
    event.status.equals("no_rain_expected", ignoreCase = true) -> "In den nächsten 2 Stunden kein Regen erwartet"
    event.startInMinutes != null && event.endInMinutes != null ->
        "Regenfenster voraussichtlich in ${event.startInMinutes}′ bis ${event.endInMinutes}′"
    event.startInMinutes != null -> "Regenbeginn voraussichtlich in ${event.startInMinutes}′"
    else -> event.status?.toGermanRainStatus() ?: "Regenfenster nicht verfügbar"
}

private fun String.toGermanRainStatus(): String = when (lowercase(Locale.ROOT)) {
    "rain_expected", "rain" -> "Regen erwartet"
    "rain_now", "raining" -> "Es regnet gerade"
    "uncertain" -> "Regenentwicklung unsicher"
    else -> "Regenfenster nicht verfügbar"
}

private fun parseUtc(value: String?): Instant? = value?.let { runCatching { Instant.parse(it) }.getOrNull() }

fun resolveTileTemplate(
    backendUrl: String,
    frameTileUrl: String?,
    endpointTemplate: String?,
    replacements: Map<String, String>,
): String? {
    return sequenceOf(frameTileUrl, endpointTemplate).filterNotNull().mapNotNull { raw ->
        val resolved = replacements.entries.fold(raw) { current, (placeholder, replacement) ->
            current.replace("{$placeholder}", replacement)
        }
        val remainingTokens = resolved.replace("{z}", "").replace("{x}", "").replace("{y}", "")
        if (!listOf("{z}", "{x}", "{y}").all(resolved::contains) || containsUnresolvedTilePlaceholder(remainingTokens)) {
            null
        } else {
            runCatching {
                val base = java.net.URI(normalizeBackendUrl(backendUrl))
                val protected = resolved
                    .replace("{z}", "WETTER_Z_TOKEN")
                    .replace("{x}", "WETTER_X_TOKEN")
                    .replace("{y}", "WETTER_Y_TOKEN")
                val uri = base.resolve(protected)
                require(uri.scheme == base.scheme && uri.host == base.host && effectivePort(uri) == effectivePort(base))
                uri.toString()
                    .replace("WETTER_Z_TOKEN", "{z}")
                    .replace("WETTER_X_TOKEN", "{x}")
                    .replace("WETTER_Y_TOKEN", "{y}")
            }.getOrNull()
        }
    }.firstOrNull()
}

private fun containsUnresolvedTilePlaceholder(value: String): Boolean {
    var openBrace = value.indexOf('{')
    while (openBrace >= 0) {
        val closeBrace = value.indexOf('}', openBrace + 1)
        if (closeBrace > openBrace + 1) return true
        openBrace = value.indexOf('{', openBrace + 1)
    }
    return false
}

private fun effectivePort(uri: java.net.URI): Int = when {
    uri.port >= 0 -> uri.port
    uri.scheme == "https" -> 443
    else -> 80
}
