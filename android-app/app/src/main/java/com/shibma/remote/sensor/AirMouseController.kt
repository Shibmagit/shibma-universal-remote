package com.shibma.remote.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Pure math helpers for tilt-invariant Air Mouse wrist projection, deadzone shaping,
 * tremor rejection, and non-linear acceleration. Kept Android-free for fast JVM unit tests.
 */
object AirMouseMath {
    data class ProjectionResult(
        val deltaX: Float,
        val deltaY: Float,
        val normVx: Float,
        val normVy: Float
    )

    fun projectGyroToDelta(
        gx: Float,
        gy: Float,
        gz: Float,
        gravityX: Float,
        gravityY: Float,
        gravityZ: Float,
        hasGravity: Boolean,
        dtSeconds: Float,
        sensitivity: Float,
        deadzoneRadPerSec: Float,
        invertY: Boolean
    ): ProjectionResult {
        if (dtSeconds <= 0f || dtSeconds > 0.25f) {
            return ProjectionResult(0f, 0f, 0f, 0f)
        }

        val omegaYaw: Float
        val omegaPitch: Float

        val gLen = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
        if (hasGravity && gLen > 0.5f) {
            val ux = gravityX / gLen
            val uy = gravityY / gLen
            val uz = gravityZ / gLen

            // Phone +X axis projected perpendicular to world-up u gives horizontal pitch axis.
            var rx = 1f - ux * ux
            var ry = -ux * uy
            var rz = -ux * uz
            val rLen = sqrt(rx * rx + ry * ry + rz * rz)
            if (rLen > 0.25f) {
                rx /= rLen
                ry /= rLen
                rz /= rLen
            } else {
                rx = 1f
                ry = 0f
                rz = 0f
            }

            // Turning phone top to the right = clockwise around world-up u (negative dot).
            omegaYaw = -(gx * ux + gy * uy + gz * uz)
            // Raising top off flat surface / aiming higher = positive around horizontal right.
            val rawPitch = -(gx * rx + gy * ry + gz * rz)
            omegaPitch = if (invertY) -rawPitch else rawPitch
        } else {
            omegaYaw = -(gz * 0.85f + gy * 0.52f)
            omegaPitch = if (invertY) gx else -gx
        }

        val mag = hypot(omegaYaw, omegaPitch)
        if (mag <= deadzoneRadPerSec || mag <= 1e-5f) {
            return ProjectionResult(0f, 0f, 0f, 0f)
        }

        // Smooth radial ramp above deadzone avoids sudden jump on small wrist adjustments.
        val activeMag = mag - deadzoneRadPerSec
        val uxRate = omegaYaw / mag
        val uyRate = omegaPitch / mag

        val curveGain = 1f + min(2.3f, activeMag * 0.62f)
        val pxPerRad = 460f * sensitivity.coerceIn(0.4f, 4.5f) * curveGain
        val dx = uxRate * activeMag * dtSeconds * pxPerRad
        val dy = uyRate * activeMag * dtSeconds * pxPerRad

        val normVx = (uxRate * min(1f, activeMag / 2.2f)).coerceIn(-1f, 1f)
        val normVy = (uyRate * min(1f, activeMag / 2.2f)).coerceIn(-1f, 1f)
        return ProjectionResult(dx, dy, normVx, normVy)
    }

    fun wrapAngleDelta(delta: Float): Float {
        var d = delta
        val twoPi = (2.0 * PI).toFloat()
        while (d > PI.toFloat()) d -= twoPi
        while (d < -PI.toFloat()) d += twoPi
        return d
    }
}

data class AirMouseStatus(
    val active: Boolean = false,
    val paused: Boolean = false,
    val supported: Boolean = true,
    val usingRotationFallback: Boolean = false,
    val reticleX: Float = 0f,
    val reticleY: Float = 0f
)

/**
 * Hardware Gyroscope / Rotation-Vector Air Mouse sensor driver.
 * Automatically unregisters all listeners on stop() / pause to preserve battery.
 */
