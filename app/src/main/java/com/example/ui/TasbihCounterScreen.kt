package com.example.ui

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Collections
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

    // Keep screen awake, enforce white system bar icons, and bind hardware volume keys to MEDIA stream
    DisposableEffect(keepScreenOn, view) {
        runCatching { view.keepScreenOn = keepScreenOn }
        val activity = context as? Activity
        val window = activity?.window
        val controller = runCatching { window?.let { WindowCompat.getInsetsController(it, view) } }.getOrNull()
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        val prevLightNav = controller?.isAppearanceLightNavigationBars
        val prevVolumeStream = activity?.volumeControlStream
        runCatching {
            activity?.volumeControlStream = AudioManager.STREAM_MUSIC
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
        }
        onDispose {
            runCatching { view.keepScreenOn = false }
            runCatching {
                if (prevVolumeStream != null) activity.volumeControlStream = prevVolumeStream
                if (prevLightStatus != null) controller.isAppearanceLightStatusBars = prevLightStatus
                if (prevLightNav != null) controller.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    // Zero-latency SoundPool routed through USAGE_MEDIA (so clicks are never silenced by muted
    // "Touch/System" settings or emulators), with load-readiness tracking & MediaPlayer fallback.
    val tasbihAudioAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }
    val loadedSoundIds = remember { Collections.synchronizedSet(mutableSetOf<Int>()) }
    val soundPool = remember(tasbihAudioAttributes) {
        runCatching {
            SoundPool.Builder()
                .setMaxStreams(8)
                .setAudioAttributes(tasbihAudioAttributes)
                .build()
                .apply {
                    setOnLoadCompleteListener { _, sampleId, status ->
                        if (status == 0) {
                            loadedSoundIds.add(sampleId)
                        } else {
                            Log.w("TasbihAudio", "Failed to load sampleId=$sampleId status=$status")
                        }
                    }
                }
        }.onFailure {
            Log.w("TasbihAudio", "SoundPool init failed", it)
        }.getOrNull()
    }
    val clickVariationSoundIds = remember(soundPool) {
        if (soundPool == null) emptyMap()
        else runCatching {
            TasbihMaterial.entries.associateWith { mat ->
                mat.clickSoundVariations.map { resId ->
                    resId to soundPool.load(context, resId, 1)
                }
            }
        }.getOrDefault(emptyMap())
    }
    val lastClickVariationIdx = remember { mutableMapOf<TasbihMaterial, Int>() }
    val dividerSoundIds = remember(soundPool) {
        if (soundPool == null) emptyMap()
        else runCatching {
            mapOf(
                TasbihMaterial.KUKA_WOOD to soundPool.load(context, R.raw.tasbih_kuka_divider, 1),
                TasbihMaterial.AMBER to soundPool.load(context, R.raw.tasbih_amber_divider, 1),
                TasbihMaterial.OLTU_STONE to soundPool.load(context, R.raw.tasbih_oltu_divider, 1)
            )
        }.getOrDefault(emptyMap())
    }
    val reverseSoundIds = remember(soundPool) {
        if (soundPool == null) emptyMap()
        else runCatching {
            mapOf(
                TasbihMaterial.KUKA_WOOD to soundPool.load(context, R.raw.tasbih_kuka_reverse, 1),
                TasbihMaterial.AMBER to soundPool.load(context, R.raw.tasbih_amber_reverse, 1),
                TasbihMaterial.OLTU_STONE to soundPool.load(context, R.raw.tasbih_oltu_click, 1)
            )
        }.getOrDefault(emptyMap())
    }
    val imameCompleteSoundId = remember(soundPool) {
        if (soundPool == null) 0
        else runCatching { soundPool.load(context, R.raw.tasbih_imame_complete, 1) }.getOrDefault(0)
    }
    val resetRestoreSoundId = remember(soundPool) {
        if (soundPool == null) 0
        else runCatching { soundPool.load(context, R.raw.tasbih_reset_restore, 1) }.getOrDefault(0)
    }
    val activePlayers = remember { Collections.synchronizedList(mutableListOf<MediaPlayer>()) }
    DisposableEffect(soundPool) {
        onDispose {
            runCatching {
                synchronized(activePlayers) {
                    activePlayers.forEach { player ->
                        runCatching { player.release() }
                    }
                    activePlayers.clear()
                }
                loadedSoundIds.clear()
                soundPool?.release()
            }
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

    fun vibrateTick(isHeavy: Boolean) {
        if (!vibrationEnabled || vibrator == null) return
        runCatching {
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val effect = if (isHeavy) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                    } else {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    }
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(if (isHeavy) 28L else 11L)
                }
            }
        }
    }

    fun playMediaPlayerFallback(resId: Int, volume: Float) {
        runCatching {
            val mp = MediaPlayer.create(context, resId) ?: return
            mp.setAudioAttributes(tasbihAudioAttributes)
            mp.setVolume(volume, volume)
            activePlayers.add(mp)
            mp.setOnCompletionListener { player ->
                activePlayers.remove(player)
                runCatching { player.release() }
            }
            mp.setOnErrorListener { player, _, _ ->
                activePlayers.remove(player)
                runCatching { player.release() }
                true
            }
            mp.start()
        }.onFailure {
            Log.w("TasbihAudio", "MediaPlayer fallback failed for resId=$resId", it)
        }
    }

    fun playSound(soundId: Int, rawResId: Int, volume: Float, rate: Float) {
        if (!soundEnabled) return
        val clampedVol = volume.coerceIn(0f, 1f)
        val clampedRate = rate.coerceIn(0.80f, 1.20f)
        val streamId = if (soundPool != null && soundId != 0 && loadedSoundIds.contains(soundId)) {
            runCatching {
                soundPool.play(soundId, clampedVol, clampedVol, 1, 0, clampedRate)
            }.getOrDefault(0)
        } else {
            0
        }
        if (streamId == 0) {
            playMediaPlayerFallback(rawResId, clampedVol)
        }
    }

    fun playMaterialClick(targetMaterial: TasbihMaterial) {
        val bank = clickVariationSoundIds[targetMaterial]
        val variations = targetMaterial.clickSoundVariations
        if (variations.isEmpty()) return
        val prevIdx = lastClickVariationIdx[targetMaterial] ?: -1
        val nextIdx = if (variations.size <= 1) {
            0
        } else {
            val candidate = Random.nextInt(variations.size - 1)
            if (candidate >= prevIdx && prevIdx >= 0) candidate + 1 else candidate
        }
        lastClickVariationIdx[targetMaterial] = nextIdx
        val resId = variations[nextIdx]
        val soundId = bank?.getOrNull(nextIdx)?.second ?: 0
        // Play at exact 1.0f pitch so each distinct real video click retains its true natural tone!
        playSound(soundId, resId, 1.0f, 1.0f)
    }

    fun playBeadFeedback(
        isDivider: Boolean,
        isImameComplete: Boolean,
        reversePitch: Boolean = false
    ) {
        when {
            isImameComplete && !reversePitch -> {
                playSound(imameCompleteSoundId, R.raw.tasbih_imame_complete, 1.0f, 1.0f)
                vibrateTick(isHeavy = true)
            }
            isDivider && !reversePitch -> {
                playSound(dividerSoundIds[material] ?: 0, material.dividerSoundRes, 1.0f, 1.0f)
                vibrateTick(isHeavy = true)
            }
            reversePitch -> {
                val id = reverseSoundIds[material] ?: 0
                val rate = if (material == TasbihMaterial.OLTU_STONE) 0.92f else 1.0f
                val vol = if (material == TasbihMaterial.OLTU_STONE) 0.78f else 1.0f
                playSound(id, material.reverseSoundRes, vol, rate)
                vibrateTick(isHeavy = false)
            }
            else -> {
                playMaterialClick(material)
                vibrateTick(isHeavy = false)
            }
        }
    }

    fun playResetRestoreSound() {
        playSound(resetRestoreSoundId, R.raw.tasbih_reset_restore, 1.0f, 1.0f)
        if (vibrationEnabled && vibrator != null) {
            runCatching {
                if (vibrator.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(
                            VibrationEffect.createWaveform(
                                longArrayOf(0L, 18L, 45L, 16L, 42L, 20L, 50L, 28L),
                                -1
                            )
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(45L)
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------------------------
    // REALISTIC SINGLE-BEAD PHYSICS STATE (upper and lower stacks stay calm & still;
    // ONLY the grabbed bead detaches and slides along the twisted cord under your finger!)
    // -----------------------------------------------------------------------------------------
    var canvasWidthPx by remember { mutableFloatStateOf(720f) }
    var canvasHeightPx by remember { mutableFloatStateOf(1465f) }

    // +1 = single bead detached from UPPER stack, moving DOWN toward lower stack (+1 count)
    // -1 = single bead detached from LOWER stack, moving UP toward upper stack (-1 count)
    //  0 = idle (all beads resting cleanly against their respective stacks)
    var activeDragDir by remember { mutableIntStateOf(0) }
    val activeProgress = remember { Animatable(0f) } // 0f = resting edge, 1f = hit opposite stack

    // Subtle physical collision recoil on the receiving stack + gentle settle slide on source stack
    val lowerImpactPx = remember { Animatable(0f) }
    val upperImpactPx = remember { Animatable(0f) }
    val lowerSettlePx = remember { Animatable(0f) }
    val upperSettlePx = remember { Animatable(0f) }
    val resetCascadePx = remember { Animatable(0f) }

    var activeTapJob by remember { mutableStateOf<Job?>(null) }

    fun commitCountDelta(steps: Int) {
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

        val hitImameComplete = applied > 0 && item.totalTarget > 0 && next >= item.totalTarget
        val hitDivider = applied > 0 && TasbihStrandEngine.isDiskDividerCount(next, item.totalTarget)
        playBeadFeedback(
            isDivider = hitDivider,
            isImameComplete = hitImameComplete,
            reversePitch = applied < 0
        )
        persist()
    }

    fun triggerStackImpact(toLower: Boolean) {
        scope.launch {
            if (toLower) {
                lowerImpactPx.snapTo(9f)
                lowerImpactPx.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 780f))
            } else {
                upperImpactPx.snapTo(-9f)
                upperImpactPx.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 780f))
            }
        }
    }

    fun triggerSourceSettle(fromUpper: Boolean) {
        scope.launch {
            if (fromUpper) {
                upperSettlePx.snapTo(-28f)
                upperSettlePx.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 520f))
            } else {
                lowerSettlePx.snapTo(28f)
                lowerSettlePx.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 520f))
            }
        }
    }

    fun launchSingleBeadTap() {
        val item = TasbihDhikrCatalog.byIndex(selectedIndex)
        val prev = countsByDhikr[item.id] ?: 0
        val maxVal = if (item.totalTarget > 0) item.totalTarget else Int.MAX_VALUE
        if (prev >= maxVal) return

        // If a previous tap bead is still mid-flight, finish it immediately so rapid tapping never drops counts
        if (activeTapJob?.isActive == true) {
            activeTapJob?.cancel()
            activeDragDir = 0
            commitCountDelta(1)
            triggerStackImpact(toLower = true)
            triggerSourceSettle(fromUpper = true)
        }

        val currentNow = countsByDhikr[item.id] ?: 0
        if (currentNow >= maxVal) return

        activeTapJob = scope.launch {
            activeDragDir = 1
            activeProgress.snapTo(0f)
            activeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 128, easing = FastOutLinearInEasing)
            )
            activeDragDir = 0
            activeProgress.snapTo(0f)
            commitCountDelta(1)
            triggerStackImpact(toLower = true)
            triggerSourceSettle(fromUpper = true)
        }
    }

    val latestCommitDelta by rememberUpdatedState<(Int) -> Unit> { steps ->
        commitCountDelta(steps)
    }
    val latestLaunchTap by rememberUpdatedState { launchSingleBeadTap() }
    val latestTapToCount by rememberUpdatedState(tapToCount)
    val latestLeftHanded by rememberUpdatedState(leftHanded)
    val latestRawCount by rememberUpdatedState(currentRawCount)
    val latestTarget by rememberUpdatedState(activeItem.totalTarget)

    // Loaded photorealistic sprites for the selected material (including 33-bead disk divider!)
    val beadBitmap = ImageBitmap.imageResource(material.beadDrawableRes)
    val dividerBitmap = ImageBitmap.imageResource(material.dividerDrawableRes)
    val imameBitmap = ImageBitmap.imageResource(material.imameDrawableRes)
    val cordBitmap = ImageBitmap.imageResource(material.cordDrawableRes)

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
                    latestLaunchTap()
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
                var dragDir = 0 // +1 moving bead down from upper stack, -1 moving bead up from lower stack
                var dragOffsetPx = 0f
                val velocityTracker = VelocityTracker()

                detectVerticalDragGestures(
                    onDragStart = {
                        activeTapJob?.cancel()
                        dragDir = 0
                        dragOffsetPx = 0f
                        velocityTracker.resetTracking()
                        scope.launch { activeProgress.snapTo(0f) }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        val h = canvasHeightPx.coerceAtLeast(300f)
                        val gapHeight = h * 0.228f
                        val travelDist = (gapHeight * 0.62f).coerceAtLeast(80f)
                        val count = latestRawCount
                        val maxVal = if (latestTarget > 0) latestTarget else Int.MAX_VALUE

                        // Choose which single bead is grabbed as soon as thumb starts moving
                        if (dragDir == 0 && abs(dragAmount) > 1.5f) {
                            if (dragAmount > 0f && count < maxVal) {
                                dragDir = 1
                                activeDragDir = 1
                            } else if (dragAmount < 0f && count > 0) {
                                dragDir = -1
                                activeDragDir = -1
                            }
                        }

                        if (dragDir == 1) {
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                            val prog = (dragOffsetPx / travelDist).coerceIn(0f, 1.0f)
                            scope.launch { activeProgress.snapTo(prog) }

                            // Bead collided with lower stack -> click & dock, then catch next waiting bead!
                            if (dragOffsetPx >= travelDist) {
                                latestCommitDelta(1)
                                triggerStackImpact(toLower = true)
                                triggerSourceSettle(fromUpper = true)
                                dragOffsetPx -= travelDist
                                if (latestRawCount >= maxVal) {
                                    dragDir = 0
                                    activeDragDir = 0
                                    dragOffsetPx = 0f
                                    scope.launch { activeProgress.snapTo(0f) }
                                } else {
                                    val nextProg = (dragOffsetPx / travelDist).coerceIn(0f, 0.95f)
                                    scope.launch { activeProgress.snapTo(nextProg) }
                                }
                            }
                        } else if (dragDir == -1) {
                            dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtMost(0f)
                            val prog = (-dragOffsetPx / travelDist).coerceIn(0f, 1.0f)
                            scope.launch { activeProgress.snapTo(prog) }

                            // Bead pushed all the way back into upper stack -> reverse click & decrement!
                            if (-dragOffsetPx >= travelDist) {
                                latestCommitDelta(-1)
                                triggerStackImpact(toLower = false)
                                triggerSourceSettle(fromUpper = false)
                                dragOffsetPx += travelDist
                                if (latestRawCount <= 0) {
                                    dragDir = 0
                                    activeDragDir = 0
                                    dragOffsetPx = 0f
                                    scope.launch { activeProgress.snapTo(0f) }
                                } else {
                                    val nextProg = (-dragOffsetPx / travelDist).coerceIn(0f, 0.95f)
                                    scope.launch { activeProgress.snapTo(nextProg) }
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        val velY = velocityTracker.calculateVelocity().y
                        val currentProg = activeProgress.value
                        val finishingDir = dragDir
                        dragDir = 0
                        dragOffsetPx = 0f

                        if (finishingDir == 1) {
                            val shouldCommit = currentProg >= 0.42f || velY > 750f
                            scope.launch {
                                if (shouldCommit) {
                                    activeProgress.animateTo(1f, tween(95, easing = FastOutLinearInEasing))
                                    activeDragDir = 0
                                    activeProgress.snapTo(0f)
                                    latestCommitDelta(1)
                                    triggerStackImpact(toLower = true)
                                    triggerSourceSettle(fromUpper = true)
                                } else {
                                    // Dropped early -> slide softly back onto upper stack without counting
                                    activeProgress.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 540f))
                                    activeDragDir = 0
                                }
                            }
                        } else if (finishingDir == -1) {
                            val shouldCommit = currentProg >= 0.42f || velY < -750f
                            scope.launch {
                                if (shouldCommit) {
                                    activeProgress.animateTo(1f, tween(95, easing = FastOutLinearInEasing))
                                    activeDragDir = 0
                                    activeProgress.snapTo(0f)
                                    latestCommitDelta(-1)
                                    triggerStackImpact(toLower = false)
                                    triggerSourceSettle(fromUpper = false)
                                } else {
                                    // Released early -> falls softly back onto lower stack without undoing
                                    activeProgress.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 540f))
                                    activeDragDir = 0
                                }
                            }
                        } else {
                            activeDragDir = 0
                            scope.launch { activeProgress.snapTo(0f) }
                        }
                    },
                    onDragCancel = {
                        dragDir = 0
                        dragOffsetPx = 0f
                        scope.launch {
                            activeProgress.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 560f))
                            activeDragDir = 0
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
                        latestLaunchTap()
                    }
                }
            }
            .testTag("tasbih_counter_screen")
    ) {
        // FULL-SCREEN photorealistic Tasbih strand with static cord, 33-bead disk dividers,
        // and realistic single-bead touch-and-drag crossing physics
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

            // Exact physical proportions measured from the reference video frames (432x960)
            val beadW = (w * if (material == TasbihMaterial.AMBER) 0.215f else 0.232f).coerceAtLeast(8f)
            val beadH = (beadW * material.beadHeightToWidth).coerceAtLeast(8f)
            val divW = (w * 0.268f).coerceAtLeast(12f)
            val divH = (divW * material.dividerHeightToWidth).coerceAtLeast(6f)
            val imameW = (w * 0.244f).coerceAtLeast(8f)
            val imameH = (imameW * material.imameHeightToWidth).coerceAtLeast(16f)
            val gapHeight = h * 0.228f

            val gapTopY = gapCenterY - gapHeight * 0.5f
            val gapBottomY = gapCenterY + gapHeight * 0.5f

            fun pieceHeight(piece: StrandPiece): Float = when (piece) {
                StrandPiece.BEAD -> beadH
                StrandPiece.DISK_DIVIDER -> divH
                StrandPiece.IMAME -> imameH
            }

            fun pieceWidth(piece: StrandPiece): Float = when (piece) {
                StrandPiece.BEAD -> beadW
                StrandPiece.DISK_DIVIDER -> divW
                StrandPiece.IMAME -> imameW
            }

            fun pieceBitmap(piece: StrandPiece): ImageBitmap = when (piece) {
                StrandPiece.BEAD -> beadBitmap
                StrandPiece.DISK_DIVIDER -> dividerBitmap
                StrandPiece.IMAME -> imameBitmap
            }

            fun pieceStepGap(piece: StrandPiece): Float = when (piece) {
                StrandPiece.BEAD -> beadH * 1.022f
                StrandPiece.DISK_DIVIDER -> divH * 1.08f
                StrandPiece.IMAME -> imameH * 0.99f
            }

            // Static full-height twisted silk cord (never scrolls like a scrollbar!)
            val cordW = (w * 0.0115f).coerceAtLeast(3.5f).roundToInt().coerceAtLeast(2)
            val cordX = (cx - cordW / 2f).roundToInt()
            val safeCordSrcW = cordBitmap.width.coerceAtLeast(1)
            val tileH = (cordW * (cordBitmap.height.toFloat() / safeCordSrcW.toFloat()))
                .roundToInt()
                .coerceAtLeast(48)
            var cordY = 0
            while (cordY < h.roundToInt() + tileH) {
                drawImage(
                    image = cordBitmap,
                    dstOffset = IntOffset(cordX, cordY),
                    dstSize = IntSize(cordW, tileH)
                )
                cordY += tileH
            }

            val prog = activeProgress.value.let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
            val dragDir = activeDragDir
            val cascadeOffset = resetCascadePx.value.let { if (it.isFinite()) it else 0f }

            val upperStack = TasbihStrandEngine.upperStackBottomToUp(
                count = currentRawCount,
                totalTarget = activeItem.totalTarget,
                maxVisible = 7
            )
            val lowerStack = TasbihStrandEngine.lowerStackTopToDown(
                count = currentRawCount,
                totalTarget = activeItem.totalTarget,
                maxVisible = 7
            )

            // Draw resting LOWER stack (skip index 0 when dragging it upward!)
            val lowerSkipFirst = dragDir == -1 && lowerStack.isNotEmpty()
            var lowerCursorY = gapBottomY + lowerImpactPx.value + lowerSettlePx.value + cascadeOffset
            lowerStack.forEachIndexed { idx, piece ->
                val ph = pieceHeight(piece)
                val pw = pieceWidth(piece)
                if (!(idx == 0 && lowerSkipFirst)) {
                    drawStrandPiece(
                        bitmap = pieceBitmap(piece),
                        cx = cx,
                        topY = lowerCursorY,
                        pw = pw,
                        ph = ph,
                        canvasH = h
                    )
                }
                lowerCursorY += pieceStepGap(piece)
            }

            // Draw resting UPPER stack (skip index 0 when dragging it downward!)
            val upperSkipFirst = dragDir == 1 && upperStack.isNotEmpty()
            var upperCursorBottomY = gapTopY + upperImpactPx.value + upperSettlePx.value + cascadeOffset
            upperStack.forEachIndexed { idx, piece ->
                val ph = pieceHeight(piece)
                val pw = pieceWidth(piece)
                val topY = upperCursorBottomY - ph
                if (!(idx == 0 && upperSkipFirst)) {
                    drawStrandPiece(
                        bitmap = pieceBitmap(piece),
                        cx = cx,
                        topY = topY,
                        pw = pw,
                        ph = ph,
                        canvasH = h
                    )
                }
                upperCursorBottomY -= pieceStepGap(piece)
            }

            // Draw THE SINGLE DETACHED MOVING BEAD sliding smoothly along the silk cord!
            if (dragDir == 1 && upperStack.isNotEmpty()) {
                val movingPiece = upperStack.first()
                val pw = pieceWidth(movingPiece)
                val ph = pieceHeight(movingPiece)
                val startTopY = gapTopY - ph
                val endTopY = gapBottomY - ph * 0.96f
                val drawTopY = startTopY + (endTopY - startTopY) * prog
                drawStrandPiece(
                    bitmap = pieceBitmap(movingPiece),
                    cx = cx,
                    topY = drawTopY,
                    pw = pw,
                    ph = ph,
                    canvasH = h
                )
            } else if (dragDir == -1 && lowerStack.isNotEmpty()) {
                val movingPiece = lowerStack.first()
                val pw = pieceWidth(movingPiece)
                val ph = pieceHeight(movingPiece)
                val startTopY = gapBottomY
                val endTopY = gapTopY - ph * 0.04f
                val drawTopY = startTopY + (endTopY - startTopY) * prog
                drawStrandPiece(
                    bitmap = pieceBitmap(movingPiece),
                    cx = cx,
                    topY = drawTopY,
                    pw = pw,
                    ph = ph,
                    canvasH = h
                )
            }

            // Soft top & bottom black vignette fades so beads dissolve cleanly behind system bars
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.88f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.16f
                ),
                size = Size(w, h * 0.16f)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)),
                    startY = h * 0.86f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.86f),
                size = Size(w, h * 0.14f)
            )
        }

        // SAFE-AREA EDITORIAL HUD LAYER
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
                        .heightIn(min = 48.dp)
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
                        if (soundEnabled) {
                            playMaterialClick(material)
                        }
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

                        // Slim segmented horizontal progress bars matching the video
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

                        Spacer(modifier = Modifier.height(14.dp))

                        // Exact "Round X · Y today" editorial metadata line from the video
                        val roundNumber = totalSets + 1
                        Text(
                            text = when (language) {
                                AppLanguage.AMHARIC -> "ዙር $roundNumber  ·  ዛሬ $todayTotal"
                                AppLanguage.OROMIC -> "Marsaa $roundNumber  ·  Har'a $todayTotal"
                                AppLanguage.ARABIC -> "الجولة $roundNumber  ·  $todayTotal اليوم"
                                AppLanguage.ENGLISH -> "Round $roundNumber  ·  $todayTotal today"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.5.sp,
                            color = TextMuted
                        )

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
                        .heightIn(min = 48.dp)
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
                activeTapJob?.cancel()
                activeDragDir = 0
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
                // Preview an exact real bead click from the newly chosen material's bank!
                playMaterialClick(chosen)
                vibrateTick(isHeavy = false)
            },
            onToggleSound = { enabled ->
                soundEnabled = enabled
                persist()
                if (enabled) {
                    playMaterialClick(material)
                }
            },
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
                activeTapJob?.cancel()
                activeDragDir = 0
                countsByDhikr[activeItem.id] = 0
                showResetDialog = false
                persist()
                playResetRestoreSound()
                // Physical cascading drop settle back onto the imame!
                scope.launch {
                    resetCascadePx.snapTo(-46f)
                    resetCascadePx.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f)
                    )
                }
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

private fun DrawScope.drawStrandPiece(
    bitmap: ImageBitmap,
    cx: Float,
    topY: Float,
    pw: Float,
    ph: Float,
    canvasH: Float
) {
    if (topY < canvasH + ph && topY + ph > -ph) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(
                (cx - pw / 2f).roundToInt(),
                topY.roundToInt()
            ),
            dstSize = IntSize(
                pw.roundToInt().coerceAtLeast(1),
                ph.roundToInt().coerceAtLeast(1)
            )
        )
    }
}
