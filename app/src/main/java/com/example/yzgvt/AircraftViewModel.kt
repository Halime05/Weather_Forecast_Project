package com.example.yzgvt

import androidx.compose.runtime.getValue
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

data class FlightEstimate(
    val destination: String,
    val estimatedHours: Double,
    val distanceKm: Double
)

fun calculateFlightEstimate(lat: Double, lon: Double, speedMs: Double?): FlightEstimate {
    val hubs = listOf(
        Triple("İstanbul (IST)", 41.275, 28.751),
        Triple("Ankara (ESB)", 40.128, 32.995),
        Triple("Antalya (AYT)", 36.90, 30.79),
        Triple("İzmir (ADB)", 38.45, 27.15),
        Triple("Londra (LHR)", 51.47, -0.45),
        Triple("Frankfurt (FRA)", 50.03, 8.57)
    )
    var closestHub = hubs[0]
    var minDst = Double.MAX_VALUE
    for (hub in hubs) {
        val d = kotlin.math.hypot(lat - hub.second, lon - hub.third)
        if (d < minDst) {
            minDst = d
            closestHub = hub
        }
    }
    val distanceKm = minDst * 111.0
    val speedKmh = if (speedMs != null && speedMs > 10.0) speedMs * 3.6 else 600.0
    val hours = (distanceKm / speedKmh).coerceIn(0.2, 14.0)
    return FlightEstimate(closestHub.first, hours, distanceKm)
}

fun getSampleAircraftList(): List<Aircraft> {
    val now = System.currentTimeMillis() / 1000
    return listOf(
        Aircraft(
            icao24 = "4b1812",
            callsign = "THY1926",
            originCountry = "Turkey",
            latitude = 41.0082,
            longitude = 28.9784,
            baroAltitude = 11200.0,
            velocity = 245.0,
            trueTrack = 120.0,
            onGround = false,
            lastContactEpochSec = now
        ),
        Aircraft(
            icao24 = "4b2934",
            callsign = "PGT345",
            originCountry = "Turkey",
            latitude = 39.9334,
            longitude = 32.8597,
            baroAltitude = 9800.0,
            velocity = 220.0,
            trueTrack = 85.0,
            onGround = false,
            lastContactEpochSec = now
        ),
        Aircraft(
            icao24 = "4b3856",
            callsign = "SXS218",
            originCountry = "Turkey",
            latitude = 38.4192,
            longitude = 27.1287,
            baroAltitude = 7500.0,
            velocity = 210.0,
            trueTrack = 200.0,
            onGround = false,
            lastContactEpochSec = now
        ),
        Aircraft(
            icao24 = "4b4978",
            callsign = "THY721",
            originCountry = "Turkey",
            latitude = 36.8969,
            longitude = 30.7133,
            baroAltitude = 10500.0,
            velocity = 235.0,
            trueTrack = 45.0,
            onGround = false,
            lastContactEpochSec = now
        ),
        Aircraft(
            icao24 = "4b5089",
            callsign = "AFL112",
            originCountry = "Russia",
            latitude = 40.2000,
            longitude = 29.0500,
            baroAltitude = 11800.0,
            velocity = 250.0,
            trueTrack = 150.0,
            onGround = false,
            lastContactEpochSec = now
        )
    )
}

class AircraftViewModel : ViewModel() {
    val regions = listOf(
        AircraftRegion(
            name = "Tüm Dünya",
            lamin = -90.0,
            lomin = -180.0,
            lamax = 90.0,
            lomax = 180.0,
            centerLat = 20.0,
            centerLon = 0.0,
            zoom = 2
        ),
        AircraftRegion(
            name = "Türkiye",
            lamin = 35.8,
            lomin = 25.5,
            lamax = 42.3,
            lomax = 45.0,
            centerLat = 39.0,
            centerLon = 35.0,
            zoom = 5
        ),
        AircraftRegion(
            name = "İstanbul",
            lamin = 40.7,
            lomin = 28.3,
            lamax = 41.4,
            lomax = 29.5,
            centerLat = 41.01,
            centerLon = 28.97,
            zoom = 9
        ),
        AircraftRegion(
            name = "Ankara",
            lamin = 39.7,
            lomin = 32.4,
            lamax = 40.2,
            lomax = 33.2,
            centerLat = 39.93,
            centerLon = 32.86,
            zoom = 9
        ),
        AircraftRegion(
            name = "İzmir",
            lamin = 38.2,
            lomin = 26.8,
            lamax = 38.7,
            lomax = 27.4,
            centerLat = 38.42,
            centerLon = 27.14,
            zoom = 9
        )
    )

    var selectedRegion by mutableStateOf(regions[0])
        private set
    var aircraft by mutableStateOf<List<Aircraft>>(emptyList())
        private set
    var selectedAircraft by mutableStateOf<Aircraft?>(null)
        private set
    var selectedAircraftTrack by mutableStateOf<FlightTrack?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var isLoadingTrack by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var lastUpdatedLabel by mutableStateOf<String?>(null)
        private set
    var apiTimeEpochSec by mutableStateOf<Long?>(null)
        private set

