package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Accessible
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Woman
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.OverpassMosquesRepository
import com.example.domain.LocationHelper
import com.example.model.AppLanguage
import com.example.model.CityPreset
import com.example.model.MosqueMapStyle
import com.example.model.MosqueSearchPresets
import com.example.model.NearbyMosque
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.abs

@Composable
fun NearbyMosquesScreen(
    selectedMapStyle: MosqueMapStyle,
    savedLat: Double?,
    savedLon: Double?,
    cityPreset: CityPreset,
    locationLabel: String,
    onSelectMapStyle: (MosqueMapStyle) -> Unit,
    onLocationDetected: (Double, Double) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    language: AppLanguage = AppLanguage.AMHARIC
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val repository = remember { OverpassMosquesRepository() }

    val fallbackCoords = remember(cityPreset, savedLat, savedLon) {
        if (savedLat != null && savedLon != null) {
            savedLat to savedLon
        } else {
            OverpassMosquesRepository.defaultCoordsForCityPreset(cityPreset)
        }
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var searchCenter by remember { mutableStateOf(fallbackCoords) }
    var mapCenter by remember { mutableStateOf(fallbackCoords) }
    var userLocation by remember {
        mutableStateOf(if (savedLat != null && savedLon != null) savedLat to savedLon else null)
    }
    var radiusMeters by remember { mutableIntStateOf(3000) }
    var mosques by remember { mutableStateOf<List<NearbyMosque>>(emptyList()) }
    var selectedMosque by remember { mutableStateOf<NearbyMosque?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showStylePicker by remember { mutableStateOf(false) }
    var listExpanded by remember { mutableStateOf(false) }
    var isUsingFallbackArea by remember { mutableStateOf(savedLat == null || savedLon == null) }
    var fetchJob by remember { mutableStateOf<Job?>(null) }
    var hasCompletedInitialFetch by remember { mutableStateOf(false) }

    val density = context.resources.displayMetrics.density
    val isAmharic = language == AppLanguage.AMHARIC

    val mapView = remember(context) {
        MosqueMapStyles.initializeOsmdroid(context)
        MapView(context).apply {
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            setTileSource(MosqueMapStyles.tileSourceFor(selectedMapStyle))
            overlayManager.tilesOverlay.setColorFilter(MosqueMapStyles.colorFilterFor(selectedMapStyle))
            controller.setZoom(zoomForRadius(radiusMeters))
            controller.setCenter(GeoPoint(searchCenter.first, searchCenter.second))
        }
    }

    DisposableEffect(mapView, lifecycleOwner) {
        val listener = object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean {
                val c = mapView.mapCenter
                mapCenter = c.latitude to c.longitude
                return false
            }

            override fun onZoom(event: ZoomEvent?): Boolean {
                val c = mapView.mapCenter
                mapCenter = c.latitude to c.longitude
                return false
            }
        }
        mapView.addMapListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.removeMapListener(listener)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Apply map style changes immediately without recreating the MapView
    LaunchedEffect(selectedMapStyle) {
        mapView.setTileSource(MosqueMapStyles.tileSourceFor(selectedMapStyle))
        mapView.overlayManager.tilesOverlay.setColorFilter(MosqueMapStyles.colorFilterFor(selectedMapStyle))
        mapView.invalidate()
    }

    val showSearchThisArea by remember(searchCenter, mapCenter) {
        derivedStateOf {
            val dLat = abs(mapCenter.first - searchCenter.first)
            val dLon = abs(mapCenter.second - searchCenter.second)
            dLat > 0.009 || dLon > 0.009
        }
    }

    fun fetchMosquesAt(lat: Double, lon: Double, radius: Int, forceRefresh: Boolean = false) {
        fetchJob?.cancel()
        fetchJob = scope.launch {
            isLoading = true
            errorMessage = null
            val result = repository.fetchNearbyMosques(
                latitude = lat,
                longitude = lon,
                radiusMeters = radius,
                forceRefresh = forceRefresh
            )
            result.onSuccess { list ->
                mosques = list
                hasCompletedInitialFetch = true
                if (selectedMosque != null && list.none { it.id == selectedMosque?.id }) {
                    selectedMosque = null
                }
            }.onFailure {
                hasCompletedInitialFetch = true
                errorMessage = if (isAmharic) {
                    "በአቅራቢያ ያሉ መስጂዶችን ማምጣት አልተቻለም። ኢንተርኔትዎን አረጋግጠው እንደገና ይሞክሩ።"
                } else {
                    "Could not load nearby mosques. Check your connection and retry."
                }
            }
            isLoading = false
        }
    }

    fun locateAndCenter(fetchAfter: Boolean = true, forceFetchWhenMoved: Boolean = false) {
        scope.launch {
            isLocating = true
            val coords = LocationHelper.getCurrentCoordinates(context)
            isLocating = false
            if (coords != null) {
                val movedMeters = OverpassMosquesRepository.computeDistanceMeters(
                    searchCenter.first,
                    searchCenter.second,
                    coords.first,
                    coords.second
                )
                isUsingFallbackArea = false
                userLocation = coords
                searchCenter = coords
                mapCenter = coords
                onLocationDetected(coords.first, coords.second)
                mapView.controller.animateTo(
                    GeoPoint(coords.first, coords.second),
                    zoomForRadius(radiusMeters),
                    500L
                )
                if (fetchAfter && (!forceFetchWhenMoved || movedMeters > 400.0 || mosques.isEmpty())) {
                    fetchMosquesAt(coords.first, coords.second, radiusMeters)
                }
            } else {
                onShowMessage(
                    if (isAmharic) "ጂፒኤስ አልተገኘም — የ$locationLabel አካባቢ እየታየ ነው"
                    else "GPS unavailable — showing $locationLabel area"
                )
                if (fetchAfter && mosques.isEmpty() && !isLoading) {
                    fetchMosquesAt(searchCenter.first, searchCenter.second, radiusMeters)
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            locateAndCenter(fetchAfter = true)
        } else {
            onShowMessage(
                if (isAmharic) "የአካባቢ ፈቃድ አልተሰጠም — የ$locationLabel አካባቢ መስጂዶች እየታዩ ነው"
                else "Location denied — showing mosques near $locationLabel"
            )
        }
    }

    // Fetch immediately so map pins appear without waiting for a slow GPS timeout
    LaunchedEffect(Unit) {
        fetchMosquesAt(searchCenter.first, searchCenter.second, radiusMeters)
        if (hasLocationPermission) {
            locateAndCenter(fetchAfter = true, forceFetchWhenMoved = true)
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary

    val defaultMosqueDrawable = remember(context, primaryColor, onPrimaryColor, density) {
        BitmapDrawable(
            context.resources,
            createMosqueMarkerBitmap(
                fillColor = primaryColor.toArgb(),
                strokeColor = android.graphics.Color.WHITE,
                isSelected = false,
                density = density
            )
        )
    }
    val selectedMosqueDrawable = remember(context, secondaryColor, onPrimaryColor, density) {
        BitmapDrawable(
            context.resources,
            createMosqueMarkerBitmap(
                fillColor = secondaryColor.toArgb(),
                strokeColor = android.graphics.Color.WHITE,
                isSelected = true,
                density = density
            )
        )
    }
    val userDotDrawable = remember(context, density) {
        BitmapDrawable(context.resources, createUserDotBitmap(density))
    }

    // Sync mosque markers and user location dot onto the osmdroid MapView
    LaunchedEffect(mosques, selectedMosque, userLocation, defaultMosqueDrawable, selectedMosqueDrawable) {
        mapView.overlays.clear()

        userLocation?.let { (uLat, uLon) ->
            val userMarker = Marker(mapView).apply {
                position = GeoPoint(uLat, uLon)
                icon = userDotDrawable
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                title = "You are here"
                setInfoWindow(null)
            }
            mapView.overlays.add(userMarker)
        }

        // Draw unselected markers first, then selected on top for clean overlap ordering
        mosques.sortedBy { if (it.id == selectedMosque?.id) 1 else 0 }.forEach { mosque ->
            val isSelected = mosque.id == selectedMosque?.id
            val marker = Marker(mapView).apply {
                position = GeoPoint(mosque.latitude, mosque.longitude)
                icon = if (isSelected) selectedMosqueDrawable else defaultMosqueDrawable
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = mosque.name
                snippet = mosque.formattedDistance()
                setInfoWindow(null)
                setOnMarkerClickListener { _, _ ->
                    selectedMosque = mosque
                    listExpanded = false
                    mapView.controller.animateTo(GeoPoint(mosque.latitude, mosque.longitude))
                    true
                }
            }
            mapView.overlays.add(marker)
        }
        mapView.postInvalidate()
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nearby_mosques_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Keyless OpenStreetMap interactive canvas (osmdroid)
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize()
            )

            // Top floating overlay: Header, Style Picker, Radius Chips, Location Banner, Search This Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("mosques_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAmharic) "መስጂዶች" else "Nearby Mosques",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when {
                                isLocating && isLoading -> if (isAmharic) "ቦታ እና መስጂዶች በመፈለግ ላይ…" else "Finding location & mosques…"
                                isLocating -> if (isAmharic) "አካባቢዎን በመፈለግ ላይ…" else "Finding your location…"
                                isLoading -> if (isAmharic) "መስጂዶችን በመፈለግ ላይ…" else "Searching mosques…"
                                else -> {
                                    val areaText = if (isUsingFallbackArea) locationLabel else {
                                        if (isAmharic) "አሁን ያለው አካባቢ" else "Current area"
                                    }
                                    val countText = if (isAmharic) "${mosques.size} ተገኝተዋል" else "${mosques.size} found"
                                    "$countText · ${MosqueSearchPresets.formatRadiusLabel(radiusMeters)} · $areaText"
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { showStylePicker = !showStylePicker },
                            modifier = Modifier.testTag("mosques_style_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = "Change map style",
                                tint = if (showStylePicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = {
                                if (hasLocationPermission) {
                                    locateAndCenter(fetchAfter = true)
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.testTag("mosques_my_location_button")
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = "Center on my location",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // 5-Style picker panel (Normal, Satellite, Dark, Emerald, Terrain)
                AnimatedVisibility(
                    visible = showStylePicker,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 4.dp,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Map Style",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MosqueMapStyle.entries.forEach { style ->
                                    val selected = style == selectedMapStyle
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onSelectMapStyle(style)
                                            onShowMessage("Map style: ${style.label}")
                                        },
                                        label = {
                                            Text(
                                                text = style.label,
                                                maxLines = 1
                                            )
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(previewDotColorFor(style))
                                            )
                                        },
                                        modifier = Modifier.testTag("map_style_${style.code.lowercase()}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Radius selector row + Refresh
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MosqueSearchPresets.RADIUS_OPTIONS_METERS.forEach { r ->
                        val active = radiusMeters == r
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (radiusMeters != r) {
                                    radiusMeters = r
                                    mapView.controller.animateTo(
                                        GeoPoint(searchCenter.first, searchCenter.second),
                                        zoomForRadius(r),
                                        450L
                                    )
                                    fetchMosquesAt(searchCenter.first, searchCenter.second, r)
                                }
                            },
                            label = { Text(MosqueSearchPresets.formatRadiusLabel(r)) },
                            modifier = Modifier.testTag("mosques_radius_$r"),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }

                    Surface(
                        onClick = { fetchMosquesAt(searchCenter.first, searchCenter.second, radiusMeters, forceRefresh = true) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mosques_refresh_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh mosques",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isAmharic) "አድስ" else "Refresh",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                // Location permission hint banner when not granted
                if (!hasLocationPermission) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Enable location to center on mosques near you.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("mosques_enable_location_button")
                            ) {
                                Text("Allow", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // "Search This Area" pill when user pans map away
                AnimatedVisibility(
                    visible = showSearchThisArea,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = {
                                val target = mapView.mapCenter
                                val coords = target.latitude to target.longitude
                                isUsingFallbackArea = false
                                searchCenter = coords
                                mapCenter = coords
                                fetchMosquesAt(coords.first, coords.second, radiusMeters)
                            },
                            shape = RoundedCornerShape(24.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                            modifier = Modifier.testTag("mosques_search_area_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mosque,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Search This Area")
                        }
                    }
                }

                // Loading indicator pill
                AnimatedVisibility(visible = isLoading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            shadowElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Finding mosques nearby…",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // Helpful empty-state pill with quick radius expand
                if (hasCompletedInitialFetch && mosques.isEmpty() && !isLoading && errorMessage == null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mosque,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isAmharic) {
                                    "በ${MosqueSearchPresets.formatRadiusLabel(radiusMeters)} ውስጥ መስጂድ አልተገኘም።"
                                } else {
                                    "No mosques found within ${MosqueSearchPresets.formatRadiusLabel(radiusMeters)}."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (radiusMeters < 10000) {
                                Button(
                                    onClick = {
                                        val nextRadius = 10000
                                        radiusMeters = nextRadius
                                        mapView.controller.animateTo(
                                            GeoPoint(searchCenter.first, searchCenter.second),
                                            zoomForRadius(nextRadius),
                                            450L
                                        )
                                        fetchMosquesAt(searchCenter.first, searchCenter.second, nextRadius, forceRefresh = true)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("mosques_expand_radius_button")
                                ) {
                                    Text(
                                        text = if (isAmharic) "10 ኪ.ሜ" else "10 km",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Error banner (non-blocking, keeps existing results visible)
                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { fetchMosquesAt(searchCenter.first, searchCenter.second, radiusMeters, forceRefresh = true) }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Retry",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Bottom overlay: Tile Attribution, Selected Mosque Card, Collapsible Mosque List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Text(
                            text = MosqueMapStyles.attributionFor(selectedMapStyle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val activeMosque = selectedMosque
                if (activeMosque != null) {
                    SelectedMosqueDetailCard(
                        mosque = activeMosque,
                        onCenter = {
                            mapView.controller.animateTo(
                                GeoPoint(activeMosque.latitude, activeMosque.longitude),
                                16.0,
                                450L
                            )
                        },
                        onDirections = { openGoogleMapsDirections(context, activeMosque) },
                        onShare = { shareMosque(context, activeMosque) },
                        onClose = { selectedMosque = null }
                    )
                }

                // Nearby mosques list drawer
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { listExpanded = !listExpanded }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("mosques_list_header"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mosque,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (mosques.isEmpty()) {
                                        if (isAmharic) "መስጂዶች" else "Nearby Mosques"
                                    } else {
                                        if (isAmharic) "${mosques.size} መስጂዶች በአቅራቢያ" else "${mosques.size} Mosques Nearby"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Icon(
                                imageVector = if (listExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                contentDescription = if (listExpanded) "Collapse list" else "Expand list"
                            )
                        }

                        AnimatedVisibility(visible = listExpanded) {
                            if (mosques.isEmpty() && !isLoading) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mosque,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "No mosques found within ${MosqueSearchPresets.formatRadiusLabel(radiusMeters)}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Try expanding the radius or panning the map.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 240.dp),
                                    contentPadding = PaddingValues(bottom = 8.dp)
                                ) {
                                    items(mosques, key = { it.id }) { mosque ->
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                        MosqueListRow(
                                            mosque = mosque,
                                            isSelected = mosque.id == selectedMosque?.id,
                                            onSelect = {
                                                selectedMosque = mosque
                                                listExpanded = false
                                                mapView.controller.animateTo(
                                                    GeoPoint(mosque.latitude, mosque.longitude),
                                                    15.5,
                                                    450L
                                                )
                                            },
                                            onDirections = { openGoogleMapsDirections(context, mosque) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedMosqueDetailCard(
    mosque: NearbyMosque,
    onCenter: () -> Unit,
    onDirections: () -> Unit,
    onShare: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.testTag("selected_mosque_detail_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Mosque,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mosque.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!mosque.arabicName.isNullOrBlank()) {
                        Text(
                            text = mosque.arabicName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = listOfNotNull(mosque.formattedDistance(), mosque.address).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close details"
                    )
                }
            }

            if (mosque.hasWudu || mosque.hasWomenSection || mosque.wheelchairAccessible || !mosque.openingHours.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (mosque.hasWudu) {
                        AmenityBadge(Icons.Filled.WaterDrop, "Wudu")
                    }
                    if (mosque.hasWomenSection) {
                        AmenityBadge(Icons.Filled.Woman, "Women's Area")
                    }
                    if (mosque.wheelchairAccessible) {
                        AmenityBadge(Icons.Filled.Accessible, "Accessible")
                    }
                    if (!mosque.openingHours.isNullOrBlank()) {
                        AmenityBadge(Icons.Filled.Schedule, mosque.openingHours)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDirections,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mosque_directions_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Directions")
                }

                OutlinedButton(
                    onClick = onCenter,
                    modifier = Modifier.testTag("mosque_center_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Center on map",
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.testTag("mosque_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = "Share mosque",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AmenityBadge(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MosqueListRow(
    mosque: NearbyMosque,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDirections: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else Color.Transparent
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Mosque,
                    contentDescription = null,
                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mosque.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(mosque.formattedDistance(), mosque.address).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onDirections) {
            Icon(
                imageVector = Icons.Filled.Directions,
                contentDescription = "Directions to ${mosque.name}",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun previewDotColorFor(style: MosqueMapStyle): Color {
    return when (style) {
        MosqueMapStyle.NORMAL -> Color(0xFF4285F4)
        MosqueMapStyle.SATELLITE -> Color(0xFF2D4739)
        MosqueMapStyle.DARK -> Color(0xFF162A30)
        MosqueMapStyle.EMERALD -> Color(0xFF0E7C5A)
        MosqueMapStyle.TERRAIN -> Color(0xFF81A66B)
    }
}

private fun zoomForRadius(radiusMeters: Int): Double {
    return when {
        radiusMeters <= 1000 -> 15.0
        radiusMeters <= 3000 -> 13.5
        radiusMeters <= 5000 -> 12.6
        else -> 11.6
    }
}

private fun createMosqueMarkerBitmap(
    fillColor: Int,
    strokeColor: Int,
    isSelected: Boolean,
    density: Float
): Bitmap {
    val widthPx = ((if (isSelected) 42f else 34f) * density).toInt().coerceAtLeast(if (isSelected) 84 else 68)
    val heightPx = (widthPx * 1.24f).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = widthPx / 2f
    val circleR = widthPx * 0.42f
    val cy = circleR + widthPx * 0.06f

    // Subtle ground shadow under pin tip
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 0, 0, 0)
    }
    canvas.drawOval(
        cx - circleR * 0.55f,
        heightPx - widthPx * 0.14f,
        cx + circleR * 0.55f,
        heightPx - widthPx * 0.02f,
        shadowPaint
    )

    // Teardrop pin pointer tail
    val pinPath = android.graphics.Path().apply {
        moveTo(cx - circleR * 0.62f, cy + circleR * 0.55f)
        lineTo(cx, heightPx - widthPx * 0.06f)
        lineTo(cx + circleR * 0.62f, cy + circleR * 0.55f)
        close()
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 3.2f else 2.5f) * density.coerceAtLeast(1.5f)
    }
    canvas.drawPath(pinPath, fillPaint)
    canvas.drawCircle(cx, cy, circleR, fillPaint)
    canvas.drawCircle(cx, cy, circleR, strokePaint)

    // Minimalist crescent emblem inside pin head
    val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.FILL
    }
    val innerR = circleR * 0.48f
    canvas.drawCircle(cx - innerR * 0.08f, cy, innerR, glyphPaint)
    val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx + innerR * 0.30f, cy - innerR * 0.15f, innerR * 0.78f, cutPaint)

    return bitmap
}

private fun createUserDotBitmap(density: Float): Bitmap {
    val sizePx = (24f * density).toInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 25, 118, 210)
    }
    canvas.drawCircle(center, center, sizePx * 0.46f, haloPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
    }
    canvas.drawCircle(center, center, sizePx * 0.28f, borderPaint)

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(25, 118, 210)
    }
    canvas.drawCircle(center, center, sizePx * 0.20f, dotPaint)

    return bitmap
}

private fun openGoogleMapsDirections(context: Context, mosque: NearbyMosque) {
    val navUri = Uri.parse("google.navigation:q=${mosque.latitude},${mosque.longitude}")
    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    val geoUri = Uri.parse(
        "geo:${mosque.latitude},${mosque.longitude}?q=${mosque.latitude},${mosque.longitude}(${Uri.encode(mosque.name)})"
    )
    val fallbackIntent = Intent(Intent.ACTION_VIEW, geoUri)
    runCatching {
        context.startActivity(navIntent)
    }.onFailure {
        runCatching {
            context.startActivity(fallbackIntent)
        }.onFailure {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${mosque.latitude},${mosque.longitude}")
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
        }
    }
}

private fun shareMosque(context: Context, mosque: NearbyMosque) {
    val link = "https://www.google.com/maps/search/?api=1&query=${mosque.latitude},${mosque.longitude}"
    val text = buildString {
        append(mosque.name)
        if (!mosque.address.isNullOrBlank()) append("\n${mosque.address}")
        append("\n${mosque.formattedDistance()} away")
        append("\n$link")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Mosque"))
}
