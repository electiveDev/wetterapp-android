package de.wetterapp.mobile.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

interface WeatherApi {
    @GET("api/v1/health")
    suspend fun health(): HealthResponse

    @GET("api/v1/radar/metadata")
    suspend fun radarMetadata(): RadarMetadata

    @GET("api/v1/nowcast/metadata")
    suspend fun nowcastMetadata(): NowcastMetadata

    @GET("api/v1/nowcast/point")
    suspend fun nowcastPoint(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
    ): NowcastPointResponse

    @GET("api/v1/weather/forecast")
    suspend fun weatherForecast(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
    ): WeatherForecastResponse
}

object WeatherApiFactory {
    fun create(baseUrl: String): WeatherApi {
        val normalized = normalizeBackendUrl(baseUrl)
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApi::class.java)
    }
}

fun normalizeBackendUrl(value: String): String {
    val trimmed = value.trim()
    require(trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        "Die Backend-Adresse muss mit http:// oder https:// beginnen."
    }
    val uri = java.net.URI(trimmed)
    require(uri.host != null && uri.userInfo == null && uri.query == null && uri.fragment == null) {
        "Bitte eine gültige Backend-Adresse ohne Zugangsdaten eintragen."
    }
    return trimmed.trimEnd('/') + "/"
}
