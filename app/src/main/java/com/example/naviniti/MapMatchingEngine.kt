package com.example.naviniti

import kotlin.math.*

/**
 * Map Matching Engine
 * Snaps raw position to nearest valid campus path
 * Prevents "walking through walls" GPS drift
 *
 * How it works:
 * 1. Campus paths are defined as a list of segments (start → end point)
 * 2. For each new position, find the nearest point on any segment
 * 3. If position is close enough to a path, snap to it
 * 4. If too far from all paths (off-path area), return raw position
 */
class MapMatchingEngine {

    companion object {
        // Maximum distance to snap to a path (meters)
        // If you're further than this from any path, position is returned as-is
        const val SNAP_THRESHOLD_METERS = 12.0

        // Confidence threshold — only snap when GPS accuracy is decent
        const val MAX_GPS_ACCURACY_TO_SNAP = 15.0f

        // Minimum speed to apply map matching — don't snap when stationary
        const val MIN_SPEED_TO_MATCH = 0.3  // m/s
    }

    // All campus path segments loaded from CampusPathNetwork
    private var pathSegments: List<PathSegment> = emptyList()
    private var isLoaded = false

    // Last matched segment — for continuity
    private var lastMatchedSegmentId = -1
    private var consecutiveOffPathCount = 0

    // ─── Public API ───────────────────────────────────────────────

    /**
     * Load path network from CampusPathNetwork
     * Call once at startup
     */
    fun loadPaths(segments: List<PathSegment>) {
        pathSegments = segments
        isLoaded = true
    }

    /**
     * Main function — snap position to nearest campus path
     *
     * @param x East offset in meters (ENU)
     * @param y North offset in meters (ENU)
     * @param gpsAccuracy Current GPS accuracy in meters
     * @param speedMps Current speed in m/s
     * @return MapMatchResult with snapped position and metadata
     */
    fun match(
        x: Double,
        y: Double,
        gpsAccuracy: Float,
        speedMps: Double
    ): MapMatchResult {

        // Don't match if paths not loaded
        if (!isLoaded || pathSegments.isEmpty()) {
            return MapMatchResult(x, y, matched = false, distanceToPath = Double.MAX_VALUE)
        }

        // Don't match if GPS accuracy too poor — snapping would make it worse
        if (gpsAccuracy > MAX_GPS_ACCURACY_TO_SNAP) {
            return MapMatchResult(x, y, matched = false, distanceToPath = Double.MAX_VALUE)
        }

        // Don't snap when stationary — let EKF handle drift
        if (speedMps < MIN_SPEED_TO_MATCH) {
            return MapMatchResult(x, y, matched = false, distanceToPath = 0.0)
        }

        // ── Find nearest path segment ──
        var bestDistance    = Double.MAX_VALUE
        var bestPoint       = Pair(x, y)
        var bestSegmentId   = -1

        // Prioritize last matched segment for continuity (check it first)
        val orderedSegments = if (lastMatchedSegmentId >= 0) {
            val last = pathSegments.find { it.id == lastMatchedSegmentId }
            if (last != null) listOf(last) + pathSegments.filter { it.id != lastMatchedSegmentId }
            else pathSegments
        } else {
            pathSegments
        }

        for (segment in orderedSegments) {
            val (projX, projY, dist) = projectPointOnSegment(
                x, y,
                segment.startX, segment.startY,
                segment.endX,   segment.endY
            )

            if (dist < bestDistance) {
                bestDistance  = dist
                bestPoint     = Pair(projX, projY)
                bestSegmentId = segment.id
            }

            // Early exit — found excellent match on last segment
            if (bestSegmentId == lastMatchedSegmentId && dist < 1.0) break
        }

        // ── Decide whether to snap ──
        return if (bestDistance <= SNAP_THRESHOLD_METERS) {
            // Snap to path
            lastMatchedSegmentId    = bestSegmentId
            consecutiveOffPathCount = 0

            // Blend snap — don't jump instantly, ease toward path
            // This prevents jarring snaps when GPS briefly drifts
            val blendFactor = calculateBlendFactor(bestDistance, gpsAccuracy)
            val snappedX    = x + (bestPoint.first  - x) * blendFactor
            val snappedY    = y + (bestPoint.second - y) * blendFactor

            MapMatchResult(
                x               = snappedX,
                y               = snappedY,
                matched         = true,
                distanceToPath  = bestDistance,
                segmentId       = bestSegmentId,
                blendFactor     = blendFactor
            )
        } else {
            // Too far from any path — return raw position
            consecutiveOffPathCount++
            if (consecutiveOffPathCount > 10) {
                // Been off-path for a while — reset segment tracking
                lastMatchedSegmentId = -1
            }

            MapMatchResult(
                x              = x,
                y              = y,
                matched        = false,
                distanceToPath = bestDistance
            )
        }
    }

    fun isLoaded(): Boolean = isLoaded
    fun getLoadedSegmentCount(): Int = pathSegments.size

    // ─── Private Geometry ─────────────────────────────────────────

    /**
     * Project point (px, py) onto line segment (ax,ay) → (bx,by)
     * Returns (projectedX, projectedY, distanceToProjection)
     */
    private fun projectPointOnSegment(
        px: Double, py: Double,
        ax: Double, ay: Double,
        bx: Double, by: Double
    ): Triple<Double, Double, Double> {

        val dx = bx - ax
        val dy = by - ay
        val lengthSq = dx * dx + dy * dy

        if (lengthSq < 0.001) {
            // Degenerate segment (start == end) — return start point
            val dist = sqrt((px - ax).pow(2) + (py - ay).pow(2))
            return Triple(ax, ay, dist)
        }

        // Parameter t = dot(AP, AB) / |AB|²
        // Clamped to [0,1] to stay on segment
        val t = ((px - ax) * dx + (py - ay) * dy) / lengthSq
        val tClamped = t.coerceIn(0.0, 1.0)

        // Projected point
        val projX = ax + tClamped * dx
        val projY = ay + tClamped * dy

        val dist = sqrt((px - projX).pow(2) + (py - projY).pow(2))

        return Triple(projX, projY, dist)
    }

    /**
     * Calculate blend factor for smooth snapping
     * Close to path → snap fully
     * Far from path → barely snap
     */
    private fun calculateBlendFactor(distanceToPath: Double, gpsAccuracy: Float): Double {
        // When GPS accuracy is good and we're close to path — snap fully
        val accuracyFactor  = (1.0 - (gpsAccuracy / MAX_GPS_ACCURACY_TO_SNAP)).coerceIn(0.0, 1.0)
        val distanceFactor  = (1.0 - (distanceToPath / SNAP_THRESHOLD_METERS)).coerceIn(0.0, 1.0)

        // Both factors must be high for full snap
        return (accuracyFactor * distanceFactor).coerceIn(0.3, 1.0)
    }
}

// ─── Data Classes ─────────────────────────────────────────────────

/**
 * A single path segment on campus
 * Coordinates are in ENU meters relative to campus origin
 */
data class PathSegment(
    val id:     Int,
    val name:   String,    // e.g. "Main Road", "Library Path"
    val startX: Double,    // East meters from origin
    val startY: Double,    // North meters from origin
    val endX:   Double,
    val endY:   Double,
    val type:   PathType = PathType.WALKWAY
)

enum class PathType {
    WALKWAY,
    ROAD,
    INDOOR_CORRIDOR,
    STAIRS
}

data class MapMatchResult(
    val x:              Double,
    val y:              Double,
    val matched:        Boolean,
    val distanceToPath: Double,
    val segmentId:      Int    = -1,
    val blendFactor:    Double = 1.0
)