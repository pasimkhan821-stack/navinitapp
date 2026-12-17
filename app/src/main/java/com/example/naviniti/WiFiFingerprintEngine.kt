package com.example.naviniti

import android.content.Context
import android.net.wifi.WifiManager
import kotlin.math.*

/**
 * WiFi Fingerprint Engine
 * Provides indoor positioning by matching WiFi signal patterns
 *
 * HOW IT WORKS:
 * 1. You walk around campus once and record WiFi signals at known locations
 * 2. This builds a "radio map" stored in WiFiFingerprintDatabase
 * 3. At runtime, we scan current WiFi signals and find the closest match
 * 4. This gives 2-5m accuracy indoors where GPS fails completely
 *
 * HOW TO COLLECT FINGERPRINTS:
 * - Enable collection mode by calling startCollection()
 * - Walk to a known spot, stand still 5 seconds, call recordFingerprint()
 * - Repeat for every 5-10 meters across your campus
 * - Call stopCollection() when done
 */
class WiFiFingerprintEngine(context: Context) {

    companion object {
        // Maximum distance for a WiFi match to be considered valid
        const val MAX_MATCH_DISTANCE   = 50.0   // meters
        const val MIN_APS_FOR_MATCH    = 2       // Need at least 2 APs to match
        const val SIGNAL_WEIGHT_FACTOR = 0.1     // Stronger signals weighted more
        const val RSSI_FLOOR           = -100    // Treat signals below this as absent
    }

    private val wifiManager = context.applicationContext
        .getSystemService(Context.WIFI_SERVICE) as WifiManager

    // In-memory fingerprint database
    // In production you'd load this from a JSON file
    private val fingerprints = mutableListOf<WiFiFingerprint>()
    private var isCollecting = false

    // Last result cache
    private var lastResult: WiFiLocationResult? = null
    private var lastScanTime = 0L
    private val SCAN_CACHE_MS = 3000L  // Reuse scan results for 3 seconds

    // ─── Public API ───────────────────────────────────────────────

    /**
     * Load fingerprint database
     * Call at startup with your pre-collected fingerprints
     */
    fun loadDatabase(db: List<WiFiFingerprint>) {
        fingerprints.clear()
        fingerprints.addAll(db)
    }

    /**
     * Main function — estimate position from current WiFi scan
     * Returns null if no good match found (outdoors, no fingerprints loaded)
     */
    fun estimatePosition(): WiFiLocationResult? {
        if (fingerprints.isEmpty()) return null

        // Use cached result if recent enough
        val now = System.currentTimeMillis()
        if (lastResult != null && now - lastScanTime < SCAN_CACHE_MS) {
            return lastResult
        }

        // Get current WiFi scan results
        val scanResults = try {
            wifiManager.scanResults
        } catch (e: SecurityException) {
            return null
        }

        if (scanResults.isNullOrEmpty()) return null

        // Build current signal map: BSSID → RSSI
        val currentSignals = scanResults.associate { result ->
            result.BSSID to result.level.coerceAtLeast(RSSI_FLOOR)
        }

        if (currentSignals.size < MIN_APS_FOR_MATCH) return null

        // ── Find best matching fingerprint ──
        val matches = fingerprints.map { fingerprint ->
            val distance = signalDistance(currentSignals, fingerprint.signals)
            Pair(fingerprint, distance)
        }.sortedBy { it.second }

        // Take top 3 matches and do weighted average position
        val topMatches = matches.take(3)
            .filter { it.second < Double.MAX_VALUE / 2 }

        if (topMatches.isEmpty()) return null

        // Weighted centroid — closer signal match = more weight
        var totalWeight = 0.0
        var weightedX   = 0.0
        var weightedY   = 0.0

        topMatches.forEach { (fingerprint, signalDist) ->
            // Convert signal distance to weight — lower distance = higher weight
            val weight = 1.0 / (signalDist + 0.001)
            weightedX     += fingerprint.x * weight
            weightedY     += fingerprint.y * weight
            totalWeight   += weight
        }

        if (totalWeight == 0.0) return null

        val estimatedX = weightedX / totalWeight
        val estimatedY = weightedY / totalWeight

        // Confidence based on how good the best match is
        val bestSignalDist  = topMatches.first().second
        val confidence      = (1.0 / (1.0 + bestSignalDist * 0.1)).coerceIn(0.0, 1.0)

        // Only return result if confidence is reasonable
        if (confidence < 0.3) return null

        val result = WiFiLocationResult(
            x             = estimatedX,
            y             = estimatedY,
            confidence    = confidence,
            matchedAPs    = currentSignals.size,
            bestMatchName = topMatches.first().first.locationName
        )

        lastResult   = result
        lastScanTime = now

        return result
    }

