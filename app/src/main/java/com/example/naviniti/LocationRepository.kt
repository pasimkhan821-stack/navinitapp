package com.example.naviniti

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Looper
import com.google.android.gms.location.*
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocationRepository(private val context: Context) {

    companion object {
        const val GPS_INTERVAL_MS  = 1000L  // 1 second
        const val GPS_FASTEST_MS   = 500L
        const val GPS_MAX_ACCURACY = 100f   // Accept anything for first fix
    }

    private val ekf           = EKFLocationEngine()
    private val deadReckoning = DeadReckoningEngine()
    private val mapMatcher    = MapMatchingEngine()
    private val wifiEngine    = WiFiFingerprintEngine(context)

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val sensorManager       = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val _locationState = MutableStateFlow(LocationState())
    val locationState: StateFlow<LocationState> = _locationState.asStateFlow()

    private var isRunning = false

    @SuppressLint("MissingPermission")
    fun start() {
        if (isRunning) return
        isRunning = true
        mapMatcher.loadPaths(CampusPathNetwork.getAllSegments())
        startGPS()
        startSensors()
    }

    fun stop() {
        if (!isRunning) return
        isRunning = false
        fusedLocationClient.removeLocationUpdates(locationCallback)
        sensorManager.unregisterListener(sensorListener)
    }

    fun reset() {
        ekf.reset()
        stop()
    }

    // ─── GPS ──────────────────────────────────────────────────────

    private val locationRequest = LocationRequest.Builder(
        Priority.PRIORITY_HIGH_ACCURACY,
        GPS_INTERVAL_MS
    )
        .setMinUpdateIntervalMillis(GPS_FASTEST_MS)
        .setMaxUpdateDelayMillis(GPS_INTERVAL_MS)
        .setWaitForAccurateLocation(false)  // ← FIXED: don't wait forever
        .setMinUpdateDistanceMeters(0f)
        .build()

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return

            // Accept up to 100m — EKF handles filtering
            if (loc.accuracy > GPS_MAX_ACCURACY) return

            if (loc.hasSpeed() && loc.hasBearing()) {
                deadReckoning.syncBearingFromGPS(loc.bearing, loc.speed)
            }

            val ekfResult = ekf.updateWithGPS(
                lat            = loc.latitude,
                lng            = loc.longitude,
                accuracyMeters = loc.accuracy,
                speedMps       = if (loc.hasSpeed())   loc.speed   else 0f,
                bearingDeg     = if (loc.hasBearing()) loc.bearing else 0f,
                hasSpeed       = loc.hasSpeed(),
                hasBearing     = loc.hasBearing()
            )

            val (ekfX, ekfY) = ekf.latLngToENU(ekfResult.lat, ekfResult.lng)
            val matchResult   = mapMatcher.match(
                x           = ekfX,
                y           = ekfY,
                gpsAccuracy = loc.accuracy,
                speedMps    = ekfResult.speed
            )

            val finalLatLng = if (matchResult.matched) {
                val (lat, lng) = ekf.enuToLatLng(matchResult.x, matchResult.y)
                LatLng(lat, lng)
            } else {
                LatLng(ekfResult.lat, ekfResult.lng)
            }

            val wifiResult = wifiEngine.estimatePosition()
            val finalPosition = if (
                wifiResult != null &&
                wifiResult.confidence > 0.7 &&
                loc.accuracy > 10f
            ) {
                val (wLat, wLng) = ekf.enuToLatLng(wifiResult.x, wifiResult.y)
                LatLng(wLat, wLng)
            } else {
                finalLatLng
            }

            _locationState.value = _locationState.value.copy(
                position       = finalPosition,
                bearing        = ekfResult.bearing.toFloat(),
                speedMps       = ekfResult.speed.toFloat(),
                accuracyMeters = loc.accuracy,
                uncertainty    = ekfResult.uncertainty.toFloat(),
                isMapMatched   = matchResult.matched,
                distanceToPath = matchResult.distanceToPath.toFloat(),
                wifiConfidence = wifiResult?.confidence?.toFloat() ?: 0f,
                wifiLocation   = wifiResult?.bestMatchName ?: "",
                rawGpsPosition = LatLng(loc.latitude, loc.longitude),
                hasFirstFix    = true,  // ← GPS fired, show the map!
                positionSource = when {
                    wifiResult != null && wifiResult.confidence > 0.7 && loc.accuracy > 10f
                        -> PositionSource.WIFI
                    matchResult.matched -> PositionSource.MAP_MATCHED
                    else             -> PositionSource.GPS_EKF
                }
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGPS() {
        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    // ─── Sensors ──────────────────────────────────────────────────

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {

                Sensor.TYPE_ROTATION_VECTOR -> {
                    deadReckoning.onRotationVector(event.values)
                    ekf.updateBearingFromSensor(
                        bearingDeg  = deadReckoning.getCurrentBearing(),
                        varianceDeg = 25.0
                    )
                    _locationState.value = _locationState.value.copy(
                        bearing = deadReckoning.getCurrentBearing().toFloat()
                    )
                }

                Sensor.TYPE_ACCELEROMETER -> {
                    deadReckoning.onAccelerometer(event.values, event.timestamp)
                    val drState = deadReckoning.getState()

                    if (drState.stepDetected && ekf.isReady()) {
                        ekf.predict(0.5)
                        val (lat, lng) = ekf.getCurrentLatLng()
                        if (_locationState.value.hasFirstFix) {
                            _locationState.value = _locationState.value.copy(
                                position  = LatLng(lat, lng),
                                speedMps  = drState.estimatedSpeed.toFloat(),
                                stepCount = drState.stepCount
                            )
                        }
                    }

                    _locationState.value = _locationState.value.copy(
                        stepCount = drState.stepCount
                    )
                }

                Sensor.TYPE_GYROSCOPE -> {
                    deadReckoning.onGyroscope(event.values, event.timestamp)
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    private fun startSensors() {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let {
            sensorManager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
            sensorManager.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }
}

// ─── State & Enums ────────────────────────────────────────────────

data class LocationState(
    val position:       LatLng?        = null,
    val rawGpsPosition: LatLng?        = null,
    val bearing:        Float          = 0f,
    val speedMps:       Float          = 0f,
    val accuracyMeters: Float          = 0f,
    val uncertainty:    Float          = 0f,
    val isMapMatched:   Boolean        = false,
    val distanceToPath: Float          = 0f,
    val wifiConfidence: Float          = 0f,
    val wifiLocation:   String         = "",
    val stepCount:      Int            = 0,
    val hasFirstFix:    Boolean        = false,
    val positionSource: PositionSource = PositionSource.GPS_EKF
)

enum class PositionSource {
    GPS_EKF,
    MAP_MATCHED,
    WIFI
}