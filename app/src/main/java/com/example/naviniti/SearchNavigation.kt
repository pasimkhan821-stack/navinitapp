package com.example.naviniti

import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

// ─── PASTE YOUR API KEY HERE ──────────────────────────────────────
private const val ROUTES_API_KEY = ""

// ─── Data classes ─────────────────────────────────────────────────

data class CampusPlace(
    val name:     String,
    val position: LatLng
)

data class DirectionsResult(
    val polylinePoints: List<LatLng>,
    val distanceText:   String,
    val durationText:   String,
    val steps:          List<NavStep>
)

data class RouteOption(
    val index:          Int,
    val polylinePoints: List<LatLng>,
    val distanceText:   String,
    val durationText:   String,
    val steps:          List<NavStep>,
    val label:          String
)

data class NavStep(
    val instruction:   String,
    val distanceText:  String,
    val startLocation: LatLng
)

// ─── Campus Places ────────────────────────────────────────────────

val allCampusPlaces = listOf(
    CampusPlace("Main Gate",                   LatLng(15.761972,           78.039660)),
    CampusPlace("Lost & Found",                LatLng(15.761846,           78.039718)),
    CampusPlace("Clock Tower",                 LatLng(15.761722,           78.039222)),
    CampusPlace("IIITDM Kurnool",              LatLng(15.761462745644117,  78.03891330998215)),
    CampusPlace("Seminar Hall Complex",        LatLng(15.76120794227136,   78.03942790671236)),
    CampusPlace("Administrative Building",     LatLng(15.76129095353743,   78.03918895459661)),
    CampusPlace("Cafeteria",                   LatLng(15.76086661567534,   78.03931998270973)),
    CampusPlace("Library",                     LatLng(15.761148781950675,  78.03857369814128)),
    CampusPlace("CSE Department",              LatLng(15.7612521430634,    78.03855483072522)),
    CampusPlace("ECE Department",              LatLng(15.76138204276413,   78.03813684511721)),
    CampusPlace("Department of CSE",           LatLng(15.76115855936074,   78.03794526838007)),
    CampusPlace("Department of ECE",           LatLng(15.76097418536925,   78.0383995374481)),
    CampusPlace("Department of Mechanical",    LatLng(15.760581337245238,  78.03941536888603)),
    CampusPlace("Central Workshop",            LatLng(15.760179365545,     78.03973878877568)),
    CampusPlace("Post Office",                 LatLng(15.761995944492455,  78.03690949085126)),
    CampusPlace("SBI Branch",                  LatLng(15.76203720070772,   78.0369450389849)),
    CampusPlace("Scholarship Office",          LatLng(15.762015259199943,  78.03653906007571)),
    CampusPlace("DOS Class Rooms",        LatLng(15.762054979317586,  78.03642408802656)),
    CampusPlace("DOS Labs & Class Rooms", LatLng(15.761748566780165,  78.03644177603411)),
    CampusPlace("Drawing Room",                LatLng(15.761300659415344,  78.03808055033856)),
    CampusPlace("DOS Faculty Cabins",          LatLng(15.762170183437352,  78.03672704106141)),
    CampusPlace("DOS",                         LatLng(15.761972080239438,  78.03681752425497)),
    CampusPlace("Computational Condensed Matter Physics Lab", LatLng(15.762096355602596, 78.03700420269875)),
    CampusPlace("Dr Raju Nandi Cabin",         LatLng(15.761947214345101,  78.03685303452465)),
    CampusPlace("Kushal Dharwedi Cabin",       LatLng(15.761927804596136,  78.03681908846544)),
    CampusPlace("SC/ST/PWD Cell",              LatLng(15.761901351904047,  78.03676093124402)),
    CampusPlace("Exam Section",               LatLng(15.761987045522954,  78.03648615424935)),
    CampusPlace("Sai Food Court",              LatLng(15.75912353112536,   78.03750285374677)),
    CampusPlace("Y Junction",                  LatLng(15.760049295187843,  78.03833693638211)),
    CampusPlace("SRK Hostel",                  LatLng(15.758479505488053,  78.03874512129288)),
    CampusPlace("Kalam Hostel",                LatLng(15.75830053715193,   78.03964612941606)),
    CampusPlace("IIITDMK GYM",                LatLng(15.758360193280812,  78.03992949314295)),
    CampusPlace("MVHR Hostel",                 LatLng(15.758226495296224,  78.04034829054925)),
    CampusPlace("Super Market",                LatLng(15.757370008159516,  78.0387748398058)),
    CampusPlace("Health Centre",               LatLng(15.757340232468716,  78.03843345122532)),
    CampusPlace("Kalpana Chawla Hostel",       LatLng(15.75745420146853,   78.03845478801159)),
    CampusPlace("Indoor Sports",               LatLng(15.757582018041878,  78.0384957618848)),
    CampusPlace("Dining Hall",                 LatLng(15.757739444550978,  78.0376968267067)),
    CampusPlace("Outdoor Gym",                 LatLng(15.75821843165408,   78.03766045038432)),
    CampusPlace("Kho-Kho Court",               LatLng(15.757454011065413,  78.03736053042309)),
    CampusPlace("IIITDMK Ground",              LatLng(15.75744265641776,   78.03611049474847)),
    CampusPlace("Tennis Court",                LatLng(15.758082071302537,  78.03587337833619)),
    CampusPlace("Football Turf",               LatLng(15.75808740891378,   78.0355609509375)),
    CampusPlace("Volleyball Court",            LatLng(15.758528552390118,  78.03598657263663)),
    CampusPlace("Basketball Court",            LatLng(15.7584607894387,    78.03558704089842)),
    CampusPlace("Cricket Nets",                LatLng(15.758833824387423,  78.03597516682142)),
    CampusPlace("Badminton Stadium",           LatLng(15.758924776865639,  78.03561168757436)),
    CampusPlace("IIITDM Staff Quarters",       LatLng(15.758666791602954,  78.03659833935258)),
    CampusPlace("IIITDM Director Bungalow",    LatLng(15.758174530966473,  78.03703971642061))
)

