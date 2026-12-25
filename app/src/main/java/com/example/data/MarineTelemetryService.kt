package com.example.data

import com.example.BuildConfig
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
            deepTempC = 5.0f,
            cliffHeadM = 290f,
            note = "3.2 km steep volcanic shelf • 21.5°C modeled OTEC ΔT",
            shelfProfile = "Steep volcanic slope (3.2 km offshore to 800 m depth)",
            refreshCadenceLabel = "15-min weather / 60-min marine API",
        ),
        CoastalBuoyStation(
            id = "scripps",
            name = "La Jolla / SoCal Bight",
            latitude = 32.87,
            longitude = -117.30,
            deepTempC = 6.2f,
            cliffHeadM = 240f,
            note = "18.0 km continental shelf • 13.5°C ΔT (OTEC excluded)",
            shelfProfile = "Broad shelf / canyon (~18.0 km to 800 m depth)",
            refreshCadenceLabel = "15-min weather / 60-min marine API",
        ),
        CoastalBuoyStation(
            id = "atacama",
            name = "Antofagasta, Chile",
            latitude = -23.65,
            longitude = -70.48,
            deepTempC = 5.4f,
            cliffHeadM = 460f,
            note = "9.5 km Humboldt trench • High solar + 460 m head",
            shelfProfile = "9.5 km shelf drop to 800 m cold water",
            refreshCadenceLabel = "15-min weather / 60-min marine API",
        ),
        CoastalBuoyStation(
            id = "canarias",
            name = "Gran Canaria, Spain",
            latitude = 27.92,
            longitude = -15.32,
            deepTempC = 7.0f,
            cliffHeadM = 350f,
            note = "4.8 km volcanic insular shelf • Atlantic trade winds",
            shelfProfile = "Insular slope (4.8 km to 800 m depth)",
            refreshCadenceLabel = "15-min weather / 60-min marine API",
        ),
        CoastalBuoyStation(
            id = "monterey",
            name = "Monterey Canyon, CA",
            latitude = 36.80,
            longitude = -122.00,
            deepTempC = 4.6f,
            cliffHeadM = 260f,
            note = "Subsea canyon cold water • Strong offshore wind",
            shelfProfile = "Submarine canyon head (3.5 km to 800 m)",
            refreshCadenceLabel = "15-min weather / 60-min marine API",
        ),
    )
}

/** Where the weather feed connects. Open-Meteo's free servers are for non-commercial use only. */
internal data class OpenMeteoConfig(val apiKey: String, val isDebugBuild: Boolean) {
    private val hasKey = apiKey.isNotBlank()

    /** Release builds need a paid key; without one the app hides the live feed. */
    val isAvailable = hasKey || isDebugBuild
    val weatherBaseUrl = if (hasKey) "https://customer-api.open-meteo.com/" else "https://api.open-meteo.com/"
    val marineBaseUrl =
        if (hasKey) "https://customer-marine-api.open-meteo.com/" else "https://marine-api.open-meteo.com/"
}

class MarineTelemetryService {

    companion object {
        // "unset" is the placeholder in .env.example; the secrets plugin can't write an empty value.
        private val config = OpenMeteoConfig(
            apiKey = BuildConfig.OPEN_METEO_API_KEY.takeUnless { it == "unset" }.orEmpty(),
            isDebugBuild = BuildConfig.DEBUG,
        )
        val isAvailable: Boolean get() = config.isAvailable
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        // Logged before the key is added, so the key never reaches the device log.
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BASIC
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            },
        )
        .addInterceptor { chain ->
            val request = chain.request()
            if (config.apiKey.isBlank()) {
                chain.proceed(request)
            } else {
                val url = request.url.newBuilder().addQueryParameter("apikey", config.apiKey).build()
                chain.proceed(request.newBuilder().url(url).build())
            }
        }
        .build()

    private val weatherApi: OpenMeteoWeatherApi = Retrofit.Builder()
        .baseUrl(config.weatherBaseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoWeatherApi::class.java)

    private val marineApi: OpenMeteoMarineApi = Retrofit.Builder()
        .baseUrl(config.marineBaseUrl)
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

                // A missing value is an error. Filling it with a default would show an invented number
                // as live data, including in the PDF dossier.
                val wind = weather?.windSpeed10m.orMissing("wind speed").coerceIn(0f, 25f)
                val solar = weather?.shortwaveRadiation.orMissing("sunlight").coerceIn(0f, 1000f)
                val airTemp = weather?.temperature2m.orMissing("air temperature")
                val waveH = marine?.waveHeight.orMissing("wave height").coerceIn(0.3f, 5.5f)
                val wavePeriod = marine?.wavePeriod.orMissing("wave period").coerceIn(2f, 22f)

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
                        observedAtIso = marine?.time ?: weather?.time ?: "Unknown",
                        dataProvider = "Open-Meteo Weather & Marine API",
                        refreshCadenceLabel = station.refreshCadenceLabel,
                        fetchedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    private fun Double?.orMissing(name: String): Float =
        this?.toFloat() ?: throw IllegalStateException("The feed has no $name for this site right now.")
}
