package com.example.naviniti

import kotlin.math.*

/**
 * Extended Kalman Filter for location tracking
 * State vector: [x, y, speed, bearing]
 * Works in local ENU (East-North-Up) coordinate frame in meters
 * Origin point: Campus center (15.8176, 78.0408)
 */
class EKFLocationEngine {

    companion object {
        // Campus center as ENU origin
        const val ORIGIN_LAT = 15.76154402641318
        const val ORIGIN_LNG = 78.03920708073113

        // Earth radius in meters
        const val EARTH_RADIUS = 6371000.0

        // Process noise — tuned for walking speed
        const val PROCESS_NOISE_POSITION = 0.1    // meters²
        const val PROCESS_NOISE_SPEED    = 0.5    // m/s²
        const val PROCESS_NOISE_BEARING  = 5.0    // degrees²

        // Measurement noise
        const val MIN_VARIANCE = 0.01  // Prevents filter from becoming overconfident
    }

    // State vector [x_meters, y_meters, speed_m/s, bearing_degrees]
    private var stateX      = 0.0  // East offset from origin in meters
    private var stateY      = 0.0  // North offset from origin in meters
    private var stateSpeed  = 0.0  // Speed in m/s
    private var stateBearing = 0.0 // Bearing in degrees

    // State covariance matrix (4x4) — flattened to 16 values
    // P[i][j] = covariance between state[i] and state[j]
    private var P = Array(4) { i -> DoubleArray(4) { j -> if (i == j) 1000.0 else 0.0 } }

    private var isInitialized = false
    private var lastPredictTime = 0L

    // ─── Public API ───────────────────────────────────────────────

    /**
     * Call this every time GPS gives a new location fix
     */
    fun updateWithGPS(
        lat: Double,
        lng: Double,
        accuracyMeters: Float,
        speedMps: Float,
        bearingDeg: Float,
        hasSpeed: Boolean,
        hasBearing: Boolean
    ): EKFResult {
        val currentTime = System.currentTimeMillis()

        // Convert GPS to local ENU meters
        val (measX, measY) = latLngToENU(lat, lng)

        if (!isInitialized) {
            // First fix — initialize state
            stateX       = measX
            stateY       = measY
            stateSpeed   = if (hasSpeed) speedMps.toDouble() else 0.0
            stateBearing = if (hasBearing) bearingDeg.toDouble() else 0.0

            val initVariance = (accuracyMeters * accuracyMeters).toDouble()
            P = Array(4) { i ->
                DoubleArray(4) { j ->
                    when {
                        i == 0 && j == 0 -> initVariance
                        i == 1 && j == 1 -> initVariance
                        i == 2 && j == 2 -> 1.0
                        i == 3 && j == 3 -> 100.0
                        else -> 0.0
                    }
                }
            }

            isInitialized = true
            lastPredictTime = currentTime
            return buildResult()
        }

        // ── Predict step ──
        val dtSeconds = (currentTime - lastPredictTime) / 1000.0
        lastPredictTime = currentTime
        predict(dtSeconds)

        // ── Update step with position measurement ──
        val measurementVariance = (accuracyMeters * accuracyMeters).toDouble()
            .coerceAtLeast(1.0)  // Minimum 1m² variance

        updatePosition(measX, measY, measurementVariance)

        // ── Update speed if available ──
        if (hasSpeed) {
            updateSpeed(speedMps.toDouble(), 0.25) // 0.5m/s std dev
        }

        // ── Update bearing if moving ──
        if (hasBearing && stateSpeed > 0.5) {
            updateBearing(bearingDeg.toDouble(), 100.0) // ~10 degree std dev
        }

        return buildResult()
    }

    /**
     * Call this at sensor rate (50-100Hz) to predict position between GPS fixes
     * Uses dead reckoning with current speed and bearing
     */
    fun predict(dtSeconds: Double) {
        if (!isInitialized || dtSeconds <= 0) return

        val bearingRad = Math.toRadians(stateBearing)

        // State transition — move based on current speed and bearing
        val dx = stateSpeed * sin(bearingRad) * dtSeconds
        val dy = stateSpeed * cos(bearingRad) * dtSeconds

        stateX += dx
        stateY += dy
        // Speed and bearing propagate unchanged (constant velocity model)

        // ── Increase uncertainty over time (process noise) ──
        val speedFactor = 1.0 + stateSpeed * 0.1

        P[0][0] += PROCESS_NOISE_POSITION * dtSeconds * speedFactor
        P[1][1] += PROCESS_NOISE_POSITION * dtSeconds * speedFactor
        P[2][2] += PROCESS_NOISE_SPEED    * dtSeconds
        P[3][3] += PROCESS_NOISE_BEARING  * dtSeconds

        // Cross-covariance between position and speed
        P[0][2] += PROCESS_NOISE_POSITION * dtSeconds * sin(bearingRad)
        P[1][2] += PROCESS_NOISE_POSITION * dtSeconds * cos(bearingRad)
        P[2][0] = P[0][2]
        P[2][1] = P[1][2]
    }

    /**
     * Update bearing from sensor fusion (compass/gyro)
     * Call this at sensor rate
     */
    fun updateBearingFromSensor(bearingDeg: Double, varianceDeg: Double = 25.0) {
        if (!isInitialized) return
        updateBearing(bearingDeg, varianceDeg)
    }

