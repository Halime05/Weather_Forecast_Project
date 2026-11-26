package com.example.yzgvt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yzgvt.ui.AircraftScreen
import com.example.yzgvt.ui.WeatherScreen
import com.example.yzgvt.ui.theme.YZGVTTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YZGVTTheme {
                YzgvtApp()
            }
        }
    }
}

private data class TabItem(
    val label: String,
    val icon: ImageVector
)

@Composable
private fun YzgvtApp() {
    val weatherVm: WeatherViewModel = viewModel()
    val aircraftVm: AircraftViewModel = viewModel()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        TabItem("Hava", Icons.Filled.WbSunny),
        TabItem("Uçaklar", Icons.Filled.Flight)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> WeatherScreen(weatherVm, Modifier.padding(innerPadding))
            else -> AircraftScreen(aircraftVm, Modifier.padding(innerPadding))
        }
    }
}

fun fmt(value: Double?): String =
    if (value == null) "-" else "%.1f".format(value)

fun aqiScore(rawAqi: Int?): Int {
    if (rawAqi == null) return 80
    return (100 - rawAqi).coerceIn(0, 100)
}

fun aqiLabel(score: Int): String = when {
    score >= 80 -> "Çok İyi"
    score >= 60 -> "İyi"
    score >= 40 -> "Orta"
    score >= 20 -> "Zayıf"
    else -> "Kötü"
}

fun formatDate(iso: String): String {
    return "${iso.substring(8, 10)}.${iso.substring(5, 7)}"
}

fun weatherDescription(code: Int): String = when (code) {
    0 -> "Açık"
    1 -> "Çoğunlukla açık"
    2 -> "Parçalı bulutlu"
    3 -> "Bulutlu"
    45, 48 -> "Sisli"
    51, 53, 55 -> "Çisenti"
    56, 57 -> "Dondurucu çisenti"
    61 -> "Hafif yağmur"
    63 -> "Yağmur"
    65 -> "Kuvvetli yağmur"
    66, 67 -> "Dondurucu yağmur"
    71, 73, 75, 77 -> "Kar"
    80, 81, 82 -> "Sağanak"
    85, 86 -> "Kar sağanağı"
    95 -> "Gök gürültülü fırtına"
    96, 99 -> "Dolulu fırtına"
    else -> "Hava kodu: $code"
}