// ─── Routes API ───────────────────────────────────────────────────

suspend fun fetchWalkingRoute(
    from: LatLng,
    to:   LatLng
): DirectionsResult? = withContext(Dispatchers.IO) {
    try {
        val url  = "https://routes.googleapis.com/directions/v2:computeRoutes"
        val body = """
            {
              "origin": {
                "location": {
                  "latLng": {
                    "latitude": ${from.latitude},
                    "longitude": ${from.longitude}                  }
                }
              },
              "destination": {
                "location": {
                  "latLng": {
                    "latitude": ${to.latitude},
                    "longitude": ${to.longitude}
                  }
                }
              },
              "travelMode": "WALK",
              "computeAlternativeRoutes": true
            }
        """.trimIndent()

        val connection = java.net.URL(url).openConnection()
                as java.net.HttpURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("X-Goog-Api-Key", ROUTES_API_KEY)
        connection.setRequestProperty(
            "X-Goog-FieldMask",
            "routes.polyline.encodedPolyline," +
                    "routes.legs.steps.navigationInstruction," +
                    "routes.legs.steps.distanceMeters," +
                    "routes.legs.steps.startLocation," +
                    "routes.legs.distanceMeters," +
                    "routes.legs.duration"
        )
        connection.doOutput       = true
        connection.connectTimeout = 10000
        connection.readTimeout    = 10000
        connection.outputStream.write(body.toByteArray())

        val responseCode = connection.responseCode
        val response = if (responseCode == 200) {
            connection.inputStream.bufferedReader().readText()
        } else {
            connection.errorStream?.bufferedReader()?.readText() ?: ""
        }
        connection.disconnect()

        android.util.Log.d("RoutesAPI", "Response code: $responseCode")
        android.util.Log.d("RoutesAPI", "Response body: $response")

        if (responseCode != 200) {
            android.util.Log.e("RoutesAPI", "HTTP Error $responseCode: $response")
            return@withContext null
        }

        val json = JSONObject(response)

        if (!json.has("routes") || json.getJSONArray("routes").length() == 0) {
            android.util.Log.e("RoutesAPI", "No routes in response: $response")
            return@withContext null
        }

        val route = json.getJSONArray("routes").getJSONObject(0)
        val leg   = route.getJSONArray("legs").getJSONObject(0)

        val distMeters   = leg.getInt("distanceMeters")
        val durationStr  = leg.getString("duration").replace("s", "")
        val durationSecs = durationStr.toIntOrNull() ?: 0
        val distanceText = if (distMeters >= 1000)
            "${"%.1f".format(distMeters / 1000.0)} km"
        else "$distMeters m"
        val durationText = if (durationSecs >= 60)
            "${durationSecs / 60} min"
        else "$durationSecs sec"

        val encoded        = route.getJSONObject("polyline").getString("encodedPolyline")
        val polylinePoints = decodePolyline(encoded)
        android.util.Log.d("RoutesAPI", "Decoded ${polylinePoints.size} polyline points")

        val stepsJson = leg.getJSONArray("steps")
        val steps     = mutableListOf<NavStep>()
        for (i in 0 until stepsJson.length()) {
            val step      = stepsJson.getJSONObject(i)
            val stepDistM = step.optInt("distanceMeters", 0)
            val stepDist  = if (stepDistM >= 1000)
                "${"%.1f".format(stepDistM / 1000.0)} km"
            else "$stepDistM m"
            val instruction = step
                .optJSONObject("navigationInstruction")
                ?.optString("instructions", "Continue")
                ?: "Continue"
            val locObj  = step.getJSONObject("startLocation").getJSONObject("latLng")
            val stepLoc = LatLng(
                locObj.getDouble("latitude"),
                locObj.getDouble("longitude")
            )
            steps.add(NavStep(instruction, stepDist, stepLoc))
        }

        android.util.Log.d("RoutesAPI", "Parsed ${steps.size} steps")
        DirectionsResult(polylinePoints, distanceText, durationText, steps)

    } catch (e: Exception) {
        android.util.Log.e("RoutesAPI", "Exception: ${e.message}")
        e.printStackTrace()
        null
    }
}

