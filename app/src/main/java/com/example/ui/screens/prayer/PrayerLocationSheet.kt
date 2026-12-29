package com.example.ui.screens.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.GlassBottomSheet
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.location.CityPreset
import com.example.core.location.LocationHelper
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualLocationBottomSheet(
    onDismiss: () -> Unit,
    onRequestDeviceLocation: () -> Unit,
    onSelectPreset: (CityPreset) -> Unit,
    onSaveCustomCoordinates: (cityName: String, latitude: Double, longitude: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var showCoordinateForm by remember { mutableStateOf(false) }
    var customCityName by remember { mutableStateOf("") }
    var latInput by remember { mutableStateOf("") }
    var lonInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val filteredCities = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            LocationHelper.referenceCities
        } else {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            LocationHelper.referenceCities.filter {
                it.cityName.lowercase(Locale.ROOT).contains(q) ||
                    it.regionName.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pilih Lokasi Manual",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = { showCoordinateForm = !showCoordinateForm },
                    modifier = Modifier.testTag("toggle_custom_coordinates")
                ) {
                    Text(if (showCoordinateForm) "Daftar Kota" else "Input Koordinat")
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onRequestDeviceLocation()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sheet_use_gps_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Deteksi Lokasi Otomatis (GPS/Jaringan)")
            }

            if (showCoordinateForm) {
                OutlinedTextField(
                    value = customCityName,
                    onValueChange = { customCityName = it },
                    label = { Text("Nama Kota / Daerah (Opsional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_city_input"),
                    shape = RoundedCornerShape(14.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = latInput,
                        onValueChange = {
                            latInput = it
                            formError = null
                        },
                        label = { Text("Latitude (-90..90)") },
                        placeholder = { Text("-6.1754") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_lat_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = lonInput,
                        onValueChange = {
                            lonInput = it
                            formError = null
                        },
                        label = { Text("Longitude (-180..180)") },
                        placeholder = { Text("106.8272") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_lon_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = {
                        val lat = latInput.trim().replace(',', '.').toDoubleOrNull()
                        val lon = lonInput.trim().replace(',', '.').toDoubleOrNull()
                        when {
                            lat == null || lat !in -90.0..90.0 ->
                                formError = "Latitude harus berupa angka antara -90 hingga 90."
                            lon == null || lon !in -180.0..180.0 ->
                                formError = "Longitude harus berupa angka antara -180 hingga 180."
                            else -> {
                                onSaveCustomCoordinates(customCityName, lat, lon)
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("manual_coordinates_save"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Simpan Koordinat")
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari kota di Indonesia atau dunia…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_city_search"),
                    shape = RoundedCornerShape(14.dp)
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredCities, key = { "${it.cityName}_${it.latitude}" }) { city ->
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("city_preset_${city.cityName}"),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                onSelectPreset(city)
                                onDismiss()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = city.cityName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = city.regionName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = String.format(Locale.US, "%.2f, %.2f", city.latitude, city.longitude),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
