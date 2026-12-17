package com.example.naviniti

import android.hardware.SensorManager
import kotlin.math.*

/**
 * Dead Reckoning Engine
 * Runs at sensor rate (50-100Hz)
 * Predicts position between GPS fixes using accelerometer + gyroscope
 * Feeds prediction into EKF
 */
class DeadReckoningEngine {

    companion object {
        // Step detection thresholds
        const val STEP_THRESHOLD_HIGH   = 12.0  // m/s² — peak of step
        const val STEP_THRESHOLD_LOW    = 8.0   // m/s² — valley of step
        const val STEP_LENGTH_METERS    = 0.75  // Average step length
        const val MIN_STEP_INTERVAL_MS  = 250L  // Minimum time between steps (~240 bpm max)
        const val MAX_STEP_INTERVAL_MS  = 2000L // Maximum time between steps

        // Gravity filter
        const val GRAVITY_ALPHA = 0.8f  // Low-pass filter coefficient

        // Gyro threshold — ignore tiny noise
        const val GYRO_NOISE_THRESHOLD = 0.02f  // rad/s
    }

    // ─── Accelerometer State ──────────────────────────────────────
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 9.81f

    private var linearAccelMagnitude = 0.0
    private var prevAccelMagnitude   = 0.0

    // Step detection state machine
    private var stepState        = StepState.WAITING_FOR_PEAK
    private var lastStepTime     = 0L
    private var stepCount        = 0
    private var stepDetectedFlag = false

    // ─── Gyroscope State ──────────────────────────────────────────
    private var currentBearing    = 0.0  // degrees, maintained by gyro integration
    private var lastGyroTime      = 0L
    private var gyroInitialized   = false

    // ─── Speed Estimation ─────────────────────────────────────────
    private var estimatedSpeed    = 0.0  // m/s
    private var lastStepSpeeds    = ArrayDeque<Double>(5)

    // ─── Public API ───────────────────────────────────────────────

    /**
     * Process accelerometer data
     * Call from SensorEventListener at SENSOR_DELAY_GAME
     */
    fun onAccelerometer(values: FloatArray, timestamp: Long) {
        // ── Separate gravity using low-pass filter ──
        gravityX = GRAVITY_ALPHA * gravityX + (1 - GRAVITY_ALPHA) * values[0]
        gravityY = GRAVITY_ALPHA * gravityY + (1 - GRAVITY_ALPHA) * values[1]
        gravityZ = GRAVITY_ALPHA * gravityZ + (1 - GRAVITY_ALPHA) * values[2]

        // Linear acceleration = total - gravity
        val linX = values[0] - gravityX
        val linY = values[1] - gravityY
        val linZ = values[2] - gravityZ

        // Magnitude of linear acceleration
        prevAccelMagnitude   = linearAccelMagnitude
        linearAccelMagnitude = sqrt(
            (linX * linX + linY * linY + linZ * linZ).toDouble()
        )

        // ── Step detection state machine ──
        detectStep(timestamp)
    }

    /**
     * Process gyroscope data
     * Call from SensorEventListener at SENSOR_DELAY_GAME
     */
    fun onGyroscope(values: FloatArray, timestamp: Long) {
        val currentTime = System.currentTimeMillis()

        if (!gyroInitialized) {
            lastGyroTime    = currentTime
            gyroInitialized = true
            return
        }

        val dt = (currentTime - lastGyroTime) / 1000f
        lastGyroTime = currentTime

        if (dt <= 0 || dt > 1.0f) return  // Skip bad deltas

        // Z-axis is yaw (rotation around vertical axis)
        val yawRate = values[2]  // rad/s

        // Only integrate if above noise threshold
        if (abs(yawRate) > GYRO_NOISE_THRESHOLD) {
            val bearingChangeDeg = Math.toDegrees(yawRate * dt.toDouble())
            currentBearing = normalizeBearing(currentBearing + bearingChangeDeg)
        }
    }

    /**
     * Process rotation vector (compass + gyro fused by Android)
     * More accurate than raw gyro alone
     * Call from SensorEventListener
     */
    fun onRotationVector(values: FloatArray) {
        val rotationMatrix = FloatArray(9)
        val orientation    = FloatArray(3)

        SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
        SensorManager.getOrientation(rotationMatrix, orientation)

        // orientation[0] = azimuth (yaw) in radians
        val azimuthDeg = Math.toDegrees(orientation[0].toDouble())
        currentBearing = normalizeBearing(azimuthDeg)
    }