// ─── Polyline decoder ─────────────────────────────────────────────

fun decodePolyline(encoded: String): List<LatLng> {
    val poly  = mutableListOf<LatLng>()
    var index = 0
    val len   = encoded.length
    var lat   = 0
    var lng   = 0
    while (index < len) {
        var b: Int
        var shift  = 0
        var result = 0
        do {
            b      = encoded[index++].code - 63
            result = result or (b and 0x1f shl shift)
            shift += 5
        } while (b >= 0x20)
        lat += if (result and 1 != 0) (result shr 1).inv() else result shr 1
        shift  = 0
        result = 0
        do {
            b      = encoded[index++].code - 63
            result = result or (b and 0x1f shl shift)
            shift += 5
        } while (b >= 0x20)
        lng += if (result and 1 != 0) (result shr 1).inv() else result shr 1
        poly.add(LatLng(lat / 1e5, lng / 1e5))
    }
    return poly
}

// ─── Fallback straight line ───────────────────────────────────────

fun buildWalkingPath(from: LatLng, to: LatLng): List<LatLng> {
    val points = mutableListOf<LatLng>()
    for (i in 0..20) {
        val f = i.toDouble() / 20
        points.add(LatLng(
            from.latitude  + (to.latitude  - from.latitude)  * f,
            from.longitude + (to.longitude - from.longitude) * f
        ))
    }
    return points
}

// ─── Room Search ──────────────────────────────────────────────────

data class RoomSearchResult(
    val roomName:     String,
    val floorName:    String,
    val buildingName: String,
    val place:        CampusPlace
)

fun searchRooms(query: String): List<RoomSearchResult> {
    if (query.length < 2) return emptyList()
    val results = mutableListOf<RoomSearchResult>()
    buildingInfoMap.forEach { (buildingName, buildingInfo) ->
        val place = allCampusPlaces.find { it.name == buildingName } ?: return@forEach
        buildingInfo.floors.forEach { floor ->
            floor.rooms.forEach { room ->
                if (room.contains(query, ignoreCase = true)) {
                    results.add(
                        RoomSearchResult(
                            roomName     = room,
                            floorName    = floor.floorName,
                            buildingName = buildingName,
                            place        = place
                        )
                    )
                }
            }
        }
    }
    return results
}

