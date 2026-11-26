package com.example.yzgvt

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class AirQualityResponse(
    val current: AirQualityCurrent?
)

data class AirQualityCurrent(
    @SerializedName("european_aqi") val aqi: Int?,
    @SerializedName("pm10") val pm10: Double?,
    @SerializedName("pm2_5") val pm25: Double?,
    @SerializedName("nitrogen_dioxide") val no2: Double?,
    @SerializedName("ozone") val ozone: Double?
)

interface AirQualityApi {
    @GET("v1/air-quality")
    suspend fun getAirQuality(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current") current: String = "european_aqi,pm10,pm2_5,nitrogen_dioxide,ozone",
        @Query("timezone") timezone: String = "auto"
    ): AirQualityResponse
}

object AirQualityClient {
    val api: AirQualityApi = Retrofit.Builder()
        .baseUrl("https://air-quality-api.open-meteo.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AirQualityApi::class.java)
}