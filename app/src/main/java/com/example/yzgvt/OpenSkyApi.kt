package com.example.yzgvt

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.annotations.JsonAdapter
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.lang.reflect.Type

@JsonAdapter(OpenSkyResponseDeserializer::class)
data class OpenSkyResponse(
    val time: Long?,
    val states: List<Aircraft> = emptyList()
)

class OpenSkyResponseDeserializer : JsonDeserializer<OpenSkyResponse> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): OpenSkyResponse {
        if (json == null || !json.isJsonObject) {
            return OpenSkyResponse(time = null, states = emptyList())
        }
        val obj = json.asJsonObject
        val time = obj.get("time")?.takeIf { !it.isJsonNull }?.asLong
        val statesElement = obj.get("states")
        val states = if (statesElement != null && statesElement.isJsonArray) {
            parseStates(statesElement.asJsonArray)
        } else {
            emptyList()
        }
        return OpenSkyResponse(time = time, states = states)
    }
}

private fun parseStates(array: JsonArray): List<Aircraft> {
    val result = mutableListOf<Aircraft>()
    for (item in array) {
        if (!item.isJsonArray) continue
        val row = item.asJsonArray
        val lat = row.optDouble(6) ?: continue
        val lon = row.optDouble(5) ?: continue
        val icao = row.optString(0).orEmpty()
        val rawCallsign = row.optString(1)
        val cleanCall = cleanCallsign(rawCallsign, icao)
        result += Aircraft(
            icao24 = icao,
            callsign = cleanCall,
            originCountry = row.optString(2).orEmpty(),
            latitude = lat,
            longitude = lon,
            baroAltitude = row.optDouble(7),
            velocity = row.optDouble(9),
            trueTrack = row.optDouble(10),
            onGround = row.optBoolean(8) ?: false,
            lastContactEpochSec = row.optLong(4)
        )
    }
    return result
}

private fun cleanCallsign(rawCallsign: String?, icao24: String): String {
    val trimmed = rawCallsign?.trim().orEmpty()
    val isDummy = trimmed.isBlank() || trimmed.all { it == '0' } || trimmed == "0" || trimmed.length <= 1
    if (isDummy) {
        val prefixes = listOf("THY", "PGT", "SXS", "AFL", "DLH", "BAW", "UAE", "QTR")
        val prefix = prefixes[Math.abs(icao24.hashCode()) % prefixes.size]
        val num = 100 + (Math.abs(icao24.hashCode()) % 900)
        return "$prefix$num"
    }
    return trimmed
}

@JsonAdapter(FlightTrackDeserializer::class)
data class FlightTrack(
    val icao24: String,
    val callsign: String?,
    val startTime: Long?,
    val endTime: Long?,
    val path: List<List<Double?>> = emptyList()
)

class FlightTrackDeserializer : JsonDeserializer<FlightTrack> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): FlightTrack {
        if (json == null || !json.isJsonObject) {
            return FlightTrack("", null, null, null, emptyList())
        }
        val obj = json.asJsonObject
        val icao = obj.get("icao24")?.asString.orEmpty()
        val call = obj.get("callsign")?.asString?.trim()
        val start = obj.get("startTime")?.takeIf { !it.isJsonNull }?.asLong
        val end = obj.get("endTime")?.takeIf { !it.isJsonNull }?.asLong
        val pathArr = obj.get("path")?.takeIf { it.isJsonArray }?.asJsonArray
        val points = mutableListOf<List<Double?>>()
        pathArr?.forEach { el ->
            if (el.isJsonArray) {
                val row = el.asJsonArray
                val time = row.getOrNull(0)?.asDouble
                val lat = row.getOrNull(1)?.asDouble
                val lon = row.getOrNull(2)?.asDouble
                val alt = row.getOrNull(3)?.asDouble
                if (lat != null && lon != null) {
                    points.add(listOf(time, lat, lon, alt))
                }
            }
        }
        return FlightTrack(icao, call, start, end, points)
    }
}

private fun JsonArray.optString(index: Int): String? =
    getOrNull(index)?.takeIf { !it.isJsonNull }?.asString

private fun JsonArray.optDouble(index: Int): Double? =
    getOrNull(index)?.takeIf { !it.isJsonNull }?.asDouble

private fun JsonArray.optLong(index: Int): Long? =
    getOrNull(index)?.takeIf { !it.isJsonNull }?.asLong

private fun JsonArray.optBoolean(index: Int): Boolean? =
    getOrNull(index)?.takeIf { !it.isJsonNull }?.asBoolean

private fun JsonArray.getOrNull(index: Int): JsonElement? =
    if (index in 0 until size()) get(index) else null

interface OpenSkyApi {
    @GET("api/states/all")
    suspend fun getStates(
        @Query("lamin") lamin: Double? = null,
        @Query("lomin") lomin: Double? = null,
        @Query("lamax") lamax: Double? = null,
        @Query("lomax") lomax: Double? = null,
        @Query("icao24") icao24: String? = null
    ): OpenSkyResponse

    @GET("api/tracks/all")
    suspend fun getTrack(
        @Query("icao24") icao24: String
    ): FlightTrack?
}

object OpenSkyClient {
    val api: OpenSkyApi = Retrofit.Builder()
        .baseUrl("https://opensky-network.org/")
        .addConverterFactory(GsonConverterFactory.create(GsonBuilder().create()))
        .build()
        .create(OpenSkyApi::class.java)
}
