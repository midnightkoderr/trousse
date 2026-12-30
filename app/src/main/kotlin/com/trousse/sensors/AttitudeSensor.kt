package com.trousse.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** [accuracy] is one of the SENSOR_STATUS constants of [SensorManager]. */
data class AttitudeReading(val attitude: Attitude, val accuracy: Int)

/** Measures the [Attitude] with the fused rotation sensor, or else with the accelerometer and magnetometer. */
class AttitudeSensor(context: Context) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val rotation: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    val hasTilt: Boolean = rotation != null || accelerometer != null
    val hasHeading: Boolean = rotation != null || (accelerometer != null && magnetometer != null)

    /** Smoothed readings. The sensors only run while this is collected. */
    fun readings(displayRotation: () -> Int): Flow<AttitudeReading> = callbackFlow {
        val listener = object : SensorEventListener {
            private val matrix = FloatArray(9)
            private var field: FloatArray? = null
            private var fieldAccuracy = SensorManager.SENSOR_STATUS_UNRELIABLE
            private var latest: Attitude? = null
            private var latestTime = 0L

            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(matrix, event.values)
                        publish(attitudeOf(matrix), event.accuracy, event.timestamp)
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        field = event.values.clone()
                        fieldAccuracy = event.accuracy
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        val known = field
                        if (known != null && SensorManager.getRotationMatrix(matrix, null, event.values, known)) {
                            publish(attitudeOf(matrix), fieldAccuracy, event.timestamp)
                        } else {
                            // Null in free fall, where there is no up
                            val up = Vector3(event.values[0], event.values[1], event.values[2]).normalized() ?: return
                            publish(Attitude(up, north = null), fieldAccuracy, event.timestamp)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

            private fun publish(measured: Attitude, accuracy: Int, time: Long) {
                val target = measured.onDisplay(displayRotation())
                val smoothed = latest?.approach(target, (time - latestTime) / 1e9f) ?: target
                latest = smoothed
                latestTime = time
                trySend(AttitudeReading(smoothed, accuracy))
            }
        }

        val sensors = if (rotation != null) listOf(rotation) else listOfNotNull(accelerometer, magnetometer)
        sensors.forEach { manager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        awaitClose { manager.unregisterListener(listener) }
    }.conflate()

    /** The rows of [matrix] are east, north and up in the coordinates of the device. */
    private fun attitudeOf(matrix: FloatArray) = Attitude(
        up = Vector3(matrix[6], matrix[7], matrix[8]),
        north = Vector3(matrix[3], matrix[4], matrix[5]),
    )
}

@Composable
fun rememberAttitudeSensor(): AttitudeSensor {
    val context = LocalContext.current
    return remember(context) { AttitudeSensor(context) }
}

/** The current reading, or null before the first one. The sensors stop as soon as the screen is paused. */
@Composable
fun AttitudeSensor.collectReadings(): State<AttitudeReading?> {
    val view = LocalView.current
    val flow = remember(this, view) { readings { view.display?.rotation ?: Surface.ROTATION_0 } }
    return flow.collectAsStateWithLifecycle(initialValue = null, minActiveState = Lifecycle.State.RESUMED)
}
