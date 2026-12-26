package com.example.ui

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.data.TasbihSavedState
import com.example.domain.DateHelper
import com.example.model.AppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private val TextPrimary = Color(0xFFF3F0EB)
private val TextSecondary = Color(0xFFC8C3BC)
private val TextMuted = Color(0xFF7B7771)
private val BarTrack = Color(0xFF2B2A27)

@Composable
fun TasbihCounterScreen(
    language: AppLanguage,
    savedState: TasbihSavedState,
    onUpdateState: (TasbihSavedState) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val todayIso = remember { DateHelper.todayIso() }

    // Persistent settings & state seeded from DataStore
    var material by remember { mutableStateOf(TasbihMaterial.fromCode(savedState.materialCode)) }
    var soundEnabled by remember { mutableStateOf(savedState.soundEnabled) }
    var vibrationEnabled by remember { mutableStateOf(savedState.vibrationEnabled) }
    var tapToCount by remember { mutableStateOf(savedState.tapToCount) }
    var volumeDownToCount by remember { mutableStateOf(savedState.volumeDownToCount) }
    var leftHanded by remember { mutableStateOf(savedState.leftHanded) }
    var keepScreenOn by remember { mutableStateOf(savedState.keepScreenOn) }

    var selectedIndex by remember {
        mutableIntStateOf(savedState.phraseIndex.coerceIn(0, TasbihDhikrCatalog.items.lastIndex))
    }
    val countsByDhikr = remember {
        mutableStateMapOf<String, Int>().apply {
            val decoded = TasbihStrandEngine.decodeCountsMap(savedState.countsByDhikrEncoded)
            putAll(decoded)
            val currentItem = TasbihDhikrCatalog.byIndex(selectedIndex)
            if (isEmpty() && savedState.count > 0) {
                this[currentItem.id] = savedState.count
            }
        }
    }
    var todayTotal by remember {
        mutableIntStateOf(if (savedState.todayDateIso == todayIso) savedState.todayTotal else 0)
    }
    var totalSets by remember { mutableIntStateOf(savedState.totalSets) }

    var showDhikrSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val activeItem = TasbihDhikrCatalog.byIndex(selectedIndex)
    val currentRawCount = countsByDhikr[activeItem.id] ?: 0
    val displayState = TasbihStrandEngine.displayState(activeItem, currentRawCount, language)

    // Keep screen awake & enforce white system bar icons on pure black canvas
    DisposableEffect(keepScreenOn, view) {
        runCatching { view.keepScreenOn = keepScreenOn }
        val window = (context as? Activity)?.window
        val controller = runCatching { window?.let { WindowCompat.getInsetsController(it, view) } }.getOrNull()
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        runCatching {
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
        }
        onDispose {
            runCatching { view.keepScreenOn = false }
            runCatching {
                if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    // Zero-latency SoundPool preloading all 3 crisp material bead clicks + completion double-clack
    val soundPool = remember {
        runCatching {
            SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
        }.getOrNull()
    }
    val soundIds = remember(soundPool) {
        if (soundPool == null) {
            emptyMap()
        } else {
            runCatching {
                mapOf(
                    TasbihMaterial.KUKA_WOOD to soundPool.load(context, R.raw.tasbih_kuka_click, 1),
                    TasbihMaterial.AMBER to soundPool.load(context, R.raw.tasbih_amber_click, 1),
                    TasbihMaterial.OLTU_STONE to soundPool.load(context, R.raw.tasbih_oltu_click, 1)
                )
            }.getOrDefault(emptyMap())
        }
    }
    val imameCompleteSoundId = remember(soundPool) {
        if (soundPool == null) 0
        else runCatching { soundPool.load(context, R.raw.tasbih_imame_complete, 1) }.getOrDefault(0)
    }
    DisposableEffect(soundPool) {
        onDispose {
            runCatching { soundPool?.release() }
        }
    }

    val vibrator = remember(context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun persist() {
        val active = TasbihDhikrCatalog.byIndex(selectedIndex)
        onUpdateState(
            TasbihSavedState(
                phraseIndex = selectedIndex,
                count = countsByDhikr[active.id] ?: 0,
                targetCount = active.totalTarget,
                totalSets = totalSets,
                materialCode = material.code,
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                tapToCount = tapToCount,
                volumeDownToCount = volumeDownToCount,
                leftHanded = leftHanded,
                keepScreenOn = keepScreenOn,
                todayTotal = todayTotal,
                todayDateIso = todayIso,
                countsByDhikrEncoded = TasbihStrandEngine.encodeCountsMap(countsByDhikr)
            )
        )
    }

    fun playBeadFeedback(isMilestone: Boolean, reversePitch: Boolean = false) {
        if (soundEnabled && soundPool != null) {
            val baseId = if (isMilestone && !reversePitch) {
                imameCompleteSoundId
            } else {
                soundIds[material] ?: 0
            }
            if (baseId != 0) {
                val jitter = (Random.nextFloat() - 0.5f) * 0.06f
                val rate = (if (reversePitch) 0.90f else 1.0f) + jitter
                val vol = if (isMilestone) 0.95f else if (reversePitch) 0.55f else 0.85f
                runCatching {
                    soundPool.play(baseId, vol, vol, 1, 0, rate.coerceIn(0.8f, 1.2f))
                }
            }
        }
        if (vibrationEnabled && vibrator != null) {
            runCatching {
                if (vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val effect = if (isMilestone) {
                            VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                        } else {
                            VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                        }
                        vibrator.vibrate(effect)
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(if (isMilestone) 28L else 11L)
                    }
                }
            }
        }
    }

    // Smooth continuous pixel-locked offset shared by scrubbing and tap pull animation
    val strandOffsetPx = remember { Animatable(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1400f) }
    var canvasWidthPx by remember { mutableFloatStateOf(720f) }
    val beadPitchPx = remember(canvasWidthPx, material) {
        val bw = (canvasWidthPx * if (material == TasbihMaterial.AMBER) 0.215f else 0.232f).coerceAtLeast(40f)
        bw * material.beadHeightToWidth * 1.025f
    }

    fun applyDelta(steps: Int, animateTap: Boolean) {
        if (steps == 0) return
        val item = TasbihDhikrCatalog.byIndex(selectedIndex)
        val prev = countsByDhikr[item.id] ?: 0
        val maxVal = if (item.totalTarget > 0) item.totalTarget else Int.MAX_VALUE
        val next = (prev + steps).coerceIn(0, maxVal)
        val applied = next - prev
        if (applied == 0) return

        countsByDhikr[item.id] = next
        if (applied > 0) {
            todayTotal += applied
            if (item.totalTarget > 0 && next >= item.totalTarget && prev < item.totalTarget) {
                totalSets += 1
            }
        } else {
            todayTotal = (todayTotal + applied).coerceAtLeast(0)
        }

        val hitMilestone = applied > 0 && TasbihStrandEngine.isMarkerCount(next, item.totalTarget)
        playBeadFeedback(isMilestone = hitMilestone, reversePitch = applied < 0)
        persist()

        if (animateTap) {
            scope.launch {
                val startOffset = if (applied > 0) -beadPitchPx * 0.92f else beadPitchPx * 0.92f
                strandOffsetPx.snapTo(startOffset)
                strandOffsetPx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f)
                )
            }
        }
    }

    val latestApplyDelta by rememberUpdatedState<(Int, Boolean) -> Unit> { steps, animate ->
        applyDelta(steps, animate)
    }
    val latestTapToCount by rememberUpdatedState(tapToCount)
    val latestLeftHanded by rememberUpdatedState(leftHanded)
    val latestBeadPitch by rememberUpdatedState(beadPitchPx)

    // Loaded bitmaps for active photorealistic material
    val beadBitmap = ImageBitmap.imageResource(material.beadDrawableRes)
    val imameBitmap = ImageBitmap.imageResource(material.imameDrawableRes)
    val cordBitmap = ImageBitmap.imageResource(material.cordDrawableRes)

    val latestRawCount by rememberUpdatedState(currentRawCount)
    val latestTarget by rememberUpdatedState(activeItem.totalTarget)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (volumeDownToCount &&
                    event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
                    event.type == KeyEventType.KeyDown
                ) {
                    latestApplyDelta(1, true)
                    true
                } else {
                    false
                }
            }
            .onSizeChanged { size ->
                canvasWidthPx = size.width.toFloat().coerceAtLeast(1f)
                canvasHeightPx = size.height.toFloat().coerceAtLeast(1f)
            }
            .pointerInput(Unit) {
                var accum = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        accum = strandOffsetPx.value
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accum += dragAmount
                        val pitch = latestBeadPitch.coerceAtLeast(40f)
                        val maxVal = if (latestTarget > 0) latestTarget else Int.MAX_VALUE
                        val currentCount = latestRawCount

                        val (rawSteps, rem) = TasbihStrandEngine.consumeScrubDelta(accum, pitch)
                        if (rawSteps != 0) {
                            val clampedTarget = (currentCount + rawSteps).coerceIn(0, maxVal)
                            val applied = clampedTarget - currentCount
                            if (applied != 0) {
                                latestApplyDelta(applied, false)
                                accum = rem
                            } else {
                                // Rubber-band resistance at boundary (0 or complete)
                                accum = (accum * 0.35f).coerceIn(-pitch * 0.28f, pitch * 0.28f)
                            }
                        }
                        scope.launch {
                            strandOffsetPx.snapTo(accum.coerceIn(-pitch * 0.98f, pitch * 0.98f))
                        }
                    },
                    onDragEnd = {
                        accum = 0f
                        scope.launch {
                            strandOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                            )
                        }
                    },
                    onDragCancel = {
                        accum = 0f
                        scope.launch {
                            strandOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                            )
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val strandCenterX = if (latestLeftHanded) {
                        canvasWidthPx * 0.32f
                    } else {
                        canvasWidthPx * 0.68f
                    }
                    val nearStrand = abs(offset.x - strandCenterX) <= canvasWidthPx * 0.26f
                    if (latestTapToCount || nearStrand) {
                        latestApplyDelta(1, true)
                    }
                }
            }
            .testTag("tasbih_counter_screen")
    ) {
        // FULL-SCREEN photorealistic Tasbih bead strand extending edge-to-edge behind system bars
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tasbih_tap_circle")
        ) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f || !w.isFinite() || !h.isFinite()) return@Canvas
            val cx = if (leftHanded) w * 0.32f else w * 0.68f
            val gapCenterY = h * 0.50f
            val glowRadius = (w * 0.42f).coerceAtLeast(16f)

            // Subtle atmospheric radial spotlight directly behind the exposed twisted cord gap
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(material.glowColor, Color.Transparent),
                    center = Offset(cx, gapCenterY),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(cx, gapCenterY)
            )

            // Exact physical proportions matching the reference screenshots (720x1465 ratio)
            val beadW = (w * if (material == TasbihMaterial.AMBER) 0.215f else 0.232f).coerceAtLeast(8f)
            val beadH = (beadW * material.beadHeightToWidth).coerceAtLeast(8f)
            val imameW = (w * 0.244f).coerceAtLeast(8f)
            val imameH = (imameW * material.imameHeightToWidth).coerceAtLeast(16f)
            val gapHeight = h * 0.228f
            val pitch = beadH * 1.025f

            val dragY = strandOffsetPx.value.let { if (it.isFinite()) it else 0f }

            // Continuous full-height twisted silk cord behind the beads
            val cordW = (w * 0.0115f).coerceAtLeast(3.5f).roundToInt().coerceAtLeast(2)
            val cordX = (cx - cordW / 2f).roundToInt()
            val safeCordSrcW = cordBitmap.width.coerceAtLeast(1)
            val tileH = (cordW * (cordBitmap.height.toFloat() / safeCordSrcW.toFloat()))
                .roundToInt()
                .coerceAtLeast(48)
            var cordY = (dragY % tileH).roundToInt() - tileH
            val maxCordY = h.roundToInt() + tileH
            while (cordY < maxCordY) {
                drawImage(
                    image = cordBitmap,
                    dstOffset = IntOffset(cordX, cordY),
                    dstSize = IntSize(cordW, tileH)
                )
                cordY += tileH
            }

            // Lower (completed/pulled) stack flowing TOP -> DOWN beneath the cord gap
            val lowerStack = TasbihStrandEngine.lowerStackTopToDown(
                count = currentRawCount,
                totalTarget = activeItem.totalTarget,
                maxVisible = 6
            )
            var lowerCursorY = gapCenterY + gapHeight * 0.5f + dragY
            lowerStack.forEach { piece ->
                when (piece) {
                    StrandPiece.IMAME -> {
                        val drawY = lowerCursorY
                        if (drawY < h + imameH && drawY + imameH > -imameH) {
                            drawImage(
                                image = imameBitmap,
                                dstOffset = IntOffset(
                                    (cx - imameW / 2f).roundToInt(),
                                    drawY.roundToInt()
                                ),
                                dstSize = IntSize(imameW.roundToInt(), imameH.roundToInt())
                            )
                        }
                        lowerCursorY += imameH * 0.99f
                    }
                    StrandPiece.BEAD -> {
                        val drawY = lowerCursorY
                        if (drawY < h + beadH && drawY + beadH > -beadH) {
                            drawImage(
                                image = beadBitmap,
                                dstOffset = IntOffset(
                                    (cx - beadW / 2f).roundToInt(),
                                    drawY.roundToInt()
                                ),
                                dstSize = IntSize(beadW.roundToInt(), beadH.roundToInt())
                            )
                        }
                        lowerCursorY += pitch
                    }
                }
            }

            // Upper (waiting) stack flowing BOTTOM -> UP above the cord gap
            val upperStack = TasbihStrandEngine.upperStackBottomToUp(
                count = currentRawCount,
                totalTarget = activeItem.totalTarget,
                maxVisible = 6
            )
            var upperCursorBottomY = gapCenterY - gapHeight * 0.5f + dragY
            upperStack.forEach { piece ->
                when (piece) {
                    StrandPiece.IMAME -> {
                        val topY = upperCursorBottomY - imameH
                        if (topY < h + imameH && upperCursorBottomY > -imameH) {
                            drawImage(
                                image = imameBitmap,
                                dstOffset = IntOffset(
                                    (cx - imameW / 2f).roundToInt(),
                                    topY.roundToInt()
                                ),
                                dstSize = IntSize(imameW.roundToInt(), imameH.roundToInt())
                            )
                        }
                        upperCursorBottomY -= imameH * 0.99f
                    }
                    StrandPiece.BEAD -> {
                        val topY = upperCursorBottomY - beadH
                        if (topY < h + beadH && upperCursorBottomY > -beadH) {
                            drawImage(
                                image = beadBitmap,
                                dstOffset = IntOffset(
                                    (cx - beadW / 2f).roundToInt(),
                                    topY.roundToInt()
                                ),
                                dstSize = IntSize(beadW.roundToInt(), beadH.roundToInt())
                            )
                        }
                        upperCursorBottomY -= pitch
                    }
                }
            }

            // Soft top & bottom black vignette fades so beads dissolve cleanly behind system bars
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.16f
                ),
                size = androidx.compose.ui.geometry.Size(w, h * 0.16f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                    startY = h * 0.86f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.86f),
                size = androidx.compose.ui.geometry.Size(w, h * 0.14f)
            )
        }

        // SAFE-AREA EDITORIAL HUD LAYER (cleanly clears status bar, cutout, and gesture nav bar)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
        ) {
            // Minimalist top bar: Back + Dhikr dropdown on left, Sound + Settings sliders on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tasbih_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = when (language) {
                            AppLanguage.AMHARIC -> "ተመለስ"
                            AppLanguage.OROMIC -> "Deebi'i"
                            AppLanguage.ARABIC -> "رجوع"
                            AppLanguage.ENGLISH -> "Back"
                        },
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showDhikrSheet = true }
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                        .testTag("tasbih_dhikr_selector"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeItem.localizedTitle(language),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = {
                        soundEnabled = !soundEnabled
                        persist()
                    },
                    modifier = Modifier.testTag("tasbih_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = when (language) {
                            AppLanguage.AMHARIC -> "ድምፅ ቀይር"
                            AppLanguage.OROMIC -> "Sagalee jijjiiri"
                            AppLanguage.ARABIC -> "تبديل الصوت"
                            AppLanguage.ENGLISH -> "Toggle sound"
                        },
                        tint = if (soundEnabled) TextSecondary else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = { showSettingsSheet = true },
                    modifier = Modifier.testTag("tasbih_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = when (language) {
                            AppLanguage.AMHARIC -> "ቅንብሮች"
                            AppLanguage.OROMIC -> "Qindaa'ina"
                            AppLanguage.ARABIC -> "الإعدادات"
                            AppLanguage.ENGLISH -> "Beads and settings"
                        },
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Middle editorial counter column mirrored automatically for Left-hand / Right-hand mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (leftHanded) {
                        Spacer(modifier = Modifier.weight(0.46f))
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .padding(
                                start = if (leftHanded) 8.dp else 22.dp,
                                end = if (leftHanded) 22.dp else 8.dp
                            ),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = if (leftHanded) Alignment.End else Alignment.Start
                    ) {
                        if (displayState.activeArabic.isNotEmpty()) {
                            Text(
                                text = displayState.activeArabic,
                                fontFamily = AmiriFontFamily,
                                fontSize = 36.sp,
                                lineHeight = 46.sp,
                                color = TextPrimary,
                                textAlign = if (leftHanded) TextAlign.End else TextAlign.Start,
                                style = TextStyle(textDirection = TextDirection.Rtl)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Text(
                            text = displayState.activeTransliteration,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.5.sp,
                            color = TextSecondary,
                            textAlign = if (leftHanded) TextAlign.End else TextAlign.Start
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayState.activeMeaning,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            textAlign = if (leftHanded) TextAlign.End else TextAlign.Start
                        )

                        Spacer(modifier = Modifier.height(34.dp))

                        // Oversized minimalist count numeral matching the reference app
                        Text(
                            text = displayState.displayCount.toString(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 86.sp,
                            lineHeight = 86.sp,
                            letterSpacing = (-2).sp,
                            color = TextPrimary,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        val statusLabel = when {
                            displayState.isComplete -> when (language) {
                                AppLanguage.AMHARIC -> "ተጠናቋል"
                                AppLanguage.OROMIC -> "Xumurameera"
                                AppLanguage.ARABIC -> "مكتمل"
                                AppLanguage.ENGLISH -> "Complete"
                            }
                            displayState.displayTarget > 0 -> when (language) {
                                AppLanguage.AMHARIC -> "ከ ${displayState.displayTarget}"
                                AppLanguage.OROMIC -> "${displayState.displayTarget} keessaa"
                                AppLanguage.ARABIC -> "من ${displayState.displayTarget}"
                                AppLanguage.ENGLISH -> "of ${displayState.displayTarget}"
                            }
                            else -> when (language) {
                                AppLanguage.AMHARIC -> "ነፃ"
                                AppLanguage.OROMIC -> "Bilisaa"
                                AppLanguage.ARABIC -> "حر"
                                AppLanguage.ENGLISH -> "Free"
                            }
                        }
                        Text(
                            text = statusLabel,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (displayState.isComplete) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.sp,
                            color = if (displayState.isComplete) material.accentColor else TextSecondary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Slim segmented horizontal progress bars (exact motif from screenshots)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val barCount = displayState.segmentFractions.size
                            val barWidth = if (barCount == 1) 128.dp else 44.dp
                            displayState.segmentFractions.forEach { frac ->
                                Box(
                                    modifier = Modifier
                                        .width(barWidth)
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(BarTrack)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(frac.coerceIn(0f, 1f))
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(material.accentColor)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = when (language) {
                                AppLanguage.AMHARIC -> "ዛሬ $todayTotal"
                                AppLanguage.OROMIC -> "Har'a $todayTotal"
                                AppLanguage.ARABIC -> "$todayTotal اليوم"
                                AppLanguage.ENGLISH -> "$todayTotal today"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            color = TextMuted
                        )

                        // Closing prophetic dua revealed cleanly when After prayer hits 33/33/33
                        AnimatedVisibility(
                            visible = displayState.showClosingDua,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 20.dp),
                                horizontalAlignment = if (leftHanded) Alignment.End else Alignment.Start
                            ) {
                                Text(
                                    text = when (language) {
                                        AppLanguage.AMHARIC -> "እና አንድ ጊዜ ለመዝጋት"
                                        AppLanguage.OROMIC -> "fi yeroo tokko xumuruuf"
                                        AppLanguage.ARABIC -> "ومرة واحدة للختام"
                                        AppLanguage.ENGLISH -> "and once to close"
                                    },
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = TasbihDhikrCatalog.CLOSING_DUA_ARABIC,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 25.sp,
                                    color = Color(0xFFB3AEA7),
                                    textAlign = if (leftHanded) TextAlign.End else TextAlign.Start,
                                    style = TextStyle(textDirection = TextDirection.Rtl)
                                )
                            }
                        }
                    }

                    if (!leftHanded) {
                        Spacer(modifier = Modifier.weight(0.46f))
                    }
                }
            }

            // Quiet bottom Reset control aligned under the text column (opposite the bead strand)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = if (leftHanded) Arrangement.End else Arrangement.Start
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showResetDialog = true }
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .testTag("tasbih_reset_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.AMHARIC -> "እንደገና"
                            AppLanguage.OROMIC -> "Jalqabi"
                            AppLanguage.ARABIC -> "إعادة"
                            AppLanguage.ENGLISH -> "Reset"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = TextMuted
                    )
                }
            }
        }
    }

    if (showDhikrSheet) {
        TasbihDhikrPickerSheet(
            language = language,
            items = TasbihDhikrCatalog.items,
            selectedIndex = selectedIndex,
            countsByDhikr = countsByDhikr,
            accentColor = material.accentColor,
            onSelect = { idx ->
                selectedIndex = idx
                showDhikrSheet = false
                persist()
            },
            onDismiss = { showDhikrSheet = false }
        )
    }

    if (showSettingsSheet) {
        TasbihSettingsSheet(
            language = language,
            selectedMaterial = material,
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled,
            tapToCount = tapToCount,
            volumeDownToCount = volumeDownToCount,
            leftHanded = leftHanded,
            keepScreenOn = keepScreenOn,
            onSelectMaterial = { chosen ->
                material = chosen
                persist()
                playBeadFeedback(isMilestone = false)
            },
            onToggleSound = { soundEnabled = it; persist() },
            onToggleVibration = { vibrationEnabled = it; persist() },
            onToggleTapToCount = { tapToCount = it; persist() },
            onToggleVolumeDown = { volumeDownToCount = it; persist() },
            onToggleLeftHanded = { leftHanded = it; persist() },
            onToggleKeepScreenOn = { keepScreenOn = it; persist() },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showResetDialog) {
        TasbihResetConfirmDialog(
            language = language,
            dhikrTitle = activeItem.localizedTitle(language),
            accentColor = material.accentColor,
            onConfirm = {
                countsByDhikr[activeItem.id] = 0
                showResetDialog = false
                persist()
                playBeadFeedback(isMilestone = false, reversePitch = true)
            },
            onDismiss = { showResetDialog = false }
        )
    }
}
