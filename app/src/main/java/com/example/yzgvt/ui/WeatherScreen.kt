package com.example.yzgvt.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.yzgvt.WeatherViewModel
import com.example.yzgvt.aqiLabel
import com.example.yzgvt.aqiScore
import com.example.yzgvt.fmt
import com.example.yzgvt.formatDate
import com.example.yzgvt.ui.theme.SoftPinkOutline
import com.example.yzgvt.ui.theme.SoftPinkPrimary
import com.example.yzgvt.weatherDescription
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(vm: WeatherViewModel, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(vm.selectedCity.name, style = MaterialTheme.typography.headlineMedium)
        Text(
            "Kaynak: Open-Meteo",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        vm.lastUpdatedLabel?.let {
            Text(
                "Güncellendi: $it",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = vm.searchQuery,
                onValueChange = { vm.onQueryChange(it) },
                label = { Text("Şehir ara") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.medium
            )
            Button(onClick = { vm.search() }, enabled = !vm.isSearching) {
                Text("Ara")
            }
        }

        vm.searchMessage?.let {
            Text(
                it,
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        for (r in vm.searchResults) {
            val label = listOfNotNull(r.name, r.admin1, r.country).joinToString(", ")
            Text(
                text = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.selectSearchResult(r) }
                    .padding(vertical = 10.dp)
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            items(vm.cities) { city ->
                FilterChip(
                    selected = city == vm.selectedCity,
                    onClick = { vm.selectCity(city) },
                    label = { Text(city.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Button(
            onClick = { vm.load() },
            enabled = !vm.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Text("Hava Durumunu Getir")
        }

        val w = vm.weather
        val d = vm.forecast
        val aq = vm.airQuality
        when {
            vm.isLoading -> {
                CircularProgressIndicator(modifier = Modifier.padding(24.dp))
            }

            vm.error != null -> {
                Text("Hata: ${vm.error}", color = MaterialTheme.colorScheme.error)
            }

            w != null -> {
                AnimatedWeatherBanner(
                    cityName = vm.selectedCity.name,
                    temperature = w.temperature,
                    weatherDescriptionText = weatherDescription(w.weatherCode),
                    weatherCode = w.weatherCode,
                    feelsLike = w.temperature,
                    minTemp = d?.minTemp?.getOrNull(0),
                    maxTemp = d?.maxTemp?.getOrNull(0),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                if (aq != null) {
                    val score = aqiScore(aq.aqi)
                    val label = aqiLabel(score)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hava Kalitesi Puanı", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "$label  (Puan: $score / 100)",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                                )
                                Text("PM2.5: ${fmt(aq.pm25)} µg/m³", style = MaterialTheme.typography.bodySmall)
                                Text("PM10: ${fmt(aq.pm10)} µg/m³", style = MaterialTheme.typography.bodySmall)
                                Text("NO₂: ${fmt(aq.no2)} µg/m³", style = MaterialTheme.typography.bodySmall)
                                Text("Ozon: ${fmt(aq.ozone)} µg/m³", style = MaterialTheme.typography.bodySmall)
                            }
                            AqiCircularIndicator(score, label)
                        }
                    }
                }

                if (d != null) {
                    Text(
                        "7 Günlük Tahmin",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            for (i in d.time.indices) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        formatDate(d.time[i]),
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    Text(
                                        weatherDescription(d.weatherCode[i]),
                                        modifier = Modifier.weight(2f)
                                    )
                                    val chance = d.rainChance.getOrNull(i)
                                    Text(
                                        if (chance != null) "$chance%" else "",
                                        modifier = Modifier.weight(0.7f)
                                    )
                                    Text(
                                        "${d.minTemp[i].roundToInt()}° / ${d.maxTemp[i].roundToInt()}°"
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Kaynak: Open-Meteo · Değerler seçilen şehir koordinatlarına göredir",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun AqiCircularIndicator(score: Int, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(72.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = SoftPinkOutline,
                radius = size.minDimension / 2f,
                style = Stroke(width = 6.dp.toPx())
            )
            drawArc(
                color = SoftPinkPrimary,
                startAngle = -90f,
                sweepAngle = (score.toFloat() / 100f * 360f).coerceIn(0f, 360f),
                useCenter = false,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
