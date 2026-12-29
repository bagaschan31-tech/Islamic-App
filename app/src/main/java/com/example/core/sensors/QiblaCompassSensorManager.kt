package com.example.core.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.core.model.CompassAccuracyLevel
import com.example.core.model.QiblaCompassReading
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class QiblaCompassSensorManager(context: Context) {

    private val appContext = context.applicationContext
    private val sensorManager: SensorManager? =
        appContext.getSystemService(SensorManager::class.java)
    private val displayManager: DisplayManager? =
        appContext.getSystemService(DisplayManager::class.java)

    private val rotationVectorSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometerSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometerSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val isHardwareAvailable: Boolean
        get() = rotationVectorSensor != null ||
            (accelerometerSensor != null && magnetometerSensor != null)

    private val _reading = MutableStateFlow(
        QiblaCompassReading(
            isSensorAvailable = isHardwareAvailable,
            isListening = false,
            deviceAzimuthDegrees = null,
            accuracyLevel = if (isHardwareAvailable) {
                CompassAccuracyLevel.MEDIUM
            } else {
                CompassAccuracyLevel.UNAVAILABLE
            },
            sensorTypeLabel = when {
                rotationVectorSensor != null -> "Rotation Vector (Sensor Fusi)"
                accelerometerSensor != null && magnetometerSensor != null -> "Magnetometer + Akselerometer"
                else -> "Sensor Tidak Tersedia"
            }
        )
    )
    val reading: StateFlow<QiblaCompassReading> = _reading.asStateFlow()

    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false

    private val rotationMatrix = FloatArray(9)
    private val remappedRotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var smoothedSin = 0.0
    private var smoothedCos = 1.0
    private var hasInitialHeading = false

    private var currentAccuracy: CompassAccuracyLevel = if (isHardwareAvailable) {
        CompassAccuracyLevel.MEDIUM
    } else {
        CompassAccuracyLevel.UNAVAILABLE
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    emitRemappedAzimuth(rotationMatrix)
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    lowPassCopy(event.values, accelValues)
                    hasAccel = true
                    if (hasMag && SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)) {
                        emitRemappedAzimuth(rotationMatrix)
                    }
                }
                Sensor.TYPE_MAGNETIC_FIELD -> {
                    lowPassCopy(event.values, magValues)
                    hasMag = true
                    if (hasAccel && SensorManager.getRotationMatrix(rotationMatrix, null, accelValues, magValues)) {
                        emitRemappedAzimuth(rotationMatrix)
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                currentAccuracy = when (accuracy) {
                    SensorManager.SENSOR_STATUS_UNRELIABLE -> CompassAccuracyLevel.UNRELIABLE
                    SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracyLevel.LOW
                    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracyLevel.MEDIUM
                    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracyLevel.HIGH
                    else -> CompassAccuracyLevel.LOW
                }
                _reading.value = _reading.value.copy(accuracyLevel = currentAccuracy)
            }
        }
    }

    fun start(): Boolean {
        if (!isHardwareAvailable || sensorManager == null) {
            _reading.value = _reading.value.copy(
                isSensorAvailable = false,
                isListening = false,
                deviceAzimuthDegrees = null,
                accuracyLevel = CompassAccuracyLevel.UNAVAILABLE
            )
            return false
        }

        stop()
        hasAccel = false
        hasMag = false
        hasInitialHeading = false

        var registered = false
        if (rotationVectorSensor != null) {
            registered = sensorManager.registerListener(
                sensorListener,
                rotationVectorSensor,
                SensorManager.SENSOR_DELAY_UI
            )
        } else if (accelerometerSensor != null && magnetometerSensor != null) {
            val accOk = sensorManager.registerListener(
                sensorListener,
                accelerometerSensor,
                SensorManager.SENSOR_DELAY_UI
            )
            val magOk = sensorManager.registerListener(
                sensorListener,
                magnetometerSensor,
                SensorManager.SENSOR_DELAY_UI
            )
            registered = accOk && magOk
        }

        _reading.value = _reading.value.copy(
            isSensorAvailable = true,
            isListening = registered,
            accuracyLevel = if (registered) currentAccuracy else CompassAccuracyLevel.UNAVAILABLE
        )
        return registered
    }

    fun stop() {
        sensorManager?.unregisterListener(sensorListener)
        _reading.value = _reading.value.copy(isListening = false)
    }

    private fun emitRemappedAzimuth(rawMatrix: FloatArray) {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rawMatrix, axisX, axisY, remappedRotationMatrix)
        SensorManager.getOrientation(remappedRotationMatrix, orientationAngles)

        val rawDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0)
        val rawRad = Math.toRadians(rawDeg)
        val alpha = 0.18

        if (!hasInitialHeading) {
            smoothedSin = sin(rawRad)
            smoothedCos = cos(rawRad)
            hasInitialHeading = true
        } else {
            smoothedSin = alpha * sin(rawRad) + (1.0 - alpha) * smoothedSin
            smoothedCos = alpha * cos(rawRad) + (1.0 - alpha) * smoothedCos
        }

        val smoothedDeg = ((Math.toDegrees(atan2(smoothedSin, smoothedCos)) + 360.0) % 360.0).toFloat()
        _reading.value = _reading.value.copy(
            isSensorAvailable = true,
            isListening = true,
            deviceAzimuthDegrees = smoothedDeg,
            accuracyLevel = currentAccuracy
        )
    }

    private fun lowPassCopy(input: FloatArray, output: FloatArray) {
        val alpha = 0.2f
        for (i in 0 until minOf(input.size, output.size)) {
            output[i] = output[i] + alpha * (input[i] - output[i])
        }
    }
}
