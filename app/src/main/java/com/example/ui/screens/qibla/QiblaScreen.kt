package com.example.ui.screens.qibla

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SensorsOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.designsystem.GlassButton
import com.example.core.designsystem.GlassDialog
import com.example.core.designsystem.LiquidGlassCard
import com.example.core.designsystem.LiquidGlassPill
import com.example.core.location.CityPreset
import com.example.core.model.CompassAccuracyLevel
import com.example.core.util.QiblaCalculator
import com.example.ui.screens.prayer.ManualLocationBottomSheet
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QiblaViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.fetchDeviceLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.deactivateCompass()
        }
    }

    BackHandler(onBack = onBack)

    QiblaContent(
        state = state,
        onBack = onBack,
        onActivateCompass = viewModel::activateCompass,
        onDeactivateCompass = viewModel::deactivateCompass,
        onRequestLocationPermission = {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        },
        onSelectCityPreset = viewModel::selectCityPreset,
        onSaveManualCoordinates = viewModel::saveManualCoordinates,
        modifier = modifier
    )
}

@Composable
fun QiblaContent(
    state: QiblaUiState,
    onBack: () -> Unit,
    onActivateCompass: () -> Unit,
    onDeactivateCompass: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onSelectCityPreset: (CityPreset) -> Unit,
    onSaveManualCoordinates: (String, Double, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLocationSheet by remember { mutableStateOf(false) }
    var showCalibrationDialog by remember { mutableStateOf(false) }

    val reading = state.compassReading
    val calc = state.calculation
    val savedLocation = state.savedLocation

    val isAccurateEnoughForAlignment = reading.isSensorAvailable &&
        reading.isListening &&
        reading.deviceAzimuthDegrees != null &&
        (reading.accuracyLevel == CompassAccuracyLevel.HIGH ||
            reading.accuracyLevel == CompassAccuracyLevel.MEDIUM)

    val alignmentDelta = if (calc != null && reading.deviceAzimuthDegrees != null && reading.isListening) {
        QiblaCalculator.signedAngleDelta(
            currentAzimuth = reading.deviceAzimuthDegrees.toDouble(),
            targetBearing = calc.qiblaBearingDegrees
        )
    } else {
        null
    }

    val isFacingQibla = isAccurateEnoughForAlignment &&
        alignmentDelta != null &&
        abs(alignmentDelta) <= 5.0

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("screen_qibla"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("qibla_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.qibla_screen_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.qibla_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { showLocationSheet = true },
                    modifier = Modifier.testTag("qibla_location_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditLocationAlt,
                        contentDescription = "Pilih Lokasi"
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("qibla_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Location card
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        if (savedLocation == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidGlassPill(
                                    text = "Lokasi Diperlukan",
                                    icon = Icons.Outlined.LocationOn
                                )
                                Text(
                                    text = if (state.permissionDenied) {
                                        stringResource(R.string.prayer_permission_denied_desc)
                                    } else {
                                        "Tentukan lokasi Anda untuk menghitung sudut kiblat geodesik menuju Ka'bah (21.4225°, 39.8262°)."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onRequestLocationPermission,
                                        enabled = !state.isLoadingLocation,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qibla_use_location_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        if (state.isLoadingLocation) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Text("Lokasi Saat Ini")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showLocationSheet = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qibla_manual_location_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Pilih Manual")
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = savedLocation.displayLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.testTag("qibla_location_label")
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.4f, %.4f • %s",
                                                savedLocation.latitude,
                                                savedLocation.longitude,
                                                savedLocation.source.label
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(onClick = { showLocationSheet = true }) {
                                    Text("Ubah")
                                }
                            }
                        }
                    }
                }

                // Sensor Status / Warning banner
                item {
                    val warningBanner: Pair<String, Boolean>? = when {
                        !reading.isSensorAvailable ->
                            stringResource(R.string.qibla_sensor_unavailable_desc) to true
                        reading.isListening &&
                            (reading.accuracyLevel == CompassAccuracyLevel.LOW ||
                                reading.accuracyLevel == CompassAccuracyLevel.UNRELIABLE) ->
                            stringResource(R.string.qibla_low_accuracy_warning) to true
                        !reading.isListening ->
                            "Sensor kompas belum diaktifkan. Tekan \"Aktifkan Kompas\" untuk membaca orientasi perangkat." to false
                        else -> null
                    }

                    if (warningBanner != null) {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qibla_sensor_notice"),
                            containerColor = if (warningBanner.second) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (!reading.isSensorAvailable) {
                                        Icons.Outlined.SensorsOff
                                    } else if (warningBanner.second) {
                                        Icons.Outlined.WarningAmber
                                    } else {
                                        Icons.Outlined.Info
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = warningBanner.first,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Main Circular Compass Card
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qibla_compass_card")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassPill(
                                    text = if (reading.isListening && reading.isSensorAvailable) {
                                        "Sensor Aktif • ${reading.accuracyLevel.label}"
                                    } else if (!reading.isSensorAvailable) {
                                        "Sensor Tidak Tersedia"
                                    } else {
                                        "Kompas Siaga (Manual)"
                                    },
                                    icon = if (reading.isListening && reading.isSensorAvailable) {
                                        Icons.Outlined.Sensors
                                    } else {
                                        Icons.Outlined.Explore
                                    },
                                    modifier = Modifier.testTag("qibla_sensor_status_pill")
                                )

                                TextButton(
                                    onClick = { showCalibrationDialog = true },
                                    modifier = Modifier.testTag("qibla_calibration_button")
                                ) {
                                    Text("Kalibrasi")
                                }
                            }

                            CompassDial(
                                qiblaBearingDegrees = calc?.qiblaBearingDegrees?.toFloat(),
                                deviceAzimuthDegrees = if (reading.isListening) reading.deviceAzimuthDegrees else null,
                                isFacingQibla = isFacingQibla,
                                modifier = Modifier
                                    .fillMaxWidth(0.78f)
                                    .aspectRatio(1f)
                            )

                            if (calc != null) {
                                if (isFacingQibla) {
                                    LiquidGlassPill(
                                        text = "Arah Menghadap Kiblat Tepat",
                                        icon = Icons.Outlined.CheckCircle,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.testTag("qibla_aligned_badge")
                                    )
                                } else if (alignmentDelta != null && isAccurateEnoughForAlignment) {
                                    val turnText = if (alignmentDelta > 0) {
                                        "Putar ke kanan ${abs(alignmentDelta).roundToInt()}°"
                                    } else {
                                        "Putar ke kiri ${abs(alignmentDelta).roundToInt()}°"
                                    }
                                    Text(
                                        text = turnText,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = "Sudut Kiblat: ${String.format(Locale.US, "%.1f°", calc.qiblaBearingDegrees)} dari Utara (${calc.cardinalDirection})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (reading.isSensorAvailable) {
                                    Button(
                                        onClick = {
                                            if (reading.isListening) onDeactivateCompass() else onActivateCompass()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("qibla_toggle_compass_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(
                                            if (reading.isListening) {
                                                stringResource(R.string.qibla_deactivate_compass)
                                            } else {
                                                stringResource(R.string.qibla_activate_compass)
                                            }
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { showCalibrationDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Panduan Arah Manual")
                                    }
                                }
                            }
                        }
                    }
                }

                // Telemetry details card
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qibla_metrics_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Detail Geodesik & Orientasi",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTile(
                                    label = "Sudut Kiblat",
                                    value = calc?.let {
                                        String.format(Locale.US, "%.2f°", it.qiblaBearingDegrees)
                                    } ?: "—",
                                    subtext = calc?.cardinalDirection ?: "Butuh lokasi",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qibla_bearing_value")
                                )
                                MetricTile(
                                    label = "Arah Perangkat",
                                    value = if (reading.isListening && reading.deviceAzimuthDegrees != null) {
                                        "${reading.deviceAzimuthDegrees.roundToInt()}°"
                                    } else {
                                        "—"
                                    },
                                    subtext = if (reading.isListening && reading.deviceAzimuthDegrees != null) {
                                        QiblaCalculator.cardinalDirectionIndonesian(
                                            reading.deviceAzimuthDegrees.toDouble()
                                        )
                                    } else {
                                        "Sensor ${reading.sensorTypeLabel}"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qibla_device_heading_value")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTile(
                                    label = "Jarak ke Ka'bah",
                                    value = calc?.let {
                                        String.format(Locale.US, "%,.0f km", it.distanceToKaabaKm)
                                    } ?: "—",
                                    subtext = "Ka'bah: 21.4225°, 39.8262°",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qibla_distance_value")
                                )
                                MetricTile(
                                    label = "Arah Utara",
                                    value = "0° (U)",
                                    subtext = "Status: ${reading.accuracyLevel.label}",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Figure-8 calibration tip card
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qibla_calibration_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FigureEightCalibrationGraphic(
                                modifier = Modifier.size(64.dp),
                                lineColor = MaterialTheme.colorScheme.primary,
                                dotColor = MaterialTheme.colorScheme.tertiary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.qibla_calibration_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.qibla_calibration_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showLocationSheet) {
        ManualLocationBottomSheet(
            onDismiss = { showLocationSheet = false },
            onRequestDeviceLocation = onRequestLocationPermission,
            onSelectPreset = onSelectCityPreset,
            onSaveCustomCoordinates = onSaveManualCoordinates
        )
    }

    if (showCalibrationDialog) {
        GlassDialog(
            onDismissRequest = { showCalibrationDialog = false },
            title = stringResource(R.string.qibla_calibration_title),
            confirmButton = {
                GlassButton(
                    text = "Mengerti",
                    onClick = { showCalibrationDialog = false }
                )
            }
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FigureEightCalibrationGraphic(
                    modifier = Modifier.size(110.dp),
                    lineColor = MaterialTheme.colorScheme.primary,
                    dotColor = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = stringResource(R.string.qibla_calibration_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Sensor perangkat: ${reading.sensorTypeLabel} • Status: ${reading.accuracyLevel.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompassDial(
    qiblaBearingDegrees: Float?,
    deviceAzimuthDegrees: Float?,
    isFacingQibla: Boolean,
    modifier: Modifier = Modifier
) {
    val dialRotationTarget = -(deviceAzimuthDegrees ?: 0f)
    val animatedDialRotation by animateFloatAsState(
        targetValue = dialRotationTarget,
        animationSpec = tween(durationMillis = 220),
        label = "compassDialRotation"
    )

    val ringColor = if (isFacingQibla) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }
    val surfaceGlow = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val northColor = MaterialTheme.colorScheme.error
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val qiblaColor = MaterialTheme.colorScheme.primary
    val deviceLineColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = surfaceGlow,
                radius = radius * 0.94f,
                center = center
            )
            drawCircle(
                color = ringColor,
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = if (isFacingQibla) 6.dp.toPx() else 2.dp.toPx())
            )

            // Fixed top indicator showing where the top edge of the phone points
            drawLine(
                color = deviceLineColor,
                start = Offset(center.x, center.y - radius * 0.98f),
                end = Offset(center.x, center.y - radius * 0.80f),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            rotate(degrees = animatedDialRotation, pivot = center) {
                for (deg in 0 until 360 step 15) {
                    val isMajor = deg % 90 == 0
                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                    val outer = radius * 0.88f
                    val inner = if (isMajor) radius * 0.72f else radius * 0.80f
                    drawLine(
                        color = if (deg == 0) northColor else tickColor,
                        start = Offset(
                            center.x + (cos(rad) * inner).toFloat(),
                            center.y + (sin(rad) * inner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(rad) * outer).toFloat(),
                            center.y + (sin(rad) * outer).toFloat()
                        ),
                        strokeWidth = if (isMajor) 3.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // North triangle pointer at 0 degrees
                val northTip = Offset(center.x, center.y - radius * 0.70f)
                val northLeft = Offset(center.x - 8.dp.toPx(), center.y - radius * 0.56f)
                val northRight = Offset(center.x + 8.dp.toPx(), center.y - radius * 0.56f)
                val northPath = Path().apply {
                    moveTo(northTip.x, northTip.y)
                    lineTo(northLeft.x, northLeft.y)
                    lineTo(northRight.x, northRight.y)
                    close()
                }
                drawPath(northPath, color = northColor)

                // Qibla needle rotated to calculated bearing clockwise from North
                if (qiblaBearingDegrees != null) {
                    rotate(degrees = qiblaBearingDegrees, pivot = center) {
                        drawLine(
                            color = qiblaColor,
                            start = center,
                            end = Offset(center.x, center.y - radius * 0.66f),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val tip = Offset(center.x, center.y - radius * 0.77f)
                        val left = Offset(center.x - 11.dp.toPx(), center.y - radius * 0.57f)
                        val right = Offset(center.x + 11.dp.toPx(), center.y - radius * 0.57f)
                        val qiblaPath = Path().apply {
                            moveTo(tip.x, tip.y)
                            lineTo(left.x, left.y)
                            lineTo(right.x, right.y)
                            close()
                        }
                        drawPath(qiblaPath, color = qiblaColor)

                        // Kaaba square marker near tip
                        val boxSize = 14.dp.toPx()
                        drawRect(
                            color = qiblaColor,
                            topLeft = Offset(center.x - boxSize / 2f, center.y - radius * 0.89f),
                            size = androidx.compose.ui.geometry.Size(boxSize, boxSize)
                        )
                    }
                }
            }

            drawCircle(
                color = qiblaColor,
                radius = 7.dp.toPx(),
                center = center
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = "U = Merah • Kiblat = Hijau/Biru",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FigureEightCalibrationGraphic(
    modifier: Modifier = Modifier,
    lineColor: Color,
    dotColor: Color
) {
    val transition = rememberInfiniteTransition(label = "figure8")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "figure8Phase"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.36f
        val ry = size.height * 0.22f

        val path = Path()
        val steps = 64
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * (2.0 * PI)
            val x = cx + (rx * sin(t)).toFloat()
            val y = cy + (ry * sin(2.0 * t)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor.copy(alpha = 0.45f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        val px = cx + (rx * sin(phase.toDouble())).toFloat()
        val py = cy + (ry * sin(2.0 * phase.toDouble())).toFloat()
        drawCircle(
            color = dotColor,
            radius = 5.5.dp.toPx(),
            center = Offset(px, py)
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtext,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
