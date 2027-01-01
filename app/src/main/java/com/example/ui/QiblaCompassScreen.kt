package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import com.example.data.OverpassMosquesRepository
import com.example.domain.LocationHelper
import com.example.domain.QiblaCalculator
import com.example.model.AppLanguage
import com.example.model.CityPreset
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.LocalKhatmDarkTheme
import com.example.ui.theme.QiblaCanvasSage
import com.example.ui.theme.QiblaHeaderOlive
import com.example.ui.theme.QiblaNeedleGreen
import com.example.ui.theme.QiblaNorthCoral
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

/**
 * Live Qibla Compass Indicator matching Screenshot 3:
 * - Clean emerald top bar ("Qibla / قبلة")
 * - White compass dial with hour-style dots and green N/E/S/W badges
 * - Tapered emerald pointer needle + yellow center hub + Kaaba emblem
 * - Uses SensorManager (Rotation Vector with Accelerometer+Magnetometer fallback)
 *   and DisplayManager rotation remapping per Android guidelines.
 */
@Composable
fun QiblaCompassScreen(
    language: AppLanguage,
    savedLat: Double?,
    savedLon: Double?,
    cityPreset: CityPreset,
    locationLabel: String,
    onLocationDetected: (Double, Double) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val view = LocalView.current
    val fallbackCoords = remember(cityPreset) {
        OverpassMosquesRepository.defaultCoordsForCityPreset(cityPreset)
    }
    var activeLat by remember(savedLat, fallbackCoords) { mutableStateOf(savedLat ?: fallbackCoords.first) }
    var activeLon by remember(savedLon, fallbackCoords) { mutableStateOf(savedLon ?: fallbackCoords.second) }
    var activeLabel by remember(locationLabel) { mutableStateOf(locationLabel) }

    val qiblaBearing = remember(activeLat, activeLon) {
        QiblaCalculator.bearingDegreesFromNorth(activeLat, activeLon)
    }
    val distanceKm = remember(activeLat, activeLon) {
        QiblaCalculator.distanceToKaabaKm(activeLat, activeLon).roundToInt()
    }
    val declinationDeg = remember(activeLat, activeLon) {
        runCatching {
            GeomagneticField(
                activeLat.toFloat(),
                activeLon.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)
    }
    val currentDeclination by rememberUpdatedState(declinationDeg)
    val isAmharic = language == AppLanguage.AMHARIC

    var deviceAzimuthDeg by remember { mutableFloatStateOf(0f) }
    var hasSensorReading by remember { mutableStateOf(false) }
    var sensorAvailable by remember { mutableStateOf(true) }
    var sensorTimedOut by remember { mutableStateOf(false) }
    var lowAccuracyWarning by remember { mutableStateOf(false) }
    var isPhoneTilted by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    fun fetchGpsLocation(showUnavailableToast: Boolean) {
        coroutineScope.launch {
            val coords = LocationHelper.getCurrentCoordinates(context)
            if (coords != null) {
                activeLat = coords.first
                activeLon = coords.second
                activeLabel = if (isAmharic) "የጂፒኤስ አካባቢ" else "GPS Location"
                onLocationDetected(coords.first, coords.second)
                onShowMessage(
                    if (isAmharic) "የጂፒኤስ አካባቢ ተዘምኗል" else "GPS location updated"
                )
            } else if (showUnavailableToast) {
                onShowMessage(
                    if (isAmharic) "ጂፒኤስ አልተገኘም — የ$activeLabel አካባቢ ጥቅም ላይ ውሏል"
                    else "GPS unavailable — using $activeLabel"
                )
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsLocation(showUnavailableToast = true)
        } else {
            onShowMessage(
                if (isAmharic) "የአካባቢ ፈቃድ አልተሰጠም" else "Location permission denied"
            )
        }
    }

    // Automatically refine coordinates when location permission is already granted
    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchGpsLocation(showUnavailableToast = false)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    // Live hardware compass sensor listener:
    // - Re-registers automatically on ON_RESUME / unregisters on ON_PAUSE
    // - Runs Rotation Vector alongside Accelerometer+Magnetometer (+ Geomagnetic RV / legacy Orientation)
    // - Automatically fails over to raw Accel+Mag if Rotation Vector emits zeros or freezes on an OEM ROM
    // - Uses DisplayManager rotation remapping across API 24-37+
    DisposableEffect(context, lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val geoRotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        @Suppress("DEPRECATION")
        val legacyOrientation = sensorManager.getDefaultSensor(Sensor.TYPE_ORIENTATION)

        val hasAnyCompassSensor = rotationVector != null ||
            geoRotationVector != null ||
            (accel != null && magnet != null) ||
            legacyOrientation != null

        if (!hasAnyCompassSensor) {
            sensorAvailable = false
            return@DisposableEffect onDispose {}
        }
        sensorAvailable = true

        val handler = Handler(Looper.getMainLooper())
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        var smoothedAzimuth = Float.NaN
        var receivedHeadingEvent = false
        var lastPrimaryVectorMs = 0L
        var uprightMode = false
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        fun applyAzimuthDegrees(magneticAzimuthDeg: Float) {
            if (magneticAzimuthDeg.isNaN() || magneticAzimuthDeg.isInfinite()) return
            val trueAzimuth = (magneticAzimuthDeg + currentDeclination + 360f) % 360f
            smoothedAzimuth = if (smoothedAzimuth.isNaN()) {
                trueAzimuth
            } else {
                val delta = QiblaCalculator.shortestAngleDelta(smoothedAzimuth, trueAzimuth)
                (smoothedAzimuth + delta * 0.24f + 360f) % 360f
            }
            receivedHeadingEvent = true
            sensorTimedOut = false
            hasSensorReading = true
            deviceAzimuthDeg = smoothedAzimuth
        }

        fun updateHeadingFromRotationMatrix() {
            // Smooth tilt hysteresis so holding the phone normally (0°-70°) never jumps axes
            val zComp = abs(rotationMatrix[8])
            if (zComp < 0.25f) {
                uprightMode = true
            } else if (zComp > 0.42f) {
                uprightMode = false
            }
            isPhoneTilted = zComp < 0.35f

            val rotation = view.display?.rotation
                ?: context.getSystemService(DisplayManager::class.java)
                    ?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                ?: Surface.ROTATION_0

            val (axisX, axisY) = if (uprightMode) {
                when (rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Z to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Z
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Z to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Z
                }
            } else {
                when (rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
            }

            if (!SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)) {
                return
            }
            SensorManager.getOrientation(remappedMatrix, orientationAngles)
            val magneticAzimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
            applyAzimuthDegrees(magneticAzimuth)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val nowMs = android.os.SystemClock.elapsedRealtime()
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        if (event.values.size < 3) return
                        val x = event.values[0]
                        val y = event.values[1]
                        val z = event.values[2]
                        val normSq = x * x + y * y + z * z
                        // Reject degenerate zero/NaN vectors emitted by some OEMs without gyroscope fusion
                        if (!normSq.isFinite() || (normSq < 1e-6f && event.values.getOrElse(3) { 0f } == 0f)) {
                            return
                        }
                        runCatching {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        }.onSuccess {
                            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                                lastPrimaryVectorMs = nowMs
                            } else if (nowMs - lastPrimaryVectorMs < 1200L) {
                                return@onSuccess
                            }
                            updateHeadingFromRotationMatrix()
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size < 3) return
                        if (!hasGravity) {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                        } else {
                            val alpha = 0.80f
                            gravity[0] = alpha * gravity[0] + (1f - alpha) * event.values[0]
                            gravity[1] = alpha * gravity[1] + (1f - alpha) * event.values[1]
                            gravity[2] = alpha * gravity[2] + (1f - alpha) * event.values[2]
                        }
                        val rvActive = (nowMs - lastPrimaryVectorMs) < 1200L
                        if (!rvActive && hasGeomagnetic &&
                            SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                        ) {
                            updateHeadingFromRotationMatrix()
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (event.values.size < 3) return
                        if (!hasGeomagnetic) {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasGeomagnetic = true
                        } else {
                            val alpha = 0.72f
                            geomagnetic[0] = alpha * geomagnetic[0] + (1f - alpha) * event.values[0]
                            geomagnetic[1] = alpha * geomagnetic[1] + (1f - alpha) * event.values[1]
                            geomagnetic[2] = alpha * geomagnetic[2] + (1f - alpha) * event.values[2]
                        }
                        val rvActive = (nowMs - lastPrimaryVectorMs) < 1200L
                        if (!rvActive && hasGravity &&
                            SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)
                        ) {
                            updateHeadingFromRotationMatrix()
                        }
                    }
                    @Suppress("DEPRECATION")
                    Sensor.TYPE_ORIENTATION -> {
                        val rvActive = (nowMs - lastPrimaryVectorMs) < 1200L
                        if (!rvActive && !(hasGravity && hasGeomagnetic) && event.values.isNotEmpty()) {
                            applyAzimuthDegrees(event.values[0])
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD ||
                    sensor?.type == Sensor.TYPE_ROTATION_VECTOR ||
                    sensor?.type == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR
                ) {
                    lowAccuracyWarning = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }

        val timeoutRunnable = Runnable {
            if (!receivedHeadingEvent) {
                sensorTimedOut = true
            }
        }

        var isRegistered = false
        fun registerAllSensors() {
            if (isRegistered) return
            isRegistered = true
            rotationVector?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
            }
            geoRotationVector?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
            }
            if (accel != null && magnet != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
                sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_GAME)
            }
            if (rotationVector == null && geoRotationVector == null && (accel == null || magnet == null)) {
                legacyOrientation?.let {
                    sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
            }
            handler.removeCallbacks(timeoutRunnable)
            if (!receivedHeadingEvent) {
                handler.postDelayed(timeoutRunnable, 3500L)
            }
        }

        fun unregisterAllSensors() {
            if (!isRegistered) return
            isRegistered = false
            handler.removeCallbacks(timeoutRunnable)
            sensorManager.unregisterListener(listener)
        }

        registerAllSensors()

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerAllSensors()
                Lifecycle.Event.ON_PAUSE -> unregisterAllSensors()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterAllSensors()
        }
    }

    val relativeAngle = QiblaCalculator.relativeQiblaAngle(deviceAzimuthDeg, qiblaBearing)
    val isAligned = hasSensorReading && abs(relativeAngle) <= 6f
    val cardinal = QiblaCalculator.cardinalDirectionLabel(qiblaBearing)

    // Unwrap targets so crossing 359° <-> 0° never spins backward almost a full circle
    var continuousDialTarget by remember { mutableFloatStateOf(0f) }
    var continuousNeedleTarget by remember { mutableFloatStateOf(qiblaBearing.toFloat()) }

    LaunchedEffect(deviceAzimuthDeg, qiblaBearing, hasSensorReading) {
        if (hasSensorReading) {
            continuousDialTarget = QiblaCalculator.unwrapAngle(continuousDialTarget, -deviceAzimuthDeg)
            continuousNeedleTarget = QiblaCalculator.unwrapAngle(
                continuousNeedleTarget,
                qiblaBearing.toFloat() - deviceAzimuthDeg
            )
        } else {
            continuousDialTarget = QiblaCalculator.unwrapAngle(continuousDialTarget, 0f)
            continuousNeedleTarget = QiblaCalculator.unwrapAngle(continuousNeedleTarget, qiblaBearing.toFloat())
        }
    }

    val animatedDialRotation by animateFloatAsState(
        targetValue = continuousDialTarget,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.88f),
        label = "qibla_dial_rot"
    )
    val animatedNeedleRotation by animateFloatAsState(
        targetValue = continuousNeedleTarget,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.88f),
        label = "qibla_needle_rot"
    )

    val isDark = LocalKhatmDarkTheme.current
    val canvasBg = if (isDark) MaterialTheme.colorScheme.background else QiblaCanvasSage
    val dialBg = if (isDark) MaterialTheme.colorScheme.surface else Color.White
    val primaryGreen = if (isDark) Color(0xFF34D399) else QiblaNeedleGreen
    val headerGreen = if (isDark) Color(0xFF1F3D19) else QiblaHeaderOlive
    val cardinalTextColor = if (isDark) Color(0xFFECF3F2) else Color(0xFF1C291B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .safeDrawingPadding()
            .testTag("qibla_compass_screen")
    ) {
        // Olive-Emerald Top Bar with Location Subtitle (Reference 1)
        Surface(color = headerGreen, contentColor = Color.White, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("qibla_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = IslamicToolsStrings.qiblaHeader(language),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            fetchGpsLocation(showUnavailableToast = true)
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    modifier = Modifier.testTag("qibla_locate_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Use GPS location",
                        tint = Color.White
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Centered Status Headline (Reference 1) — never falsely reports aligned before real sensor events
            val statusText = when {
                !sensorAvailable || sensorTimedOut -> {
                    if (isAmharic) "ቂብላ ከሰሜን ${qiblaBearing.roundToInt()}° ($cardinal)"
                    else "Qibla is ${qiblaBearing.roundToInt()}° $cardinal from North"
                }
                !hasSensorReading -> {
                    if (isAmharic) "ኮምፓስ እየተስተካከለ ነው…" else "Calibrating compass…"
                }
                isAligned -> IslamicToolsStrings.qiblaAligned(language)
                else -> IslamicToolsStrings.qiblaTurnHint(language, relativeAngle.roundToInt())
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp
                ),
                color = if (isAligned) primaryGreen else if (isDark) Color(0xFFECF3F2) else headerGreen,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .testTag("qibla_status_pill")
            )

            // Precision 60-Tick White Compass Dial with Outer N/E/S/W, Coral North Pointer & Green Qibla Needle
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(1f)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f
                    val dialRadius = outerRadius * 0.80f

                    // Clean white circular dial face
                    drawCircle(
                        color = dialBg,
                        radius = dialRadius,
                        center = center
                    )
                    drawCircle(
                        color = Color(0xFF1F2B1D).copy(alpha = 0.06f),
                        radius = dialRadius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    val degreePaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        color = android.graphics.Color.argb(
                            255,
                            if (isDark) 167 else 79,
                            if (isDark) 243 else 126,
                            if (isDark) 208 else 36
                        )
                        textSize = dialRadius * 0.115f
                        typeface = android.graphics.Typeface.create(
                            android.graphics.Typeface.DEFAULT,
                            android.graphics.Typeface.BOLD
                        )
                    }

                    // 60 tick marks + cardinal 0°/90°/180°/270° rotated with live heading
                    rotate(degrees = animatedDialRotation, pivot = center) {
                        for (i in 0 until 60) {
                            val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                            val isCardinal = i % 15 == 0
                            val isMajor = i % 5 == 0
                            val tickOuter = dialRadius * 0.94f
                            val tickInner = when {
                                isCardinal -> dialRadius * 0.78f
                                isMajor -> dialRadius * 0.86f
                                else -> dialRadius * 0.91f
                            }
                            if (!isCardinal && !isMajor && i % 2 == 1) continue
                            val x1 = center.x + (tickInner * cos(angleRad)).toFloat()
                            val y1 = center.y + (tickInner * sin(angleRad)).toFloat()
                            val x2 = center.x + (tickOuter * cos(angleRad)).toFloat()
                            val y2 = center.y + (tickOuter * sin(angleRad)).toFloat()
                            drawLine(
                                color = when {
                                    isCardinal -> headerGreen
                                    isMajor -> headerGreen.copy(alpha = 0.45f)
                                    else -> headerGreen.copy(alpha = 0.22f)
                                },
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = when {
                                    isCardinal -> 3.5.dp.toPx()
                                    isMajor -> 2.5.dp.toPx()
                                    else -> 1.2.dp.toPx()
                                },
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        }

                        // Inner 0°, 90°, 180°, 270° degree markers
                        val cardinals = listOf(0 to "0°", 90 to "90°", 180 to "180°", 270 to "270°")
                        drawIntoCanvas { canvas ->
                            val labelR = dialRadius * 0.65f
                            cardinals.forEach { (deg, text) ->
                                val rad = (deg - 90.0) * PI / 180.0
                                val lx = center.x + (labelR * cos(rad)).toFloat()
                                val ly = center.y + (labelR * sin(rad)).toFloat() + degreePaint.textSize * 0.34f
                                canvas.nativeCanvas.drawText(text, lx, ly, degreePaint)
                            }
                        }

                        // Coral-Red Magnetic North Pointer Needle (Reference 1)
                        val northPath = Path().apply {
                            moveTo(center.x, center.y - dialRadius * 0.40f)
                            lineTo(center.x - dialRadius * 0.065f, center.y)
                            lineTo(center.x + dialRadius * 0.065f, center.y)
                            close()
                        }
                        drawPath(path = northPath, color = QiblaNorthCoral)
                    }

                    // Tall Green Tapered Qibla Needle + Teardrop Pin + Kaaba Cube
                    rotate(degrees = animatedNeedleRotation, pivot = center) {
                        val pinCenterY = center.y - dialRadius * 0.88f
                        val needleBaseHalfW = dialRadius * 0.115f
                        val needleTipY = pinCenterY + dialRadius * 0.22f

                        val qiblaPath = Path().apply {
                            moveTo(center.x, needleTipY)
                            lineTo(center.x - needleBaseHalfW, center.y)
                            lineTo(center.x + needleBaseHalfW, center.y)
                            close()
                        }
                        drawPath(path = qiblaPath, color = QiblaNeedleGreen)

                        // Center hub circle
                        drawCircle(
                            color = QiblaNeedleGreen,
                            radius = needleBaseHalfW,
                            center = center
                        )

                        // Green Teardrop Pin around Kaaba
                        val pinR = dialRadius * 0.225f
                        drawCircle(
                            color = QiblaNeedleGreen,
                            radius = pinR,
                            center = Offset(center.x, pinCenterY)
                        )
                        val pinTail = Path().apply {
                            moveTo(center.x - pinR * 0.78f, pinCenterY + pinR * 0.56f)
                            lineTo(center.x + pinR * 0.78f, pinCenterY + pinR * 0.56f)
                            lineTo(center.x, pinCenterY + pinR * 1.48f)
                            close()
                        }
                        drawPath(pinTail, color = QiblaNeedleGreen)

                        // 3D-styled Kaaba Cube with Gold Kiswah Band inside teardrop
                        val kHalf = pinR * 0.44f
                        val topY = pinCenterY - kHalf * 0.86f
                        val leftFace = Path().apply {
                            moveTo(center.x, pinCenterY - kHalf * 0.18f)
                            lineTo(center.x - kHalf, topY + kHalf * 0.36f)
                            lineTo(center.x - kHalf, pinCenterY + kHalf * 0.72f)
                            lineTo(center.x, pinCenterY + kHalf * 1.06f)
                            close()
                        }
                        val rightFace = Path().apply {
                            moveTo(center.x, pinCenterY - kHalf * 0.18f)
                            lineTo(center.x + kHalf, topY + kHalf * 0.36f)
                            lineTo(center.x + kHalf, pinCenterY + kHalf * 0.72f)
                            lineTo(center.x, pinCenterY + kHalf * 1.06f)
                            close()
                        }
                        val topFace = Path().apply {
                            moveTo(center.x, topY)
                            lineTo(center.x + kHalf, topY + kHalf * 0.36f)
                            lineTo(center.x, pinCenterY - kHalf * 0.18f)
                            lineTo(center.x - kHalf, topY + kHalf * 0.36f)
                            close()
                        }
                        drawPath(leftFace, color = Color(0xFF141414))
                        drawPath(rightFace, color = Color(0xFF2B2B2B))
                        drawPath(topFace, color = Color(0xFF3E3E3E))

                        // Gold Kiswah band on left & right faces
                        val bandLeft = Path().apply {
                            moveTo(center.x, pinCenterY + kHalf * 0.08f)
                            lineTo(center.x - kHalf, topY + kHalf * 0.62f)
                            lineTo(center.x - kHalf, topY + kHalf * 0.84f)
                            lineTo(center.x, pinCenterY + kHalf * 0.30f)
                            close()
                        }
                        val bandRight = Path().apply {
                            moveTo(center.x, pinCenterY + kHalf * 0.08f)
                            lineTo(center.x + kHalf, topY + kHalf * 0.62f)
                            lineTo(center.x + kHalf, topY + kHalf * 0.84f)
                            lineTo(center.x, pinCenterY + kHalf * 0.30f)
                            close()
                        }
                        drawPath(bandLeft, color = BrushedGold)
                        drawPath(bandRight, color = Color(0xFFF3CE5B))
                    }
                }

                // Outer Cardinal Letters N / E / S / W orbiting outside dial edge
                OuterCardinalLabel(
                    label = "N",
                    angleDeg = animatedDialRotation,
                    textColor = cardinalTextColor,
                    modifier = Modifier.fillMaxSize()
                )
                OuterCardinalLabel(
                    label = "E",
                    angleDeg = animatedDialRotation + 90f,
                    textColor = cardinalTextColor,
                    modifier = Modifier.fillMaxSize()
                )
                OuterCardinalLabel(
                    label = "S",
                    angleDeg = animatedDialRotation + 180f,
                    textColor = cardinalTextColor,
                    modifier = Modifier.fillMaxSize()
                )
                OuterCardinalLabel(
                    label = "W",
                    angleDeg = animatedDialRotation + 270f,
                    textColor = cardinalTextColor,
                    modifier = Modifier.fillMaxSize()
                )
            }
            }

            // Bottom Bearing Readout (Reference 1 style: label + bold degree number + concise guidance)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isAmharic) "የቂብላ አቅጣጫ ከሰሜን" else "Qibla direction from North",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f)
                )
                Text(
                    text = "${qiblaBearing.roundToInt()}°",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isDark) primaryGreen else headerGreen
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = primaryGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$cardinal • ${IslamicToolsStrings.qiblaDistanceLabel(language, distanceKm)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Text(
                    text = when {
                        !sensorAvailable || sensorTimedOut -> {
                            if (isAmharic) {
                                "የቀጥታ ኮምፓስ ሴንሰር ምላሽ አልሰጠም። እውነተኛ ሰሜንን በመጠቀም ቂብላው ${qiblaBearing.roundToInt()}° ($cardinal) ላይ ነው።"
                            } else {
                                "Live compass sensor unavailable on this device. Align with True North — Qibla is ${qiblaBearing.roundToInt()}° ($cardinal)."
                            }
                        }
                        isPhoneTilted && hasSensorReading -> {
                            if (isAmharic) "ለተሻለ ትክክለኛነት ስልክዎን ጠፍጣፋ አድርገው ይያዙ።"
                            else "Hold your phone flat for best compass accuracy."
                        }
                        lowAccuracyWarning -> IslamicToolsStrings.qiblaCalibrationTip(language)
                        else -> if (isAmharic) "ስልክዎን ከብረት ነገሮች ያርቁ።" else "Keep phone away from magnetic objects."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun OuterCardinalLabel(
    label: String,
    angleDeg: Float,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier) {
        val radiusDp = minOf(maxWidth, maxHeight) / 2f
        val dist = radiusDp * 0.90f
        val rad = (angleDeg - 90.0) * PI / 180.0
        val offsetX = dist * cos(rad).toFloat()
        val offsetY = dist * sin(rad).toFloat()
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp
            ),
            color = textColor,
            modifier = Modifier
                .align(Alignment.Center)
                .androidxOffset(offsetX, offsetY)
        )
    }
}

private fun Modifier.androidxOffset(
    x: androidx.compose.ui.unit.Dp,
    y: androidx.compose.ui.unit.Dp
): Modifier = this.offset(x = x, y = y)
