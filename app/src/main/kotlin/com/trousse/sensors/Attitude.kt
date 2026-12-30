package com.trousse.sensors

import android.view.Surface
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

data class Vector3(val x: Float, val y: Float, val z: Float) {
    val length: Float get() = sqrt(x * x + y * y + z * z)

    operator fun plus(other: Vector3) = Vector3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vector3) = Vector3(x - other.x, y - other.y, z - other.z)

    operator fun times(factor: Float) = Vector3(x * factor, y * factor, z * factor)

    infix fun dot(other: Vector3) = x * other.x + y * other.y + z * other.z

    infix fun cross(other: Vector3) = Vector3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x,
    )

    /** This direction with a length of 1, or null if it is too short to have a direction. */
    fun normalized(): Vector3? = length.takeIf { it > 1e-4f }?.let { this * (1 / it) }
}

/**
 * How the device is held: where [up] and magnetic [north] are, as seen from the screen. In these vectors x points to
 * the right of the screen, y to its top and z out of it. [north] is null on a device without a magnetometer.
 */
data class Attitude(val up: Vector3, val north: Vector3?) {
    /** Degrees by which the right side of the screen is higher than the left. */
    val inclineX: Float get() = degrees(asin(up.x.coerceIn(-1f, 1f)))

    /** Degrees by which the top of the screen is higher than the bottom. */
    val inclineY: Float get() = degrees(asin(up.y.coerceIn(-1f, 1f)))

    /** Whether the device stands more than it lies. */
    val isUpright: Boolean get() = abs(up.z) < 0.7071f

    /** Clockwise degrees from the horizontal of the screen to the real one, for a device that is not lying flat. */
    val horizon: Float get() = degrees(atan2(up.x, up.y))

    /**
     * Magnetic heading in degrees from 0 to 360. It belongs to the top of a device that lies flat and to the back of
     * one that is upright, and turns smoothly from one into the other in between.
     */
    val heading: Float?
        get() {
            val north = north ?: return null
            val east = north cross up
            val ahead = Vector3(0f, up.z, -up.y)
            return degrees(atan2(ahead dot east, ahead dot north)).mod(360f)
        }

    /** Converts from the natural orientation of the device to a display that has [rotation], a [Surface] constant. */
    fun onDisplay(rotation: Int) = Attitude(up.onDisplay(rotation), north?.onDisplay(rotation))

    /** Moves towards [target] by the share that a low-pass filter allows for [seconds]. */
    fun approach(target: Attitude, seconds: Float): Attitude {
        val share = (seconds / (SMOOTHING_SECONDS + seconds)).coerceIn(0f, 1f)
        return Attitude(
            up = up.approach(target.up, share),
            north = if (north != null && target.north != null) north.approach(target.north, share) else target.north,
        )
    }

    private companion object {
        const val SMOOTHING_SECONDS = 0.15f
    }
}

private fun Vector3.approach(target: Vector3, share: Float): Vector3 =
    (this + (target - this) * share).normalized() ?: target

private fun Vector3.onDisplay(rotation: Int) = when (rotation) {
    Surface.ROTATION_90 -> Vector3(-y, x, z)
    Surface.ROTATION_180 -> Vector3(-x, -y, z)
    Surface.ROTATION_270 -> Vector3(y, -x, z)
    else -> this
}

private fun degrees(radians: Float): Float = Math.toDegrees(radians.toDouble()).toFloat()