    /**
     * Get current estimated position as LatLng
     */
    fun getCurrentLatLng(): Pair<Double, Double> {
        return enuToLatLng(stateX, stateY)
    }

    fun getCurrentSpeed(): Double = stateSpeed
    fun getCurrentBearing(): Double = stateBearing
    fun getPositionUncertainty(): Double = sqrt(P[0][0] + P[1][1])
    fun isReady(): Boolean = isInitialized

    fun reset() {
        isInitialized = false
        stateX = 0.0
        stateY = 0.0
        stateSpeed = 0.0
        stateBearing = 0.0
        P = Array(4) { i -> DoubleArray(4) { j -> if (i == j) 1000.0 else 0.0 } }
    }

    // ─── Private Kalman Steps ─────────────────────────────────────

    private fun updatePosition(measX: Double, measY: Double, variance: Double) {
        // Innovation (measurement residual)
        val innX = measX - stateX
        val innY = measY - stateY

        // Innovation covariance S = H*P*H' + R
        // H = [1 0 0 0; 0 1 0 0] for position measurement
        val Sxx = P[0][0] + variance
        val Syy = P[1][1] + variance

        // Kalman gain K = P*H' * S^-1
        val Kx0 = P[0][0] / Sxx
        val Kx1 = P[1][1] / Syy
        val Ky0 = P[0][0] / Sxx
        val Ky1 = P[1][1] / Syy
        val Ks0 = P[2][0] / Sxx
        val Ks1 = P[2][1] / Syy
        val Kb0 = P[3][0] / Sxx
        val Kb1 = P[3][1] / Syy

        // State update
        stateX       += Kx0 * innX + Kx1 * innY
        stateY       += Ky0 * innX + Ky1 * innY
        stateSpeed   += Ks0 * innX + Ks1 * innY
        stateBearing += Kb0 * innX + Kb1 * innY

        // Covariance update P = (I - K*H) * P
        P[0][0] = (1 - Kx0) * P[0][0]
        P[1][1] = (1 - Kx1) * P[1][1]
        P[2][2] = max(P[2][2] - Ks0 * P[0][2] - Ks1 * P[1][2], MIN_VARIANCE)
        P[3][3] = max(P[3][3] - Kb0 * P[0][3] - Kb1 * P[1][3], MIN_VARIANCE)

        // Normalize bearing
        stateBearing = normalizeBearing(stateBearing)

        // Speed can't be negative
        stateSpeed = stateSpeed.coerceAtLeast(0.0)
    }

    private fun updateSpeed(measSpeed: Double, stdDev: Double) {
        val variance = stdDev * stdDev
        val S = P[2][2] + variance
        val K = P[2][2] / S

        val innovation = measSpeed - stateSpeed
        stateSpeed   += K * innovation
        stateSpeed    = stateSpeed.coerceAtLeast(0.0)
        P[2][2]       = max((1 - K) * P[2][2], MIN_VARIANCE)
    }

    private fun updateBearing(measBearing: Double, varianceDeg: Double) {
        val S = P[3][3] + varianceDeg
        val K = P[3][3] / S

        // Handle circular bearing correctly — shortest angle difference
        var innovation = measBearing - stateBearing
        while (innovation > 180)  innovation -= 360
        while (innovation < -180) innovation += 360

        stateBearing  = normalizeBearing(stateBearing + K * innovation)
        P[3][3]       = max((1 - K) * P[3][3], MIN_VARIANCE)
    }

    // ─── Coordinate Conversion ────────────────────────────────────

    /**
     * Convert LatLng to local ENU meters relative to campus origin
     */
    fun latLngToENU(lat: Double, lng: Double): Pair<Double, Double> {
        val dLat = Math.toRadians(lat - ORIGIN_LAT)
        val dLng = Math.toRadians(lng - ORIGIN_LNG)
        val originLatRad = Math.toRadians(ORIGIN_LAT)

        val x = EARTH_RADIUS * dLng * cos(originLatRad)  // East
        val y = EARTH_RADIUS * dLat                       // North

        return Pair(x, y)
    }

    /**
     * Convert local ENU meters back to LatLng
     */
    fun enuToLatLng(x: Double, y: Double): Pair<Double, Double> {
        val originLatRad = Math.toRadians(ORIGIN_LAT)

        val lat = ORIGIN_LAT + Math.toDegrees(y / EARTH_RADIUS)
        val lng = ORIGIN_LNG + Math.toDegrees(x / (EARTH_RADIUS * cos(originLatRad)))

        return Pair(lat, lng)
    }

    private fun normalizeBearing(bearing: Double): Double {
        var b = bearing
        while (b < 0)   b += 360.0
        while (b >= 360) b -= 360.0
        return b
    }

    private fun buildResult(): EKFResult {
        val (lat, lng) = enuToLatLng(stateX, stateY)
        return EKFResult(
            lat          = lat,
            lng          = lng,
            speed        = stateSpeed,
            bearing      = stateBearing,
            uncertainty  = getPositionUncertainty()
        )
    }
}

// ─── Result Data Class ────────────────────────────────────────────

data class EKFResult(
    val lat:         Double,
    val lng:         Double,
    val speed:       Double,  // m/s
    val bearing:     Double,  // degrees 0-360
    val uncertainty: Double   // estimated position error in meters
)