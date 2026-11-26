package com.example.yzgvt.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.yzgvt.Aircraft
import com.example.yzgvt.AircraftViewModel
import com.example.yzgvt.FlightTrack
import com.example.yzgvt.calculateFlightEstimate
import com.example.yzgvt.formatCoord
import com.example.yzgvt.formatEpoch
import com.example.yzgvt.formatMeters
import com.example.yzgvt.formatSpeed
import java.util.Locale

@Composable
fun AircraftScreen(vm: AircraftViewModel, modifier: Modifier = Modifier) {
    val selected = vm.selectedAircraft

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Uçak Konumları", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Kaynak: OpenSky Network",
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
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.regions) { region ->
                    FilterChip(
                        selected = region == vm.selectedRegion,
                        onClick = { vm.selectRegion(region) },
                        label = { Text(region.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        item {
            Button(
                onClick = { vm.load() },
                enabled = !vm.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Flight, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                Text("Uçakları Yenile")
            }
        }

        item {
            AnimatedAirplaneBanner(
                aircraftCount = vm.aircraft.size,
                regionName = vm.selectedRegion.name
            )
        }

        when {
            vm.isLoading && vm.aircraft.isEmpty() -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            vm.error != null && vm.aircraft.isEmpty() -> {
                item {
                    Text(
                        "Hata: ${vm.error}",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            else -> {
                item {
                    Text(
                        "${vm.aircraft.size} uçak bulundu",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (selected != null) {
                    item {
                        AircraftDetailCard(
                            plane = selected,
                            track = vm.selectedAircraftTrack,
                            isLoadingTrack = vm.isLoadingTrack
                        )
                    }
                }

                items(vm.aircraft, key = { it.icao24 }) { plane ->
                    AircraftListItem(
                        plane = plane,
                        selected = plane.icao24 == selected?.icao24,
                        onClick = { vm.selectAircraft(plane) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AircraftDetailCard(plane: Aircraft, track: FlightTrack?, isLoadingTrack: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(plane.callsign, style = MaterialTheme.typography.titleLarge)
            Text(
                plane.originCountry.ifBlank { "Ülke bilinmiyor" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            DetailRow("Enlem", formatCoord(plane.latitude))
            DetailRow("Boylam", formatCoord(plane.longitude))
            DetailRow("İrtifa", formatMeters(plane.baroAltitude))
            DetailRow("Hız", formatSpeed(plane.velocity))
            DetailRow("Yerinde", if (plane.onGround) "Evet" else "Hayır")
            DetailRow("Son sinyal", formatEpoch(plane.lastContactEpochSec))
            DetailRow("ICAO24", plane.icao24)

            // Flight destination and estimated duration calculation
            Spacer(Modifier.height(8.dp))
            Text("Varış ve Uçuş Süresi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            val estimate = calculateFlightEstimate(plane.latitude, plane.longitude, plane.velocity)
            DetailRow("Tahmini Varış", estimate.destination)
            DetailRow("Kalan Süre", String.format(Locale.US, "%.1f saat (%.0f km)", estimate.estimatedHours, estimate.distanceKm))

            if (isLoadingTrack) {
                Spacer(Modifier.height(8.dp))
                Text("Rota / Uçuş Geçmişi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (track != null && track.path.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Rota / Uçuş Geçmişi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                DetailRow("Rota Noktası", "${track.path.size} konum noktası")
                track.startTime?.let { DetailRow("Başlangıç", formatEpoch(it)) }
                track.endTime?.let { DetailRow("Bitiş", formatEpoch(it)) }
            }

            Text(
                "Kaynak: OpenSky Network · Canlı uçuş ve varış tahmini",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, color = valueColor)
    }
}

@Composable
private fun AircraftListItem(plane: Aircraft, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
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
            Column {
                Text(plane.callsign, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${formatCoord(plane.latitude)}, ${formatCoord(plane.longitude)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatMeters(plane.baroAltitude))
                Text(
                    formatSpeed(plane.velocity),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
