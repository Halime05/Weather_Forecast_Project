package com.example.yzgvt

data class Aircraft(
    val icao24: String,
    val callsign: String,
    val originCountry: String,
    val latitude: Double,
    val longitude: Double,
    val baroAltitude: Double?,
    val velocity: Double?,
    val trueTrack: Double?,
    val onGround: Boolean,
    val lastContactEpochSec: Long?
)

data class AircraftRegion(
    val name: String,
    val lamin: Double,
    val lomin: Double,
    val lamax: Double,
    val lomax: Double,
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Int
)
