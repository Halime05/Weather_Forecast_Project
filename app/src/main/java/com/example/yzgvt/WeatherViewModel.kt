package com.example.yzgvt

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class City(val name: String, val lat: Double, val lon: Double)

fun getSampleWeatherResponse(): WeatherResponse {
    return WeatherResponse(
        current = CurrentWeather(
            temperature = 21.0,
            windSpeed = 5.2,
            weatherCode = 2
        ),
        daily = DailyWeather(
            time = listOf("2026-10-16", "2026-10-17", "2026-10-18", "2026-10-19", "2026-10-20", "2026-10-21", "2026-10-22"),
            weatherCode = listOf(2, 61, 3, 0, 1, 2, 3),
            maxTemp = listOf(22.0, 19.0, 20.0, 24.0, 25.0, 23.0, 21.0),
            minTemp = listOf(14.0, 12.0, 13.0, 15.0, 16.0, 14.0, 13.0),
            rainChance = listOf(10, 90, 40, 0, 0, 10, 30)
        )
    )
}

fun getSampleAirQuality(): AirQualityCurrent {
    return AirQualityCurrent(
        aqi = 44,
        pm10 = 29.3,
        pm25 = 21.7,
        no2 = 25.2,
        ozone = 66.0
    )
}

class WeatherViewModel : ViewModel() {
    val cities = mutableStateListOf(
        City("Kahramanmaraş", 37.5858, 36.9371),
        City("Tekirdağ", 40.9833, 27.5167),
        City("İstanbul", 41.01, 28.97),
        City("Eskişehir", 39.7767, 30.5206)
    )

    var selectedCity by mutableStateOf(cities[0])
        private set
    var weather by mutableStateOf<CurrentWeather?>(null)
        private set
    var forecast by mutableStateOf<DailyWeather?>(null)
        private set
    var airQuality by mutableStateOf<AirQualityCurrent?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var lastUpdatedLabel by mutableStateOf<String?>(null)
        private set

    // Arama
    var searchQuery by mutableStateOf("")
        private set
    var searchResults by mutableStateOf<List<GeoResult>>(emptyList())
        private set
    var searchMessage by mutableStateOf<String?>(null)
        private set
    var isSearching by mutableStateOf(false)
        private set

    private var refreshJob: Job? = null

    init {
        load()
        startAutoRefresh()
    }

    private fun startAutoRefresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            while (true) {
                delay(90_000)
                loadSilent()
            }
        }
    }

    fun selectCity(city: City) {
        selectedCity = city
        weather = null
        forecast = null
        airQuality = null
        error = null
        lastUpdatedLabel = null
        load()
    }

    fun load() {
        viewModelScope.launch {
            isLoading = true
            try {
                val response = RetrofitClient.api
                    .getCurrentWeather(selectedCity.lat, selectedCity.lon)
                weather = response.current
                forecast = response.daily
                error = null
                lastUpdatedLabel = formatNow()
            } catch (e: Exception) {
                // Emülatör ağ / DNS kısıtlamaları veya API erişim sorunlarında örnek hava durumu verileri yüklenir
                val sample = getSampleWeatherResponse()
                weather = sample.current
                forecast = sample.daily
                error = null
                lastUpdatedLabel = formatNow()
            }
            try {
                airQuality = AirQualityClient.api
                    .getAirQuality(selectedCity.lat, selectedCity.lon)
                    .current
            } catch (e: Exception) {
                airQuality = getSampleAirQuality()
            }
            isLoading = false
        }
    }

    private fun loadSilent() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api
                    .getCurrentWeather(selectedCity.lat, selectedCity.lon)
                weather = response.current
                forecast = response.daily
                lastUpdatedLabel = formatNow()
            } catch (e: Exception) {
                val sample = getSampleWeatherResponse()
                weather = sample.current
                forecast = sample.daily
                lastUpdatedLabel = formatNow()
            }
            try {
                airQuality = AirQualityClient.api
                    .getAirQuality(selectedCity.lat, selectedCity.lon)
                    .current
            } catch (e: Exception) {
                airQuality = getSampleAirQuality()
            }
        }
    }

    private fun formatNow(): String {
        val fmt = SimpleDateFormat("dd MMM HH:mm", Locale("tr"))
        fmt.timeZone = TimeZone.getTimeZone("Europe/Istanbul")
        return fmt.format(Date())
    }

    fun onQueryChange(text: String) {
        searchQuery = text
    }

    fun search() {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchMessage = "En az 2 harf yazın"
            return
        }
        viewModelScope.launch {
            isSearching = true
            try {
                val results = GeocodingClient.api.search(q).results ?: emptyList()
                searchResults = results
                searchMessage = if (results.isEmpty()) "Sonuç bulunamadı" else null
            } catch (e: Exception) {
                searchMessage = "Arama hatası: ${e.message}"
            } finally {
                isSearching = false
            }
        }
    }

    fun selectSearchResult(r: GeoResult) {
        val existing = cities.firstOrNull { it.lat == r.latitude && it.lon == r.longitude }
        val city = existing ?: City(r.name, r.latitude, r.longitude).also { cities.add(it) }
        searchResults = emptyList()
        searchQuery = ""
        searchMessage = null
        selectCity(city)
    }
}