    /**
     * Start fingerprint collection mode
     */
    fun startCollection() {
        isCollecting = true
    }

    /**
     * Record a fingerprint at a known location
     * Call this while standing still at a known ENU coordinate
     *
     * @param x East meters from campus origin
     * @param y North meters from campus origin
     * @param locationName Descriptive name e.g. "Library Entrance"
     */
    fun recordFingerprint(x: Double, y: Double, locationName: String): WiFiFingerprint? {
        if (!isCollecting) return null

        val scanResults = try {
            wifiManager.scanResults
        } catch (e: SecurityException) {
            return null
        }

        if (scanResults.isNullOrEmpty()) return null

        val signals = scanResults.associate { result ->
            result.BSSID to result.level.coerceAtLeast(RSSI_FLOOR)
        }

        val fingerprint = WiFiFingerprint(
            id           = fingerprints.size + 1,
            x            = x,
            y            = y,
            locationName = locationName,
            signals      = signals,
            timestamp    = System.currentTimeMillis()
        )

        fingerprints.add(fingerprint)
        return fingerprint
    }

    fun stopCollection() {
        isCollecting = false
    }

    fun getFingerprintCount(): Int = fingerprints.size
    fun isCollectionMode(): Boolean = isCollecting

    /**
     * Export fingerprints as JSON string
     * Save this to a file and bundle with your app
     */
    fun exportDatabase(): String {
        val sb = StringBuilder()
        sb.append("[\n")
        fingerprints.forEachIndexed { index, fp ->
            sb.append("  {\n")
            sb.append("    \"id\": ${fp.id},\n")
            sb.append("    \"x\": ${fp.x},\n")
            sb.append("    \"y\": ${fp.y},\n")
            sb.append("    \"locationName\": \"${fp.locationName}\",\n")
            sb.append("    \"signals\": {\n")
            fp.signals.entries.forEachIndexed { sIndex, (bssid, rssi) ->
                val comma = if (sIndex < fp.signals.size - 1) "," else ""
                sb.append("      \"$bssid\": $rssi$comma\n")
            }
            sb.append("    }\n")
            val comma = if (index < fingerprints.size - 1) "," else ""
            sb.append("  }$comma\n")
        }
        sb.append("]")
        return sb.toString()
    }

    // ─── Private Signal Matching ──────────────────────────────────

    /**
     * Calculate "distance" between two signal maps
     * Lower = better match
     * Uses weighted Euclidean distance in signal space
     */
    private fun signalDistance(
        current: Map<String, Int>,
        stored:  Map<String, Int>
    ): Double {
        // Find common APs
        val commonBSSIDs = current.keys.intersect(stored.keys)

        if (commonBSSIDs.size < MIN_APS_FOR_MATCH) {
            return Double.MAX_VALUE  // Not enough common APs
        }

        var sumSquaredDiff = 0.0
        var totalWeight    = 0.0

        commonBSSIDs.forEach { bssid ->
            val currentRSSI = current[bssid] ?: RSSI_FLOOR
            val storedRSSI  = stored[bssid]  ?: RSSI_FLOOR

            // Weight stronger signals more — they're more reliable
            val weight      = (currentRSSI - RSSI_FLOOR).toDouble() * SIGNAL_WEIGHT_FACTOR
            val diff        = (currentRSSI - storedRSSI).toDouble()

            sumSquaredDiff += weight * diff * diff
            totalWeight    += weight
        }

        if (totalWeight == 0.0) return Double.MAX_VALUE

        // Penalize for missing APs
        val missingPenalty = (stored.keys - current.keys).size * 10.0

        return sqrt(sumSquaredDiff / totalWeight) + missingPenalty
    }
}

// ─── Data Classes ─────────────────────────────────────────────────

data class WiFiFingerprint(
    val id:           Int,
    val x:            Double,       // ENU East meters
    val y:            Double,       // ENU North meters
    val locationName: String,
    val signals:      Map<String, Int>,  // BSSID → RSSI
    val timestamp:    Long = 0L
)

data class WiFiLocationResult(
    val x:             Double,   // ENU East meters
    val y:             Double,   // ENU North meters
    val confidence:    Double,   // 0.0 to 1.0
    val matchedAPs:    Int,      // Number of APs used
    val bestMatchName: String    // Name of closest fingerprint location
)

