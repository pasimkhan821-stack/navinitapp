package com.example.naviniti

/**
 * Campus Path Network
 * Defines all walkable paths on your campus as segments
 * Coordinates are in ENU meters relative to campus origin (15.8176, 78.0408)
 *
 * HOW TO ADD YOUR CAMPUS PATHS:
 * 1. Go to https://geojson.io
 * 2. Navigate to your campus (15.8176, 78.0408)
 * 3. Draw lines along every walkable path
 * 4. Export as GeoJSON
 * 5. Use the EKFLocationEngine.latLngToENU() converter to get X,Y values
 * 6. Add each segment below
 *
 * For now — placeholder segments around campus center
 * REPLACE these with your real campus paths!
 */
object CampusPathNetwork {

    private val ekf = EKFLocationEngine()

    /**
     * Get all campus path segments
     * Called once by MapMatchingEngine at startup
     */
    fun getAllSegments(): List<PathSegment> {
        return buildList {
            addAll(mainRoads())
            addAll(walkways())
            addAll(buildingConnectors())
        }
    }

    // ─── HOW TO CONVERT YOUR COORDINATES ─────────────────────────
    //
    // Take any two LatLng points from Google Maps / geojson.io
    // and convert them like this:
    //
    // val (startX, startY) = ekf.latLngToENU(15.8180, 78.0412)
    // val (endX,   endY)   = ekf.latLngToENU(15.8185, 78.0415)
    //
    // Then create a PathSegment:
    // PathSegment(id=1, name="Main Gate Road", startX=startX, startY=startY, endX=endX, endY=endY)
    //
    // ─────────────────────────────────────────────────────────────

    /**
     * Main roads on campus
     * REPLACE with your actual road coordinates
     */
    private fun mainRoads(): List<PathSegment> {
        // Example: Main entrance road running North-South
        // These are PLACEHOLDER coordinates — replace with your real ones!
        val segments = mutableListOf<PathSegment>()
        var id = 1

        // ── Main Gate to Admin Block ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8165, 78.0400)
            val (ex, ey) = ekf.latLngToENU(15.8176, 78.0408)
            segments.add(PathSegment(id++, "Main Gate Road", sx, sy, ex, ey, PathType.ROAD))
        }

        // ── Admin Block to Academic Block ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8176, 78.0408)
            val (ex, ey) = ekf.latLngToENU(15.8185, 78.0415)
            segments.add(PathSegment(id++, "Admin to Academic", sx, sy, ex, ey, PathType.ROAD))
        }

        // ── Main Circle Road ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8176, 78.0408)
            val (ex, ey) = ekf.latLngToENU(15.8180, 78.0420)
            segments.add(PathSegment(id++, "Circle Road East", sx, sy, ex, ey, PathType.ROAD))
        }

        run {
            val (sx, sy) = ekf.latLngToENU(15.8180, 78.0420)
            val (ex, ey) = ekf.latLngToENU(15.8190, 78.0415)
            segments.add(PathSegment(id++, "Circle Road North", sx, sy, ex, ey, PathType.ROAD))
        }

        return segments
    }

    /**
     * Pedestrian walkways
     * REPLACE with your actual walkway coordinates
     */
    private fun walkways(): List<PathSegment> {
        val segments = mutableListOf<PathSegment>()
        var id = 100

        // ── Library Walkway ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8178, 78.0410)
            val (ex, ey) = ekf.latLngToENU(15.8182, 78.0412)
            segments.add(PathSegment(id++, "Library Walkway", sx, sy, ex, ey, PathType.WALKWAY))
        }

        // ── Canteen Path ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8173, 78.0405)
            val (ex, ey) = ekf.latLngToENU(15.8170, 78.0410)
            segments.add(PathSegment(id++, "Canteen Path", sx, sy, ex, ey, PathType.WALKWAY))
        }

        // ── Hostel Road ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8190, 78.0408)
            val (ex, ey) = ekf.latLngToENU(15.8195, 78.0408)
            segments.add(PathSegment(id++, "Hostel Road", sx, sy, ex, ey, PathType.WALKWAY))
        }

        // ── Sports Ground Path ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8160, 78.0415)
            val (ex, ey) = ekf.latLngToENU(15.8165, 78.0420)
            segments.add(PathSegment(id++, "Sports Ground Path", sx, sy, ex, ey, PathType.WALKWAY))
        }

        return segments
    }

    /**
     * Short connectors between buildings
     * REPLACE with your actual building connector coordinates
     */
    private fun buildingConnectors(): List<PathSegment> {
        val segments = mutableListOf<PathSegment>()
        var id = 200

        // ── CSE Block Connector ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8183, 78.0413)
            val (ex, ey) = ekf.latLngToENU(15.8185, 78.0413)
            segments.add(PathSegment(id++, "CSE Block Entry", sx, sy, ex, ey, PathType.WALKWAY))
        }

        // ── ECE Block Connector ──
        run {
            val (sx, sy) = ekf.latLngToENU(15.8183, 78.0416)
            val (ex, ey) = ekf.latLngToENU(15.8185, 78.0416)
            segments.add(PathSegment(id++, "ECE Block Entry", sx, sy, ex, ey, PathType.WALKWAY))
        }

        return segments
    }

    // ─── STEP BY STEP GUIDE TO ADD YOUR REAL PATHS ───────────────
    //
    // Step 1: Open Google Maps → navigate to your campus
    // Step 2: Right-click any point on a path → "What's here?" → copy LatLng
    // Step 3: Do this for start and end of every path segment
    // Step 4: Replace the placeholder LatLng values above with your real ones
    // Step 5: Add as many segments as you want — more = better matching
    //
    // Pro tip: Break long roads into multiple short segments
    // for more accurate matching around curves
    //
    // ─────────────────────────────────────────────────────────────
}