class AirMouseController(context: Context) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val gyroSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val isSupported: Boolean = gyroSensor != null || rotationSensor != null
    val hasGyroscope: Boolean = gyroSensor != null

    private val _status = MutableStateFlow(
        AirMouseStatus(
            supported = isSupported,
            usingRotationFallback = gyroSensor == null && rotationSensor != null
        )
    )
    val status: StateFlow<AirMouseStatus> = _status.asStateFlow()

    private var onDeltaCallback: ((dx: Int, dy: Int, rawDx: Float, rawDy: Float) -> Unit)? = null
    private var paused = false
    private var sensitivity = 1.6f
    private var smoothing = 0.28f
    private var deadzone = 0.03f
    private var invertY = false

    private var lastTimestampNs = 0L
    private var gravX = 0f
    private var gravY = 0f
    private var gravZ = 9.81f
    private var hasGravity = false

    private var biasX = 0f
    private var biasY = 0f
    private var biasZ = 0f
    private var smoothDx = 0f
    private var smoothDy = 0f
    private var carryX = 0f
    private var carryY = 0f
    private var clickStabilizeUntilNs = 0L

    private var prevRotYaw = 0f
    private var prevRotPitch = 0f
    private var hasPrevRot = false
    private val rotMatrix = FloatArray(9)
    private val rotAngles = FloatArray(3)

    fun updateTuning(
        sensitivity: Float,
        smoothing: Float,
        deadzone: Float,
        invertY: Boolean
    ) {
        this.sensitivity = sensitivity
        this.smoothing = smoothing.coerceIn(0f, 0.78f)
        this.deadzone = deadzone.coerceIn(0.01f, 0.12f)
        this.invertY = invertY
    }

    fun start(onDelta: (dx: Int, dy: Int, rawDx: Float, rawDy: Float) -> Unit): Boolean {
        if (!isSupported) {
            _status.value = AirMouseStatus(active = false, paused = false, supported = false)
            return false
        }
        onDeltaCallback = onDelta
        if (_status.value.active) return true

        resetTrackingState()
        paused = false
        gyroSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            accelSensor?.let { acc ->
                sensorManager.registerListener(this, acc, SensorManager.SENSOR_DELAY_UI)
            }
        } ?: rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }

        _status.value = AirMouseStatus(
            active = true,
            paused = false,
            supported = true,
            usingRotationFallback = gyroSensor == null
        )
        return true
    }

    fun stop() {
        sensorManager.unregisterListener(this)
        onDeltaCallback = null
        resetTrackingState()
        _status.value = AirMouseStatus(
            active = false,
            paused = false,
            supported = isSupported,
            usingRotationFallback = gyroSensor == null && rotationSensor != null
        )
    }

    fun setPaused(shouldPause: Boolean) {
        paused = shouldPause
        if (shouldPause) {
            smoothDx = 0f
            smoothDy = 0f
            carryX = 0f
            carryY = 0f
        } else {
            lastTimestampNs = 0L
            hasPrevRot = false
        }
        _status.value = _status.value.copy(
            paused = paused,
            reticleX = if (paused) 0f else _status.value.reticleX,
            reticleY = if (paused) 0f else _status.value.reticleY
        )
    }

    fun togglePaused(): Boolean {
        setPaused(!paused)
        return paused
    }

    fun recenter() {
        smoothDx = 0f
        smoothDy = 0f
        carryX = 0f
        carryY = 0f
        lastTimestampNs = 0L
        hasPrevRot = false
        _status.value = _status.value.copy(reticleX = 0f, reticleY = 0f)
    }

    /** Temporarily freezes tiny thumb-tap jitter for 85ms when pressing Click. */
    fun stabilizeForClick() {
        clickStabilizeUntilNs = System.nanoTime() + 85_000_000L
        smoothDx = 0f
        smoothDy = 0f
        carryX = 0f
        carryY = 0f
    }

    private fun resetTrackingState() {
        lastTimestampNs = 0L
        smoothDx = 0f
        smoothDy = 0f
        carryX = 0f
        carryY = 0f
        hasPrevRot = false
        clickStabilizeUntilNs = 0L
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val alpha = 0.14f
                if (!hasGravity) {
                    gravX = event.values[0]
                    gravY = event.values[1]
                    gravZ = event.values[2]
                    hasGravity = true
                } else {
                    gravX += alpha * (event.values[0] - gravX)
                    gravY += alpha * (event.values[1] - gravY)
                    gravZ += alpha * (event.values[2] - gravZ)
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                if (paused) return
                val ts = event.timestamp
                if (ts < clickStabilizeUntilNs) {
                    lastTimestampNs = ts
                    return
                }
                if (lastTimestampNs == 0L) {
                    lastTimestampNs = ts
                    return
                }
                val dt = (ts - lastTimestampNs) / 1_000_000_000f
                lastTimestampNs = ts

                val rawGx = event.values[0]
                val rawGy = event.values[1]
                val rawGz = event.values[2]

                // Slowly cancel stationary gyroscope bias drift
                if (abs(rawGx) < 0.055f && abs(rawGy) < 0.055f && abs(rawGz) < 0.055f) {
                    biasX = biasX * 0.96f + rawGx * 0.04f
                    biasY = biasY * 0.96f + rawGy * 0.04f
                    biasZ = biasZ * 0.96f + rawGz * 0.04f
                }

                emitProjectedRates(rawGx - biasX, rawGy - biasY, rawGz - biasZ, dt)
            }

            Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (paused || gyroSensor != null) return
                val ts = event.timestamp
                if (ts < clickStabilizeUntilNs) {
                    lastTimestampNs = ts
                    hasPrevRot = false
                    return
                }
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                SensorManager.getOrientation(rotMatrix, rotAngles)
                val yaw = rotAngles[0]
                val pitch = rotAngles[1]
                if (!hasPrevRot || lastTimestampNs == 0L) {
                    prevRotYaw = yaw
                    prevRotPitch = pitch
                    lastTimestampNs = ts
                    hasPrevRot = true
                    return
                }
                val dt = (ts - lastTimestampNs) / 1_000_000_000f
                lastTimestampNs = ts
                if (dt <= 0f || dt > 0.25f) return

                val dYaw = AirMouseMath.wrapAngleDelta(yaw - prevRotYaw) / dt
                val dPitch = AirMouseMath.wrapAngleDelta(pitch - prevRotPitch) / dt
                prevRotYaw = yaw
                prevRotPitch = pitch

                val res = AirMouseMath.projectGyroToDelta(
                    gx = dPitch,
                    gy = 0f,
                    gz = -dYaw,
                    gravityX = 0f,
                    gravityY = 0f,
                    gravityZ = 9.81f,
                    hasGravity = true,
                    dtSeconds = dt,
                    sensitivity = sensitivity,
                    deadzoneRadPerSec = deadzone,
                    invertY = invertY
                )
                dispatchDelta(res)
            }
        }
    }

    private fun emitProjectedRates(gx: Float, gy: Float, gz: Float, dt: Float) {
        val res = AirMouseMath.projectGyroToDelta(
            gx = gx,
            gy = gy,
            gz = gz,
            gravityX = gravX,
            gravityY = gravY,
            gravityZ = gravZ,
            hasGravity = hasGravity,
            dtSeconds = dt,
            sensitivity = sensitivity,
            deadzoneRadPerSec = deadzone,
            invertY = invertY
        )
        dispatchDelta(res)
    }

    private fun dispatchDelta(res: AirMouseMath.ProjectionResult) {
        val keep = smoothing
        smoothDx = smoothDx * keep + res.deltaX * (1f - keep)
        smoothDy = smoothDy * keep + res.deltaY * (1f - keep)

        val currentStatus = _status.value
        val rx = (currentStatus.reticleX * 0.72f + res.normVx * 0.28f).coerceIn(-1f, 1f)
        val ry = (currentStatus.reticleY * 0.72f + res.normVy * 0.28f).coerceIn(-1f, 1f)
        if (abs(rx - currentStatus.reticleX) > 0.02f || abs(ry - currentStatus.reticleY) > 0.02f) {
            _status.value = currentStatus.copy(reticleX = rx, reticleY = ry)
        }

        if (abs(smoothDx) < 0.02f && abs(smoothDy) < 0.02f) return

        carryX += smoothDx
        carryY += smoothDy
        val ix = carryX.toInt()
        val iy = carryY.toInt()
        carryX -= ix
        carryY -= iy

        onDeltaCallback?.invoke(ix, iy, smoothDx, smoothDy)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
