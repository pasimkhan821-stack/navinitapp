package com.example.naviniti

import android.Manifest
import android.content.Intent
import android.location.LocationManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppEntry()
            }
        }
    }
}

// ─── App Entry — shows splash then permissions ────────────────────

@Composable
fun AppEntry() {
    var showSplash by remember { mutableStateOf(true) }

    if (showSplash) {
        SplashScreen(onFinished = { showSplash = false })
    } else {
        PermissionScreen()
    }
}

// ─── Splash Screen ────────────────────────────────────────────────

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(2800)
        onFinished()
    }

    // Pulsing dots animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val dot1Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation    = tween(600, easing = EaseInOut),
            repeatMode   = RepeatMode.Reverse,
            initialStartOffset = StartOffset(0)
        ), label = "dot1"
    )
    val dot2Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation    = tween(600, easing = EaseInOut),
            repeatMode   = RepeatMode.Reverse,
            initialStartOffset = StartOffset(200)
        ), label = "dot2"
    )
    val dot3Alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation    = tween(600, easing = EaseInOut),
            repeatMode   = RepeatMode.Reverse,
            initialStartOffset = StartOffset(400)
        ), label = "dot3"
    )

    AnimatedVisibility(
        visible = visible,
        enter   = fadeIn(animationSpec = tween(600)),
        exit    = fadeOut(animationSpec = tween(400))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            // ── Campus image — full screen ──
            Image(
                painter            = painterResource(id = R.drawable.campus),
                contentDescription = "IIITDM Kurnool Campus",
                modifier           = Modifier.fillMaxSize(),
                contentScale       = ContentScale.Crop
            )

            // ── Dark gradient overlay at bottom ──
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.5f),
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // ── Bottom content ──
            Column(
                modifier            = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 60.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // App name
                Text(
                    text       = "NavIniti",
                    fontSize   = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color      = Color.White,
                    letterSpacing = 2.sp
                )

                // Subtitle
                Text(
                    text      = "IIITDM Kurnool Campus Navigator",
                    fontSize  = 13.sp,
                    color     = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Pulsing loading dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dot1Alpha)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dot2Alpha)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dot3Alpha)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

// ─── GPS check ───────────────────────────────────────────────────

@Composable
fun isGpsEnabled(): Boolean {
    val context   = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var gpsEnabled by remember {
        val lm = context.getSystemService(LocationManager::class.java)
        mutableStateOf(lm.isProviderEnabled(LocationManager.GPS_PROVIDER))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val lm = context.getSystemService(LocationManager::class.java)
                gpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return gpsEnabled
}

// ─── Permission Screen ────────────────────────────────────────────

@Composable
fun PermissionScreen() {
    val context = LocalContext.current

    var permissionGranted by remember { mutableStateOf(false) }
    var permissionDenied  by remember { mutableStateOf(false) }
    var showRationale     by remember { mutableStateOf(false) }

    val gpsOn = isGpsEnabled()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine   = permissions[Manifest.permission.ACCESS_FINE_LOCATION]   == true
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fine || coarse) {
            permissionGranted = true
            permissionDenied  = false
        } else {
            permissionDenied  = true
            permissionGranted = false
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    when {

        !permissionGranted && !permissionDenied -> {
            // Waiting for permission dialog response — show campus bg
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter            = painterResource(id = R.drawable.campus),
                    contentDescription = null,
                    modifier           = Modifier.fillMaxSize(),
                    contentScale       = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                )
                CircularProgressIndicator(
                    color    = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        permissionDenied -> {
            Box(
                modifier         = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Blurred campus bg
                Image(
                    painter            = painterResource(id = R.drawable.campus),
                    contentDescription = null,
                    modifier           = Modifier
                        .fillMaxSize()
                        .alpha(0.3f),
                    contentScale       = ContentScale.Crop
                )
                Card(
                    modifier  = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    shape     = RoundedCornerShape(20.dp),
                    colors    = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(
                        modifier            = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("📍", style = MaterialTheme.typography.displayMedium)
                        Text(
                            "Location Permission Required",
                            style     = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "NavIniti needs access to your location to show your position on the campus map and navigate you to destinations.",
                            style     = MaterialTheme.typography.bodyMedium,
                            color     = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                permissionDenied = false
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp),
                            colors   = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text(
                                "Allow Location Access",
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        OutlinedButton(
                            onClick  = { showRationale = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp)
                        ) {
                            Text("Why is this needed?")
                        }
                    }
                }
            }

            if (showRationale) {
                AlertDialog(
                    onDismissRequest = { showRationale = false },
                    title   = { Text("Why location access?") },
                    text    = {
                        Text(
                            "NavIniti uses your GPS location to:\n\n" +
                                    "• Show your position on the IIITDM Kurnool campus map\n" +
                                    "• Navigate you to buildings, hostels and facilities\n" +
                                    "• Update your position as you walk\n\n" +
                                    "Your location is never stored or shared outside the app."
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showRationale = false }) {
                            Text("Got it")
                        }
                    }
                )
            }
        }

        permissionGranted && !gpsOn -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter            = painterResource(id = R.drawable.campus),
                    contentDescription = null,
                    modifier           = Modifier
                        .fillMaxSize()
                        .alpha(0.3f),
                    contentScale       = ContentScale.Crop
                )
                Card(
                    modifier  = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                        .align(Alignment.Center),
                    shape     = RoundedCornerShape(20.dp),
                    colors    = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    Column(
                        modifier            = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("🛰", style = MaterialTheme.typography.displayMedium)
                        Text(
                            "Turn On Location",
                            style     = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Your GPS is turned off. NavIniti needs location services to show your position on the campus map.",
                            style     = MaterialTheme.typography.bodyMedium,
                            color     = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                settingsLauncher.launch(
                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape    = RoundedCornerShape(12.dp),
                            colors   = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF34A853)
                            )
                        ) {
                            Text(
                                "Open Location Settings",
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        permissionGranted && gpsOn -> {
            val trackingViewModel: TrackingViewModel = viewModel()
            MapScreen(viewModel = trackingViewModel)
        }
    }
}