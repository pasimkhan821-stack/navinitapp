package com.example.naviniti

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MapScreen(
    viewModel: TrackingViewModel = viewModel()
) {
    val state          by viewModel.locationState.collectAsState()
    val coroutineScope  = rememberCoroutineScope()
    val focusManager    = LocalFocusManager.current
    val context         = LocalContext.current

    val mapStyle = remember {
        MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style)
    }

    val campusCenter = LatLng(15.7614, 78.0391)

    val campusBounds = remember {
        LatLngBounds(
            LatLng(15.7532, 78.0348),
            LatLng(15.7625, 78.0419)
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(campusCenter, 17f)
    }

    var isFollowingUser         by remember { mutableStateOf(true) }
    var lastCameraPosition      by remember { mutableStateOf<LatLng?>(null) }
    var isProgrammaticMove      by remember { mutableStateOf(false) }
    var searchQuery             by remember { mutableStateOf("") }
    var showSuggestions         by remember { mutableStateOf(false) }
    var selectedPlace           by remember { mutableStateOf<CampusPlace?>(null) }
    var showDebug               by remember { mutableStateOf(false) }
    var showPlacesList          by remember { mutableStateOf(false) }
    var selectedBuildingForInfo by remember { mutableStateOf<CampusPlace?>(null) }
    var roomSearchResult        by remember { mutableStateOf<RoomSearchResult?>(null) }

    // ── Route options ──
    var routeOptions         by remember { mutableStateOf<List<RouteOption>>(emptyList()) }
    var showRouteOptions     by remember { mutableStateOf(false) }
    var selectedRouteIndex   by remember { mutableStateOf(0) }
    var navigationPath       by remember { mutableStateOf<List<LatLng>>(emptyList()) }
    var isNavigating         by remember { mutableStateOf(false) }
    var isLoadingRoute       by remember { mutableStateOf(false) }
    var routeDistance        by remember { mutableStateOf("") }
    var routeDuration        by remember { mutableStateOf("") }
    var navSteps             by remember { mutableStateOf<List<NavStep>>(emptyList()) }
    var currentStepIndex     by remember { mutableStateOf(0) }
    var routeError           by remember { mutableStateOf("") }
    var lastRouteRefresh     by remember { mutableStateOf<LatLng?>(null) }

    // Route colors
    val routeColors = listOf(
        Color(0xFF4285F4), // blue   — fastest
        Color(0xFF34A853), // green  — alt 1
        Color(0xFFFF6D00)  // orange — alt 2
    )

    val placeResults = remember(searchQuery) {
        if (searchQuery.length < 2) emptyList()
        else allCampusPlaces.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }
    val roomResults = remember(searchQuery) {
        if (searchQuery.length < 2) emptyList()
        else searchRooms(searchQuery)
    }
    val showSuggestionsActual = showSuggestions &&
            (placeResults.isNotEmpty() || roomResults.isNotEmpty())

    var forceShowMap by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(10000)
        forceShowMap = true
    }

    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving && !isProgrammaticMove && !isNavigating) {
            isFollowingUser = false
        }
        if (!cameraPositionState.isMoving) isProgrammaticMove = false
    }

    LaunchedEffect(state.hasFirstFix) {
        if (state.hasFirstFix) {
            val pos = state.position ?: return@LaunchedEffect
            isProgrammaticMove = true
            cameraPositionState.animate(
                update = CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(pos).zoom(19f)
                        .bearing(state.bearing).tilt(45f).build()
                ),
                durationMs = 500
            )
        }
    }

    LaunchedEffect(state.position) {
        val pos = state.position ?: return@LaunchedEffect

        if (isNavigating && !isLoadingRoute) {
            selectedPlace?.let { place ->
                val destDist = floatArrayOf(0f)
                android.location.Location.distanceBetween(
                    pos.latitude, pos.longitude,
                    place.position.latitude, place.position.longitude,
                    destDist
                )
                if (destDist[0] < 10f) {
                    isNavigating   = false
                    selectedPlace  = null
                    navigationPath = emptyList()
                    navSteps       = emptyList()
                    searchQuery    = ""
                    routeDistance  = ""
                    routeDuration  = ""
                    routeOptions   = emptyList()
                    return@LaunchedEffect
                }

                val lastRefresh   = lastRouteRefresh
                val shouldRefetch = if (lastRefresh == null) true else {
                    val walked = floatArrayOf(0f)
                    android.location.Location.distanceBetween(
                        lastRefresh.latitude, lastRefresh.longitude,
                        pos.latitude, pos.longitude, walked
                    )
                    walked[0] > 15f
                }
                if (shouldRefetch) {
                    lastRouteRefresh = pos
                    coroutineScope.launch {
                        val result = fetchWalkingRoute(pos, place.position)
                        if (result != null && result.polylinePoints.size >= 2) {
                            navigationPath = result.polylinePoints
                            routeDistance  = result.distanceText
                            routeDuration  = result.durationText
                            navSteps       = result.steps
                        } else {
                            navigationPath = buildWalkingPath(pos, place.position)
                        }
                    }
                }
            }
        }

        if (isNavigating && navSteps.isNotEmpty() && currentStepIndex < navSteps.size - 1) {
            val nextStep = navSteps[currentStepIndex + 1]
            val dist = floatArrayOf(0f)
            android.location.Location.distanceBetween(
                pos.latitude, pos.longitude,
                nextStep.startLocation.latitude,
                nextStep.startLocation.longitude,
                dist
            )
            if (dist[0] < 15f) currentStepIndex++
        }

        if (!isFollowingUser) return@LaunchedEffect
        val lastPos = lastCameraPosition
        if (lastPos != null) {
            val dist = floatArrayOf(0f)
            android.location.Location.distanceBetween(
                lastPos.latitude, lastPos.longitude,
                pos.latitude, pos.longitude, dist
            )
            if (dist[0] < 0.5f) return@LaunchedEffect
        }
        lastCameraPosition = pos
        isProgrammaticMove = true
        cameraPositionState.animate(
            update     = CameraUpdateFactory.newLatLng(pos),
            durationMs = 800
        )
    }

    fun startNavigation(place: CampusPlace) {
        selectedPlace    = place
        searchQuery      = place.name
        showSuggestions  = false
        isNavigating     = false
        isLoadingRoute   = true
        isFollowingUser  = true
        currentStepIndex = 0
        routeError       = ""
        lastRouteRefresh = null
        routeOptions     = emptyList()
        showRouteOptions = false
        selectedRouteIndex = 0
        focusManager.clearFocus()
        isProgrammaticMove = true

        coroutineScope.launch {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(place.position)
                        .zoom(17f).tilt(0f).build()
                ),
                durationMs = 800
            )

            var from = state.position
            if (from == null) {
                var waited = 0
                while (from == null && waited < 5000) {
                    delay(200)
                    from = state.position
                    waited += 200
                }
            }

            val origin = from ?: campusCenter
            lastRouteRefresh = origin

            // Fetch multiple route options
            val options = fetchRouteOptions(origin, place.position)

            if (options.isNotEmpty()) {
                routeOptions     = options
                showRouteOptions = true
                isLoadingRoute   = false
                // Show all routes on map while user picks
                navigationPath   = options[0].polylinePoints
                routeDistance    = options[0].distanceText
                routeDuration    = options[0].durationText
                navSteps         = options[0].steps
            } else {
                // Fallback
                val result = fetchWalkingRoute(origin, place.position)
                if (result != null && result.polylinePoints.size >= 2) {
                    navigationPath = result.polylinePoints
                    routeDistance  = result.distanceText
                    routeDuration  = result.durationText
                    navSteps       = result.steps
                } else {
                    navigationPath = buildWalkingPath(origin, place.position)
                    routeError     = "Route unavailable — showing straight line"
                }
                isLoadingRoute = false
                isNavigating   = true
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        GoogleMap(
            modifier            = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties          = MapProperties(
                isMyLocationEnabled         = false,
                mapType                     = MapType.NORMAL,
                latLngBoundsForCameraTarget = campusBounds,
                minZoomPreference           = 16f,
                maxZoomPreference           = 21f,
                mapStyleOptions             = mapStyle
            ),
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = false,
                compassEnabled          = true,
                zoomControlsEnabled     = false,
                rotationGesturesEnabled = true,
                tiltGesturesEnabled     = true,
                scrollGesturesEnabled   = true,
                zoomGesturesEnabled     = true
            )
        ) {
            if (state.hasFirstFix || forceShowMap) {
                LocationMarkerOverlay(
                    state               = state,
                    cameraPositionState = cameraPositionState,
                    onBuildingClick     = { place -> selectedBuildingForInfo = place }
                )
            }

            // ── Draw all route options (unselected = faded) ──
            if (showRouteOptions) {
                routeOptions.forEachIndexed { index, option ->
                    val isSelected = index == selectedRouteIndex
                    val color      = routeColors.getOrElse(index) { Color.Gray }
                    if (!isSelected) {
                        Polyline(
                            points = option.polylinePoints,
                            color  = color.copy(alpha = 0.35f),
                            width  = 8f,
                            zIndex = 1f
                        )
                    }
                }
                // Draw selected route on top
                routeOptions.getOrNull(selectedRouteIndex)?.let { selected ->
                    val color = routeColors.getOrElse(selectedRouteIndex) { Color(0xFF4285F4) }
                    Polyline(points = selected.polylinePoints, color = color.copy(alpha = 0.4f), width = 22f, zIndex = 2f)
                    Polyline(points = selected.polylinePoints, color = color,                    width = 10f, zIndex = 3f)
                    Polyline(points = selected.polylinePoints, color = Color(0x33FFFFFF),         width = 4f,  zIndex = 4f)
                }
            }

            // ── Active navigation route ──
            if (isNavigating && !showRouteOptions && navigationPath.size >= 2) {
                Polyline(points = navigationPath, color = Color(0x554285F4), width = 22f, zIndex = 2f)
                Polyline(points = navigationPath, color = Color(0xFF4285F4), width = 10f, zIndex = 3f)
                Polyline(points = navigationPath, color = Color(0x33FFFFFF), width = 4f,  zIndex = 4f)
            }

            selectedPlace?.let { place ->
                Marker(
                    state   = rememberMarkerState(position = place.position),
                    icon    = com.google.android.gms.maps.model.BitmapDescriptorFactory
                        .defaultMarker(com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_GREEN),
                    title   = place.name,
                    snippet = if (routeDistance.isNotEmpty()) "$routeDistance · $routeDuration walk" else "Destination",
                    zIndex  = 4f
                )
            }
        }

        // ── TOP — Search + Legend ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                shape     = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(6.dp),
                colors    = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                OutlinedTextField(
                    value         = searchQuery,
                    onValueChange = {
                        searchQuery     = it
                        showSuggestions = it.length >= 2
                        if (it.isEmpty()) {
                            selectedPlace    = null
                            navigationPath   = emptyList()
                            isNavigating     = false
                            navSteps         = emptyList()
                            routeError       = ""
                            roomSearchResult = null
                            routeOptions     = emptyList()
                            showRouteOptions = false
                        }
                    },
                    placeholder   = { Text("🔍  Search places, rooms, labs...", color = Color.Gray) },
                    modifier      = Modifier.fillMaxWidth(),
                    singleLine    = true,
                    colors        = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor   = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor      = Color.Transparent,
                        unfocusedBorderColor    = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            placeResults.firstOrNull()?.let { startNavigation(it) }
                                ?: roomResults.firstOrNull()?.let { r ->
                                    roomSearchResult = r
                                    showSuggestions  = false
                                    focusManager.clearFocus()
                                    startNavigation(r.place)
                                }
                        }
                    ),
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                searchQuery      = ""
                                selectedPlace    = null
                                navigationPath   = emptyList()
                                isNavigating     = false
                                showSuggestions  = false
                                navSteps         = emptyList()
                                routeError       = ""
                                roomSearchResult = null
                                routeOptions     = emptyList()
                                showRouteOptions = false
                                focusManager.clearFocus()
                            }) {
                                Text("✕", color = Color.Gray)
                            }
                        }
                    }
                )
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF4285F4)), elevation = CardDefaults.cardElevation(2.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("▲", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        Text("My Location", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF4285F4).copy(alpha = 0.15f)), elevation = CardDefaults.cardElevation(2.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("🏢", style = MaterialTheme.typography.labelSmall)
                        Text("Buildings", color = Color(0xFF4285F4), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(2.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("●", color = Color(0xFFDC3232), style = MaterialTheme.typography.labelSmall)
                        Text("Places", color = Color.DarkGray, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Suggestions
            if (showSuggestionsActual) {
                Card(
                    modifier  = Modifier.fillMaxWidth().padding(top = 4.dp),
                    shape     = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(8.dp),
                    colors    = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        if (placeResults.isNotEmpty()) {
                            item {
                                Text("  📍 Places", style = MaterialTheme.typography.labelSmall, color = Color.Gray,
                                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
                            }
                            items(placeResults) { place ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { startNavigation(place) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(if (place.name in buildingPlaceNames) "🏢" else "📍")
                                    Column {
                                        Text(place.name, style = MaterialTheme.typography.bodyMedium, color = Color.Black)
                                        Text("IIITDM Kurnool", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                }
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f), thickness = 0.5.dp)
                            }
                        }
                        if (roomResults.isNotEmpty()) {
                            item {
                                Text("  🏗 Rooms & Labs", style = MaterialTheme.typography.labelSmall, color = Color.Gray,
                                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
                            }
                            items(roomResults) { result ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable {
                                            roomSearchResult = result
                                            showSuggestions  = false
                                            focusManager.clearFocus()
                                            startNavigation(result.place)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("🚪")
                                    Column {
                                        Text(result.roomName, style = MaterialTheme.typography.bodyMedium, color = Color.Black, fontWeight = FontWeight.Medium)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(result.floorName, style = MaterialTheme.typography.bodySmall, color = Color(0xFF1A73E8))
                                            Text("·", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                            Text(result.buildingName, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                        }
                                    }
                                }
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
        }

        // ── BOTTOM ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (routeError.isNotEmpty()) {
                Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFF6D00))) {
                    Text("⚠️ $routeError", color = Color.White, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }

            // ── Route selection card ──
            if (showRouteOptions && routeOptions.isNotEmpty()) {
                Card(
                    shape     = RoundedCornerShape(16.dp),
                    colors    = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier              = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                "Choose a route",
                                style      = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color      = Color.Black
                            )
                            Text(
                                "to ${selectedPlace?.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        routeOptions.forEachIndexed { index, option ->
                            val isSelected = index == selectedRouteIndex
                            val color      = routeColors.getOrElse(index) { Color.Gray }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { selectedRouteIndex = index }
                                    .then(
                                        if (isSelected)
                                            Modifier.border(2.dp, color, RoundedCornerShape(12.dp))
                                        else
                                            Modifier
                                    ),
                                shape  = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected)
                                        color.copy(alpha = 0.08f)
                                    else
                                        Color(0xFFF5F5F5)
                                )
                            ) {
                                Row(
                                    modifier              = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment     = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Color dot
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .background(color, RoundedCornerShape(50))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            option.label,
                                            style      = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color      = if (isSelected) color else Color.Black
                                        )
                                        Text(
                                            "${option.distanceText} · ${option.durationText} walk",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.Gray
                                        )
                                    }
                                    if (isSelected) {
                                        Text("✓", color = color, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Start button
                        Button(
                            onClick = {
                                val chosen = routeOptions.getOrNull(selectedRouteIndex)
                                if (chosen != null) {
                                    navigationPath   = chosen.polylinePoints
                                    routeDistance    = chosen.distanceText
                                    routeDuration    = chosen.durationText
                                    navSteps         = chosen.steps
                                    currentStepIndex = 0
                                    isNavigating     = true
                                    showRouteOptions = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp),
                            colors   = ButtonDefaults.buttonColors(
                                containerColor = routeColors.getOrElse(selectedRouteIndex) { Color(0xFF1A73E8) }
                            )
                        ) {
                            Text(
                                "🚶 Start Navigation",
                                color    = Color.White,
                                modifier = Modifier.padding(vertical = 4.dp),
                                style    = MaterialTheme.typography.titleSmall
                            )
                        }

                        TextButton(
                            onClick = {
                                selectedPlace    = null
                                navigationPath   = emptyList()
                                routeOptions     = emptyList()
                                showRouteOptions = false
                                searchQuery      = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel", color = Color.Gray)
                        }
                    }
                }
            }

            // Room card
            roomSearchResult?.let { result ->
                if (isNavigating) {
                    Card(
                        shape     = RoundedCornerShape(12.dp),
                        colors    = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier              = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("🚪", style = MaterialTheme.typography.titleMedium)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(result.roomName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.Black)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Card(shape = RoundedCornerShape(4.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1A73E8))) {
                                        Text(result.floorName, color = Color.White, style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                    Text("·", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                                    Text(result.buildingName, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                            }
                            IconButton(onClick = { roomSearchResult = null }) {
                                Text("✕", color = Color.Gray)
                            }
                        }
                    }
                }
            }

            // Step card
            if (isNavigating && navSteps.isNotEmpty() && !isLoadingRoute) {
                navSteps.getOrNull(currentStepIndex)?.let { step ->
                    Card(
                        shape     = RoundedCornerShape(12.dp),
                        colors    = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier              = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("↗️", style = MaterialTheme.typography.titleMedium)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(step.instruction, style = MaterialTheme.typography.bodyMedium, color = Color.Black)
                                Text("${step.distanceText}  •  Step ${currentStepIndex + 1} of ${navSteps.size}",
                                    style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                            }
                        }
                    }
                }
            }

            // Navigation bar
            if (isNavigating && selectedPlace != null) {
                Card(
                    shape     = RoundedCornerShape(16.dp),
                    colors    = CardDefaults.cardColors(containerColor = Color(0xFF1A73E8)),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Row(
                        modifier              = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (isLoadingRoute) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else {
                                Text("🧭", style = MaterialTheme.typography.titleLarge)
                            }
                            Column {
                                Text(
                                    if (isLoadingRoute) "Finding route..." else "Navigating to",
                                    color = Color.White.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(selectedPlace!!.name, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                if (routeDistance.isNotEmpty()) {
                                    Text("$routeDistance · $routeDuration walk", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                                } else if (!isLoadingRoute) {
                                    state.position?.let { from ->
                                        val dist = floatArrayOf(0f)
                                        android.location.Location.distanceBetween(
                                            from.latitude, from.longitude,
                                            selectedPlace!!.position.latitude,
                                            selectedPlace!!.position.longitude, dist
                                        )
                                        Text(
                                            if (dist[0] >= 1000) "${"%.1f".format(dist[0] / 1000)} km away"
                                            else "${"%.0f".format(dist[0])} m away",
                                            color = Color.White.copy(alpha = 0.9f),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                        TextButton(onClick = {
                            selectedPlace    = null
                            navigationPath   = emptyList()
                            isNavigating     = false
                            searchQuery      = ""
                            navSteps         = emptyList()
                            isLoadingRoute   = false
                            routeError       = ""
                            roomSearchResult = null
                            routeOptions     = emptyList()
                            showRouteOptions = false
                        }) {
                            Text("✕ Stop", color = Color.White)
                        }
                    }
                }
            }

            // Places list
            if (showPlacesList) {
                Card(
                    modifier  = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                    shape     = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    colors    = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(16.dp)
                ) {
                    Column {
                        Row(
                            modifier              = Modifier.fillMaxWidth().background(Color(0xFF1A73E8))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("🗺️", style = MaterialTheme.typography.titleMedium)
                                Text("Campus Places", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("(${allCampusPlaces.size})", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { showPlacesList = false }) {
                                Text("✕", color = Color.White)
                            }
                        }
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(allCampusPlaces) { place ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable {
                                            showPlacesList = false
                                            if (place.name in buildingPlaceNames) {
                                                selectedBuildingForInfo = place
                                            } else {
                                                startNavigation(place)
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment     = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        if (place.name in buildingPlaceNames) "🏢" else "●",
                                        color = if (place.name in buildingPlaceNames) Color(0xFF4285F4) else Color(0xFFDC3232),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(place.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = Color.Black)
                                        Text(
                                            if (place.name in buildingPlaceNames) "Tap to view info & navigate"
                                            else "IIITDM Kurnool · Tap to navigate",
                                            style = MaterialTheme.typography.bodySmall, color = Color.Gray
                                        )
                                    }
                                    Text("→", color = Color(0xFF1A73E8), style = MaterialTheme.typography.titleMedium)
                                }
                                HorizontalDivider(color = Color.Gray.copy(alpha = 0.1f), thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }

            // Bottom row
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.Bottom
            ) {
                SmallFloatingActionButton(
                    onClick        = { showDebug = !showDebug },
                    containerColor = Color.Black.copy(alpha = 0.7f)
                ) {
                    Text("📊", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment     = Alignment.Bottom
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f))) {
                            Text("Places", color = Color.White, style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                        FloatingActionButton(
                            onClick        = { showPlacesList = !showPlacesList },
                            containerColor = Color.White,
                            modifier       = Modifier.size(48.dp)
                        ) {
                            Text("🗺️", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f))) {
                            Text("My Location", color = Color.White, style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                        }
                        FloatingActionButton(
                            onClick = {
                                isFollowingUser = true
                                val pos = state.position ?: return@FloatingActionButton
                                isProgrammaticMove = true
                                coroutineScope.launch {
                                    cameraPositionState.animate(
                                        update = CameraUpdateFactory.newCameraPosition(
                                            CameraPosition.Builder()
                                                .target(pos).zoom(19f)
                                                .bearing(state.bearing).tilt(45f).build()
                                        ),
                                        durationMs = 500
                                    )
                                }
                            },
                            containerColor = Color.Red
                        ) {
                            Text("📍", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }

        if (!state.hasFirstFix && !forceShowMap) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.8f)),
                    shape  = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier            = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator(color = Color(0xFF4285F4))
                        Text("Getting your location...", color = Color.White, style = MaterialTheme.typography.bodyLarge)
                        Text("Make sure GPS is enabled", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (showDebug) DebugOverlay(state = state)

        selectedBuildingForInfo?.let { place ->
            BuildingInfoDialog(
                place      = place,
                onDismiss  = { selectedBuildingForInfo = null },
                onNavigate = { startNavigation(place) }
            )
        }
    }
}

// ─── Building Info Dialog ─────────────────────────────────────────

@Composable
fun BuildingInfoDialog(
    place:     CampusPlace,
    onDismiss:  () -> Unit,
    onNavigate: () -> Unit
) {
    val info = buildingInfoMap[place.name]

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor   = Color.White,
        shape            = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🏢", style = MaterialTheme.typography.titleLarge)
                Text(place.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        },
        text = {
            if (info == null) {
                Text("Info coming soon", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(info.floors) { floor ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .background(Color(0xFF1A73E8), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("🏗", style = MaterialTheme.typography.bodySmall)
                                Text(floor.floorName, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            floor.rooms.forEach { room ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(6.dp).background(Color(0xFF4285F4), RoundedCornerShape(50)))
                                    Text(room, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDismiss(); onNavigate() },
                shape   = RoundedCornerShape(10.dp),
                colors  = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8))
            ) {
                Text("🧭 Navigate Here", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color.Gray) }
        }
    )
}

// ─── Debug Overlay ────────────────────────────────────────────────

@Composable
fun DebugOverlay(state: LocationState) {
    Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.TopEnd) {
        Card(colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val sourceLabel = when (state.positionSource) {
                    PositionSource.GPS_EKF     -> "🛰 GPS + EKF"
                    PositionSource.MAP_MATCHED -> "🗺 Map Matched"
                    PositionSource.WIFI        -> "📶 WiFi Indoor"
                }
                Text(sourceLabel, color = when (state.positionSource) {
                    PositionSource.GPS_EKF     -> Color(0xFF4285F4)
                    PositionSource.MAP_MATCHED -> Color(0xFF34A853)
                    PositionSource.WIFI        -> Color(0xFFFF6D00)
                }, style = MaterialTheme.typography.labelLarge)
                HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                Text("📍 GPS: ${"%.1f".format(state.accuracyMeters)}m",
                    color = when {
                        state.accuracyMeters < 5f  -> Color(0xFF34A853)
                        state.accuracyMeters < 15f -> Color.Yellow
                        else                       -> Color(0xFFFF6D00)
                    }, style = MaterialTheme.typography.bodySmall)
                Text("🎯 EKF: ${"%.1f".format(state.uncertainty)}m", color = Color.White, style = MaterialTheme.typography.bodySmall)
                state.position?.let { pos ->
                    Text("📌 ${"%.6f".format(pos.latitude)}, ${"%.6f".format(pos.longitude)}", color = Color(0xFF4ECDC4), style = MaterialTheme.typography.bodySmall)
                }
                Text("⚡ ${"%.1f".format(state.speedMps * 3.6f)} km/h  🧭 ${"%.0f".format(state.bearing)}°", color = Color.White, style = MaterialTheme.typography.bodySmall)
                if (state.stepCount > 0) Text("👣 Steps: ${state.stepCount}", color = Color.White, style = MaterialTheme.typography.bodySmall)
                if (state.isMapMatched) Text("✅ On path (${"%.1f".format(state.distanceToPath)}m)", color = Color(0xFF34A853), style = MaterialTheme.typography.bodySmall)
                if (state.wifiConfidence > 0.3f) Text("📶 ${state.wifiLocation} (${"%.0f".format(state.wifiConfidence * 100)}%)", color = Color(0xFFFF6D00), style = MaterialTheme.typography.bodySmall)
                state.rawGpsPosition?.let { raw ->
                    state.position?.let { filtered ->
                        val dist = floatArrayOf(0f)
                        android.location.Location.distanceBetween(raw.latitude, raw.longitude, filtered.latitude, filtered.longitude, dist)
                        Text("🔬 Correction: ${"%.2f".format(dist[0])}m", color = Color(0xFFFFD93D), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}