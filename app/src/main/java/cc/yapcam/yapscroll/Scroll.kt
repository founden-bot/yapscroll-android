package cc.yapcam.yapscroll

import kotlin.math.abs

/** Reading motion as a critically damped spring: a smooth start and stop, never past the reader's place. */
class Scroll {
    var value = 0f
        private set
    private var velocity = 0.0

    fun step(target: Float, smoothTime: Double, dt: Double): Float {
        if (dt <= 0) return value
        val omega = 2 / smoothTime
        val x = omega * dt
        val decay = 1 / (1 + x + 0.48 * x * x + 0.235 * x * x * x)
        val change = (value - target).toDouble()
        val temp = (velocity + omega * change) * dt
        velocity = (velocity - omega * temp) * decay
        var next = target + (change + temp) * decay
        if ((target - value > 0) == (next > target)) { next = target.toDouble(); velocity = 0.0 }
        value = next.toFloat()
        return value
    }

    fun snap(to: Float) { value = to; velocity = 0.0 }

    fun settled(target: Float) = abs(target - value) < 0.5f && abs(velocity) < 2
}
