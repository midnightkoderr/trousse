package com.trousse.sensors

import android.view.Surface
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AttitudeTest {
    private val flat = Vector3(0f, 0f, 1f)
    private val upright = Vector3(0f, 1f, 0f)

    private fun sine(degrees: Double) = sin(Math.toRadians(degrees)).toFloat()

    private fun cosine(degrees: Double) = cos(Math.toRadians(degrees)).toFloat()

    @Test
    fun `measures the incline of both axes`() {
        val level = Attitude(flat, north = null)
        assertEquals(0f, level.inclineX, 0.01f)
        assertEquals(0f, level.inclineY, 0.01f)
        assertFalse(level.isUpright)

        val rightSideUp = Attitude(Vector3(sine(10.0), 0f, cosine(10.0)), north = null)
        assertEquals(10f, rightSideUp.inclineX, 0.01f)
        assertEquals(0f, rightSideUp.inclineY, 0.01f)
    }

    @Test
    fun `measures the horizon of an upright device`() {
        assertTrue(Attitude(upright, north = null).isUpright)
        assertEquals(0f, Attitude(upright, north = null).horizon, 0.01f)
        assertEquals(5f, Attitude(Vector3(sine(5.0), cosine(5.0), 0f), north = null).horizon, 0.01f)
        assertEquals(90f, Attitude(Vector3(1f, 0f, 0f), north = null).horizon, 0.01f)
    }

    @Test
    fun `measures the heading of a flat device`() {
        assertEquals(0f, Attitude(flat, north = Vector3(0f, 1f, 0f)).heading!!, 0.01f)
        // North is to the left of a device that points east
        assertEquals(90f, Attitude(flat, north = Vector3(-1f, 0f, 0f)).heading!!, 0.01f)
        assertEquals(270f, Attitude(flat, north = Vector3(1f, 0f, 0f)).heading!!, 0.01f)
        assertNull(Attitude(flat, north = null).heading)
    }

    @Test
    fun `measures the heading of the back of an upright device`() {
        assertEquals(0f, Attitude(upright, north = Vector3(0f, 0f, -1f)).heading!!, 0.01f)
        assertEquals(90f, Attitude(upright, north = Vector3(-1f, 0f, 0f)).heading!!, 0.01f)
    }

    @Test
    fun `follows the rotation of the display`() {
        // Turned counterclockwise, the right side of the device is on top
        val turned = Attitude(Vector3(1f, 0f, 0f), north = null)
        assertEquals(upright, turned.onDisplay(Surface.ROTATION_90).up.positiveZeros())
        assertEquals(turned, turned.onDisplay(Surface.ROTATION_0))
        val other = Attitude(Vector3(-1f, 0f, 0f), north = null)
        assertEquals(upright, other.onDisplay(Surface.ROTATION_270).up.positiveZeros())
    }

    @Test
    fun `smooths towards the target`() {
        val start = Attitude(flat, north = Vector3(0f, 1f, 0f))
        val target = Attitude(Vector3(sine(10.0), 0f, cosine(10.0)), north = Vector3(0f, 1f, 0f))
        val step = start.approach(target, seconds = 0.02f)
        assertTrue(step.inclineX > 0f && step.inclineX < 5f)
        assertEquals(1f, step.up.length, 0.001f)

        val settled = generateSequence(start) { it.approach(target, seconds = 0.02f) }.elementAt(200)
        assertEquals(10f, settled.inclineX, 0.01f)
    }

    /** Data classes tell 0 and -0 apart. */
    private fun Vector3.positiveZeros() = Vector3(x + 0f, y + 0f, z + 0f)
}