    /**
     * Get current dead reckoning state
     * Call this to feed into EKF predict step
     */
    fun getState(): DeadReckoningState {
        val stepConsumed = stepDetectedFlag
        stepDetectedFlag = false  // Consume the flag

        return DeadReckoningState(
            bearing         = currentBearing,
            estimatedSpeed  = estimatedSpeed,
            stepDetected    = stepConsumed,
            stepCount       = stepCount,
            accelMagnitude  = linearAccelMagnitude
        )
    }

    /**
     * Sync bearing from GPS when moving fast — keeps gyro drift in check
     */
    fun syncBearingFromGPS(gpsBearing: Float, gpsSpeed: Float) {
        if (gpsSpeed > 1.5f) {
            // Strong GPS signal while moving — trust GPS bearing fully
            currentBearing = gpsBearing.toDouble()
        } else if (gpsSpeed > 0.5f) {
            // Blend: weight GPS by speed confidence
            val gpsWeight = (gpsSpeed / 1.5f).toDouble().coerceIn(0.0, 1.0)
            val gyroWeight = 1.0 - gpsWeight

            // Circular blend
            val gpsRad  = Math.toRadians(gpsBearing.toDouble())
            val gyroRad = Math.toRadians(currentBearing)

            val blendedSin = gpsWeight * sin(gpsRad) + gyroWeight * sin(gyroRad)
            val blendedCos = gpsWeight * cos(gpsRad) + gyroWeight * cos(gyroRad)

            currentBearing = normalizeBearing(Math.toDegrees(atan2(blendedSin, blendedCos)))
        }
        // Below 0.5 m/s — keep gyro bearing, GPS bearing unreliable
    }

    fun getStepCount(): Int = stepCount
    fun getCurrentBearing(): Double = currentBearing
    fun getEstimatedSpeed(): Double = estimatedSpeed

    // ─── Private Step Detection ───────────────────────────────────

    private fun detectStep(timestamp: Long) {
        val currentTime = System.currentTimeMillis()

        when (stepState) {
            StepState.WAITING_FOR_PEAK -> {
                // Looking for acceleration peak (foot pushing off ground)
                if (linearAccelMagnitude > STEP_THRESHOLD_HIGH &&
                    linearAccelMagnitude > prevAccelMagnitude
                ) {
                    stepState = StepState.WAITING_FOR_VALLEY
                }
            }

            StepState.WAITING_FOR_VALLEY -> {
                // Looking for acceleration valley (foot landing)
                if (linearAccelMagnitude < STEP_THRESHOLD_LOW &&
                    linearAccelMagnitude < prevAccelMagnitude
                ) {
                    val timeSinceLastStep = currentTime - lastStepTime

                    if (timeSinceLastStep > MIN_STEP_INTERVAL_MS) {
                        // Valid step detected!
                        onStepDetected(currentTime, timeSinceLastStep)
                    }

                    stepState = StepState.WAITING_FOR_PEAK
                }
            }
        }

        // If no step for too long, speed drops to zero
        if (currentTime - lastStepTime > MAX_STEP_INTERVAL_MS && lastStepTime > 0) {
            estimatedSpeed = 0.0
        }
    }

    private fun onStepDetected(currentTime: Long, intervalMs: Long) {
        stepCount++
        stepDetectedFlag = true
        lastStepTime     = currentTime

        // Estimate speed from step cadence
        // Speed = step_length / step_interval
        val stepInterval = intervalMs / 1000.0  // seconds
        val instantSpeed = STEP_LENGTH_METERS / stepInterval

        // Smooth speed over last 5 steps
        lastStepSpeeds.addLast(instantSpeed)
        if (lastStepSpeeds.size > 5) lastStepSpeeds.removeFirst()

        estimatedSpeed = lastStepSpeeds.average()
    }

    private fun normalizeBearing(bearing: Double): Double {
        var b = bearing
        while (b < 0)    b += 360.0
        while (b >= 360) b -= 360.0
        return b
    }

    // ─── Step State Machine ───────────────────────────────────────

    private enum class StepState {
        WAITING_FOR_PEAK,
        WAITING_FOR_VALLEY
    }
}

// ─── State Data Class ─────────────────────────────────────────────

data class DeadReckoningState(
    val bearing:        Double,   // degrees 0-360
    val estimatedSpeed: Double,   // m/s from step detection
    val stepDetected:   Boolean,  // true for one frame when step occurs
    val stepCount:      Int,      // total steps since start
    val accelMagnitude: Double    // raw accel magnitude for debugging
)