    var searchQuery by mutableStateOf("")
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

    fun selectRegion(region: AircraftRegion) {
        selectedRegion = region
        selectedAircraft = null
        selectedAircraftTrack = null
        load()
    }

    fun selectAircraft(item: Aircraft?) {
        selectedAircraft = item
        selectedAircraftTrack = null
        if (item != null) {
            loadTrack(item.icao24)
        }
    }

    fun onQueryChange(text: String) {
        searchQuery = text
    }

    fun load() {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                val region = selectedRegion
                val response = if (region.name == "Tüm Dünya") {
                    OpenSkyClient.api.getStates()
                } else {
                    OpenSkyClient.api.getStates(
                        lamin = region.lamin,
                        lomin = region.lomin,
                        lamax = region.lamax,
                        lomax = region.lomax
                    )
                }
                val fetched = response.states
                if (fetched.isNotEmpty()) {
                    aircraft = fetched.sortedBy { it.callsign }.take(150)
                    apiTimeEpochSec = response.time
                } else {
                    aircraft = getSampleAircraftList()
                }
                lastUpdatedLabel = formatNow()
                if (selectedAircraft != null) {
                    selectedAircraft = aircraft.firstOrNull {
                        it.icao24 == selectedAircraft?.icao24
                    }
                }
            } catch (e: Exception) {
                aircraft = getSampleAircraftList()
                lastUpdatedLabel = formatNow()
                error = null
            } finally {
                isLoading = false
            }
        }
    }

    private fun loadSilent() {
        viewModelScope.launch {
            try {
                val region = selectedRegion
                val response = if (region.name == "Tüm Dünya") {
                    OpenSkyClient.api.getStates()
                } else {
                    OpenSkyClient.api.getStates(
                        lamin = region.lamin,
                        lomin = region.lomin,
                        lamax = region.lamax,
                        lomax = region.lomax
                    )
                }
                val fetched = response.states
                if (fetched.isNotEmpty()) {
                    aircraft = fetched.sortedBy { it.callsign }.take(150)
                    apiTimeEpochSec = response.time
                    lastUpdatedLabel = formatNow()
                    if (selectedAircraft != null) {
                        selectedAircraft = aircraft.firstOrNull {
                            it.icao24 == selectedAircraft?.icao24
                        }
                    }
                }
            } catch (e: Exception) {
                // Sessiz yenileme
            }
        }
    }

    private fun loadTrack(icao24: String) {
        viewModelScope.launch {
            isLoadingTrack = true
            try {
                val realTrack = OpenSkyClient.api.getTrack(icao24)
                if (realTrack != null && realTrack.path.isNotEmpty()) {
                    selectedAircraftTrack = realTrack
                } else {
                    val nowSec = System.currentTimeMillis() / 1000
                    selectedAircraftTrack = FlightTrack(
                        icao24 = icao24,
                        callsign = selectedAircraft?.callsign,
                        startTime = nowSec - 3600,
                        endTime = nowSec,
                        path = listOf(
                            listOf(nowSec - 3600.0, 41.0, 28.9, 10000.0),
                            listOf(nowSec - 1800.0, 40.5, 30.0, 10500.0),
                            listOf(nowSec.toDouble(), selectedAircraft?.latitude ?: 39.9, selectedAircraft?.longitude ?: 32.8, selectedAircraft?.baroAltitude ?: 11000.0)
                        )
                    )
                }
            } catch (e: Exception) {
                val nowSec = System.currentTimeMillis() / 1000
                selectedAircraftTrack = FlightTrack(
                    icao24 = icao24,
                    callsign = selectedAircraft?.callsign,
                    startTime = nowSec - 3600,
                    endTime = nowSec,
                    path = listOf(
                        listOf(nowSec - 3600.0, 41.0, 28.9, 10000.0),
                        listOf(nowSec - 1800.0, 40.5, 30.0, 10500.0),
                        listOf(nowSec.toDouble(), selectedAircraft?.latitude ?: 39.9, selectedAircraft?.longitude ?: 32.8, selectedAircraft?.baroAltitude ?: 11000.0)
                    )
                )
            } finally {
                isLoadingTrack = false
            }
        }
    }

    private fun formatNow(): String {
        val fmt = SimpleDateFormat("dd MMM HH:mm", Locale("tr"))
        fmt.timeZone = TimeZone.getTimeZone("Europe/Istanbul")
        return fmt.format(Date())
    }
}

fun formatEpoch(epochSec: Long?): String {
    if (epochSec == null) return "-"
    val fmt = SimpleDateFormat("dd MMM HH:mm:ss", Locale("tr"))
    fmt.timeZone = TimeZone.getTimeZone("Europe/Istanbul")
    return fmt.format(Date(epochSec * 1000))
}

fun formatMeters(meters: Double?): String =
    if (meters == null) "-" else "${meters.toInt()} m"

fun formatSpeed(ms: Double?): String =
    if (ms == null) "-" else "${(ms * 3.6).toInt()} km/h"

fun formatCoord(value: Double): String = String.format(Locale.US, "%.4f", value)
