package ie.griffith.marioplan.sensor

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.sqrt

// Listens to the accelerometer and calls onShake() when the phone is shaken.
// onForce() reports the current force all the time (used for the power bar).
class ShakeDetector(
    private val onShake: () -> Unit,
    private val onForce: (Float) -> Unit = {}
) : SensorEventListener {

    // Time of the last accepted shake, used so one shake is not counted many times.
    private var lastShakeTime = 0L
    // A new shake is only accepted after the phone was calm again.
    private var armed = true
    // Called by Android every time the accelerometer has new values.
    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        // Total acceleration of the phone. When it lies still this is about 9.8 (gravity),
        // so we subtract gravity to get only the force of the movement.
        val force = abs(sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH)
        onForce(force)

        if (force < CALM_THRESHOLD) {
            armed = true
        }

        val now = System.currentTimeMillis()
        if (abs(force) > SHAKE_THRESHOLD && now - lastShakeTime > SHAKE_GAP_MS) {
            armed = false
            lastShakeTime = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    companion object {
        // How hard the shake must be (m/s²). Lower = more sensitive.
        private const val SHAKE_THRESHOLD = 8f
        // The force must fall below this before the next shake counts.
        private const val CALM_THRESHOLD = 2f
        // Minimum time between two shakes in milliseconds.
        private const val SHAKE_GAP_MS = 900L
    }
}