// ─── Fetch multiple route options ────────────────────────────────

suspend fun fetchRouteOptions(
    from: LatLng,
    to:   LatLng
): List<RouteOption> = withContext(Dispatchers.IO) {
    try {
        val url  = "https://routes.googleapis.com/directions/v2:computeRoutes"
        val body = """
            {
              "origin": {
                "location": {
                  "latLng": {
                    "latitude": ${from.latitude},
                    "longitude": ${from.longitude}
                  }
                }
              },
              "destination": {
                "location": {
                  "latLng": {
                    "latitude": ${to.latitude},
                    "longitude": ${to.longitude}
                  }
                }
              },
              "travelMode": "WALK",
              "computeAlternativeRoutes": true
            }
        """.trimIndent()

        val connection = java.net.URL(url).openConnection()
                as java.net.HttpURLConnection
        connection.requestMethod = "POST"
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("X-Goog-Api-Key", ROUTES_API_KEY)
        connection.setRequestProperty(
            "X-Goog-FieldMask",
            "routes.polyline.encodedPolyline," +
                    "routes.legs.steps.navigationInstruction," +
                    "routes.legs.steps.distanceMeters," +
                    "routes.legs.steps.startLocation," +
                    "routes.legs.distanceMeters," +
                    "routes.legs.duration"
        )
        connection.doOutput       = true
        connection.connectTimeout = 10000
        connection.readTimeout    = 10000
        connection.outputStream.write(body.toByteArray())

        val responseCode = connection.responseCode
        val response = if (responseCode == 200) {
            connection.inputStream.bufferedReader().readText()
        } else {
            connection.errorStream?.bufferedReader()?.readText() ?: ""
        }
        connection.disconnect()

        if (responseCode != 200) return@withContext emptyList()

        val json   = JSONObject(response)
        if (!json.has("routes")) return@withContext emptyList()

        val routesArray = json.getJSONArray("routes")
        val options     = mutableListOf<RouteOption>()
        val labels      = listOf("Fastest", "Alternative 1", "Alternative 2")

        for (i in 0 until routesArray.length()) {
            val route = routesArray.getJSONObject(i)
            val leg   = route.getJSONArray("legs").getJSONObject(0)

            val distMeters   = leg.getInt("distanceMeters")
            val durationStr  = leg.getString("duration").replace("s", "")
            val durationSecs = durationStr.toIntOrNull() ?: 0
            val distanceText = if (distMeters >= 1000)
                "${"%.1f".format(distMeters / 1000.0)} km"
            else "$distMeters m"
            val durationText = if (durationSecs >= 60)
                "${durationSecs / 60} min"
            else "$durationSecs sec"

            val encoded        = route.getJSONObject("polyline").getString("encodedPolyline")
            val polylinePoints = decodePolyline(encoded)

            val stepsJson = leg.getJSONArray("steps")
            val steps     = mutableListOf<NavStep>()
            for (j in 0 until stepsJson.length()) {
                val step      = stepsJson.getJSONObject(j)
                val stepDistM = step.optInt("distanceMeters", 0)
                val stepDist  = if (stepDistM >= 1000)
                    "${"%.1f".format(stepDistM / 1000.0)} km"
                else "$stepDistM m"
                val instruction = step
                    .optJSONObject("navigationInstruction")
                    ?.optString("instructions", "Continue")
                    ?: "Continue"
                val locObj  = step.getJSONObject("startLocation").getJSONObject("latLng")
                val stepLoc = LatLng(
                    locObj.getDouble("latitude"),
                    locObj.getDouble("longitude")
                )
                steps.add(NavStep(instruction, stepDist, stepLoc))
            }

            options.add(
                RouteOption(
                    index          = i,
                    polylinePoints = polylinePoints,
                    distanceText   = distanceText,
                    durationText   = durationText,
                    steps          = steps,
                    label          = labels.getOrElse(i) { "Route ${i + 1}" }
                )
            )
        }
        options

    } catch (e: Exception) {
        android.util.Log.e("RoutesAPI", "fetchRouteOptions error: ${e.message}")
        emptyList()
    }
}