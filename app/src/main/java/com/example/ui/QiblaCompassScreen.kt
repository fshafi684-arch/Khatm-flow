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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.OverpassMosquesRepository
import com.example.domain.LocationHelper
import com.example.domain.QiblaCalculator
import com.example.model.AppLanguage
import com.example.model.CityPreset
import com.example.ui.theme.BrushedGold
import com.example.ui.theme.DeepEmerald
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

    // Live hardware compass sensor listener with automatic runtime fallback and DisplayManager rotation remapping
    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val geoRotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationVector == null && geoRotationVector == null && (accel == null || magnet == null)) {
            sensorAvailable = false
            return@DisposableEffect onDispose {}
        }

        val handler = Handler(Looper.getMainLooper())
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false
        var smoothedAzimuth = Float.NaN
        var receivedHeadingEvent = false
        var fallbackRegistered = false
        var uprightMode = false
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        fun updateHeadingFromRotationMatrix() {
            // Check tilt angle relative to world vertical (rotationMatrix[8] == cos(tilt))
            val zComponent = abs(rotationMatrix[8])
            if (zComponent < 0.30f) {
                uprightMode = true
            } else if (zComponent > 0.50f) {
                uprightMode = false
            }
            isPhoneTilted = zComponent < 0.50f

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
            val rawAzimuthRad = orientationAngles[0]
            if (rawAzimuthRad.isNaN() || rawAzimuthRad.isInfinite()) return

            val magneticAzimuth = Math.toDegrees(rawAzimuthRad.toDouble()).toFloat()
            val trueAzimuth = (magneticAzimuth + currentDeclination + 360f) % 360f

            smoothedAzimuth = if (smoothedAzimuth.isNaN()) {
                trueAzimuth
            } else {
                val delta = QiblaCalculator.shortestAngleDelta(smoothedAzimuth, trueAzimuth)
                (smoothedAzimuth + delta * 0.22f + 360f) % 360f
            }

            receivedHeadingEvent = true
            sensorTimedOut = false
            hasSensorReading = true
            deviceAzimuthDeg = smoothedAzimuth
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        val values = if (event.values.size > 4) {
                            event.values.copyOfRange(0, 4)
                        } else {
                            event.values
                        }
                        runCatching {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
                        }.onSuccess {
                            updateHeadingFromRotationMatrix()
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size >= 3) {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                            if (hasGeomagnetic && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                updateHeadingFromRotationMatrix()
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (event.values.size >= 3) {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasGeomagnetic = true
                            if (hasGravity && SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                                updateHeadingFromRotationMatrix()
                            }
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

        val fallbackRunnable = Runnable {
            if (!receivedHeadingEvent && !fallbackRegistered) {
                fallbackRegistered = true
                geoRotationVector?.let {
                    sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
                }
                if (accel != null && magnet != null) {
                    sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                    sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
                }
            }
        }

        val timeoutRunnable = Runnable {
            if (!receivedHeadingEvent) {
                sensorTimedOut = true
            }
        }

        if (rotationVector != null) {
            sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            handler.postDelayed(fallbackRunnable, 1200L)
        } else {
            fallbackRegistered = true
            geoRotationVector?.let {
                sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
            }
            if (accel != null && magnet != null) {
                sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
            }
        }
        handler.postDelayed(timeoutRunnable, 3000L)

        onDispose {
            handler.removeCallbacks(fallbackRunnable)
            handler.removeCallbacks(timeoutRunnable)
            sensorManager.unregisterListener(listener)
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .testTag("qibla_compass_screen")
    ) {
        // Emerald Top Bar matching Screenshot 3
        Surface(color = DeepEmerald, contentColor = Color.White) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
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

                Text(
                    text = IslamicToolsStrings.qiblaHeader(language),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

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
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Alignment Status Pill (never falsely reports aligned before real sensor events arrive)
            val statusText = when {
                !sensorAvailable || sensorTimedOut -> {
                    if (isAmharic) "ቂብላ ከሰሜን ${qiblaBearing.roundToInt()}° ($cardinal)"
                    else "Face ${qiblaBearing.roundToInt()}° $cardinal from North"
                }
                !hasSensorReading -> {
                    if (isAmharic) "ኮምፓስ እየተስተካከለ ነው…" else "Waiting for compass…"
                }
                isAligned -> IslamicToolsStrings.qiblaAligned(language)
                else -> IslamicToolsStrings.qiblaTurnHint(language, relativeAngle.roundToInt())
            }
            val statusBg = when {
                isAligned -> DeepEmerald
                !sensorAvailable || sensorTimedOut -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
            }
            val statusFg = when {
                isAligned -> Color.White
                !sensorAvailable || sensorTimedOut -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onPrimaryContainer
            }
            Surface(
                shape = CircleShape,
                color = statusBg,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .testTag("qibla_status_pill")
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = statusFg,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            // Compass Dial matching Screenshot 3
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .aspectRatio(1f)
            ) {
                // Soft outer dial shadow ring
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 8.dp,
                    border = BorderStroke(
                        width = if (isAligned) 3.dp else 1.5.dp,
                        color = if (isAligned) DeepEmerald else Color(0xFFE6EEF2)
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {}

                val dialBgRing = Color(0xFFF1F5F8)
                val dotColor = Color(0xFFB6C6D6)
                val hubYellow = Color(0xFFFFD600)
                val kaabaDark = Color(0xFF1A1A1A)

                // Rotating Dial Dots & Cardinal Badges
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f

                    drawCircle(
                        color = dialBgRing,
                        radius = radius * 0.94f,
                        center = center,
                        style = Stroke(width = radius * 0.03f)
                    )

                    rotate(degrees = animatedDialRotation, pivot = center) {
                        // 12 radial dots around dial matching Screenshot 3
                        val dotRingRadius = radius * 0.78f
                        for (i in 0 until 12) {
                            if (i % 3 == 0) continue // Space for N/E/S/W badges
                            val angleRad = (i * 30.0 - 90.0) * PI / 180.0
                            val dx = center.x + (dotRingRadius * cos(angleRad)).toFloat()
                            val dy = center.y + (dotRingRadius * sin(angleRad)).toFloat()
                            drawCircle(
                                color = dotColor,
                                radius = radius * 0.025f,
                                center = Offset(dx, dy)
                            )
                        }
                    }
                }

                // Rotating N / E / S / W green circle badges
                CardinalBadgeBox(
                    label = "N",
                    angleDeg = animatedDialRotation,
                    modifier = Modifier.fillMaxSize()
                )
                CardinalBadgeBox(
                    label = "E",
                    angleDeg = animatedDialRotation + 90f,
                    modifier = Modifier.fillMaxSize()
                )
                CardinalBadgeBox(
                    label = "S",
                    angleDeg = animatedDialRotation + 180f,
                    modifier = Modifier.fillMaxSize()
                )
                CardinalBadgeBox(
                    label = "W",
                    angleDeg = animatedDialRotation + 270f,
                    modifier = Modifier.fillMaxSize()
                )

                // Qibla Tapered Emerald Needle + Yellow Hub + Kaaba Icon
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f

                    rotate(degrees = animatedNeedleRotation, pivot = center) {
                        val needleTipY = center.y - radius * 0.62f
                        val needleBaseHalfW = radius * 0.13f

                        // Tapered Emerald Needle
                        val needlePath = Path().apply {
                            moveTo(center.x, needleTipY)
                            lineTo(center.x - needleBaseHalfW, center.y)
                            lineTo(center.x + needleBaseHalfW, center.y)
                            close()
                        }
                        drawPath(path = needlePath, color = DeepEmerald)

                        // Light shaded half for 3D depth like Screenshot 3
                        val needleShadePath = Path().apply {
                            moveTo(center.x, needleTipY)
                            lineTo(center.x, center.y)
                            lineTo(center.x + needleBaseHalfW, center.y)
                            close()
                        }
                        drawPath(path = needleShadePath, color = Color(0xFF19B582))

                        // Gold Teardrop Pin around Kaaba at tip
                        val pinCenterY = center.y - radius * 0.64f
                        drawCircle(
                            color = hubYellow,
                            radius = radius * 0.145f,
                            center = Offset(center.x, pinCenterY)
                        )
                        val pinPoint = Path().apply {
                            moveTo(center.x - radius * 0.12f, pinCenterY + radius * 0.04f)
                            lineTo(center.x + radius * 0.12f, pinCenterY + radius * 0.04f)
                            lineTo(center.x, pinCenterY + radius * 0.24f)
                            close()
                        }
                        drawPath(pinPoint, color = hubYellow)

                        // Minimalist Kaaba Cube + Gold Kiswah band inside pin
                        val cubeSize = radius * 0.15f
                        val cubeLeft = center.x - cubeSize / 2f
                        val cubeTop = pinCenterY - cubeSize / 2f
                        drawRoundRect(
                            color = kaabaDark,
                            topLeft = Offset(cubeLeft, cubeTop),
                            size = Size(cubeSize, cubeSize),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRect(
                            color = BrushedGold,
                            topLeft = Offset(cubeLeft, cubeTop + cubeSize * 0.22f),
                            size = Size(cubeSize, cubeSize * 0.18f)
                        )

                        // Large Yellow Center Hub matching Screenshot 3
                        drawCircle(
                            color = Color.White,
                            radius = radius * 0.205f,
                            center = center
                        )
                        drawCircle(
                            color = hubYellow,
                            radius = radius * 0.175f,
                            center = center
                        )
                    }
                }
            }

            // Bottom Readout Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = DeepEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${qiblaBearing.roundToInt()}° ${QiblaCalculator.cardinalDirectionLabel(qiblaBearing)}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = DeepEmerald
                            )
                            Text(
                                text = IslamicToolsStrings.qiblaTitle(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$distanceKm km",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (language == AppLanguage.AMHARIC) "ወደ መካ" else "To Makkah",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                if (isAmharic) {
                                    "ለተሻለ ትክክለኛነት ስልክዎን ጠፍጣፋ አድርገው ይያዙ።"
                                } else {
                                    "Hold your phone flat for best compass accuracy."
                                }
                            }
                            lowAccuracyWarning -> IslamicToolsStrings.qiblaCalibrationTip(language)
                            else -> IslamicToolsStrings.qiblaDistanceLabel(language, distanceKm)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun CardinalBadgeBox(
    label: String,
    angleDeg: Float,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier) {
        val radiusDp = minOf(maxWidth, maxHeight) / 2f
        val dist = radiusDp * 0.78f
        val rad = (angleDeg - 90.0) * PI / 180.0
        val offsetX = dist * cos(rad).toFloat()
        val offsetY = dist * sin(rad).toFloat()
        Surface(
            shape = CircleShape,
            color = DeepEmerald,
            modifier = Modifier
                .align(Alignment.Center)
                .androidxOffset(offsetX, offsetY)
                .size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

private fun Modifier.androidxOffset(
    x: androidx.compose.ui.unit.Dp,
    y: androidx.compose.ui.unit.Dp
): Modifier = this.offset(x = x, y = y)
