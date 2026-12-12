package com.example.data

import com.example.model.CoastalBuoyStation
import com.example.model.LiveBuoyReading
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class WeatherForecastResponse(
    val current: WeatherCurrent? = null,
)

data class WeatherCurrent(
    val time: String? = null,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @Json(name = "shortwave_radiation") val shortwaveRadiation: Double? = null,
    @Json(name = "temperature_2m") val temperature2m: Double? = null,
)

data class MarineForecastResponse(
    val current: MarineCurrent? = null,
)

data class MarineCurrent(
    val time: String? = null,
    @Json(name = "wave_height") val waveHeight: Double? = null,
    @Json(name = "wave_period") val wavePeriod: Double? = null,
    @Json(name = "sea_surface_temperature") val seaSurfaceTemperature: Double? = null,
)

interface OpenMeteoWeatherApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "wind_speed_10m,shortwave_radiation,temperature_2m",
        @Query("wind_speed_unit") windSpeedUnit: String = "ms",
    ): WeatherForecastResponse
}

interface OpenMeteoMarineApi {
    @GET("v1/marine")
    suspend fun getCurrentMarine(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "wave_height,wave_period,sea_surface_temperature",
    ): MarineForecastResponse
}

object CoastalStationsCatalog {
    val stations: List<CoastalBuoyStation> = listOf(
        CoastalBuoyStation(
            id = "kona",
            name = "Kailua-Kona, Hawaii",
            latitude = 19.64,
            longitude = -156.05,
            deepTempC = 4.8f,
            cliffHeadM = 290f,
            note = "Steep volcanic shelf • Prime 22°C OTEC ΔT",
        ),
        CoastalBuoyStation(
            id = "scripps",
            name = "La Jolla / SoCal Bight",
            latitude = 32.87,
            longitude = -117.30,
            deepTempC = 6.2f,
            cliffHeadM = 240f,
            note = "High water stress • Temperate Pacific swell",
        ),
        CoastalBuoyStation(
            id = "atacama",
            name = "Antofagasta, Chile",
            latitude = -23.65,
            longitude = -70.48,
            deepTempC = 5.4f,
            cliffHeadM = 460f,
            note = "Extreme coastal solar + 460 m cliff head",
        ),
        CoastalBuoyStation(
            id = "canarias",
            name = "Gran Canaria, Spain",
            latitude = 27.92,
            longitude = -15.32,
            deepTempC = 7.0f,
            cliffHeadM = 350f,
            note = "Atlantic trade winds • Desalination hub",
        ),
        CoastalBuoyStation(
            id = "monterey",
            name = "Monterey Canyon, CA",
            latitude = 36.80,
            longitude = -122.00,
            deepTempC = 4.6f,
            cliffHeadM = 260f,
            note = "Deep subsea canyon • Strong offshore wind",
        ),
    )
}

class MarineTelemetryService {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            },
        )
        .build()

    private val weatherApi: OpenMeteoWeatherApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoWeatherApi::class.java)

    private val marineApi: OpenMeteoMarineApi = Retrofit.Builder()
        .baseUrl("https://marine-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoMarineApi::class.java)

    suspend fun fetchLiveConditions(station: CoastalBuoyStation): Result<LiveBuoyReading> =
        try {
            coroutineScope {
                val weatherDeferred = async {
                    weatherApi.getCurrentWeather(station.latitude, station.longitude)
                }
                val marineDeferred = async {
                    marineApi.getCurrentMarine(station.latitude, station.longitude)
                }
                val weather = weatherDeferred.await().current
                val marine = marineDeferred.await().current

                val wind = (weather?.windSpeed10m ?: 7.5).toFloat().coerceIn(0f, 25f)
                val solar = (weather?.shortwaveRadiation ?: 0.0).toFloat().coerceIn(0f, 1000f)
                val airTemp = (weather?.temperature2m ?: 22.0).toFloat()
                val waveH = (marine?.waveHeight ?: 1.4).toFloat().coerceIn(0.3f, 5.5f)
                val wavePeriod = (marine?.wavePeriod ?: 8.0).toFloat().coerceIn(2f, 22f)

                val rawSst = marine?.seaSurfaceTemperature?.toFloat()
                val sstEstimated = rawSst == null
                val sst = (rawSst ?: (airTemp + 1.5f)).coerceIn(14f, 32f)

                Result.success(
                    LiveBuoyReading(
                        stationId = station.id,
                        stationName = station.name,
                        latitude = station.latitude,
                        longitude = station.longitude,
                        windSpeedMs = wind,
                        solarIrradianceWm2 = solar,
                        airTempC = airTemp,
                        waveHeightM = waveH,
                        wavePeriodSec = wavePeriod,
                        seaSurfaceTempC = sst,
                        deepTempC = station.deepTempC,
                        cliffHeadM = station.cliffHeadM,
                        sstEstimated = sstEstimated,
                        observedAtIso = marine?.time ?: weather?.time ?: "Live",
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
