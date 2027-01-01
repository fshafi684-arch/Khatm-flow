package com.example.ui

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.data.TasbihSavedState
import com.example.domain.DateHelper
import com.example.model.AppLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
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
    onDismiss: () -> Unit,
    isLoaded: Boolean = true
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
    var voiceOverEnabled by remember { mutableStateOf(savedState.voiceOverEnabled) }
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
    val targetsByDhikr = remember {
        mutableStateMapOf<String, Int>().apply {
            putAll(TasbihStrandEngine.decodeTargetsMap(savedState.targetsByDhikrEncoded))
        }
    }
    var todayTotal by remember {
        mutableIntStateOf(if (savedState.todayDateIso == todayIso) savedState.todayTotal else 0)
    }
    var totalSets by remember { mutableIntStateOf(savedState.totalSets) }

    var showDhikrSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    // Track whether saved DataStore progress has been hydrated so a cold open never overwrites it with zeros
    var hydrated by remember { mutableStateOf(isLoaded) }
    val activeItem = TasbihDhikrCatalog.byIndex(selectedIndex)
    val effectiveTarget = targetsByDhikr[activeItem.id] ?: activeItem.totalTarget
    val currentRawCount = (countsByDhikr[activeItem.id] ?: 0).let {
        if (effectiveTarget > 0) it.coerceIn(0, effectiveTarget) else it.coerceAtLeast(0)
    }
    // Physical slot index on the strand (includes non-counting start/end IMAME and flat DISK_DIVIDER slots!)
    var strandPos by remember {
        mutableIntStateOf(TasbihStrandEngine.countingBeadsToSlot(currentRawCount, effectiveTarget))
    }
    LaunchedEffect(isLoaded, savedState) {
        if (!hydrated && isLoaded) {
            material = TasbihMaterial.fromCode(savedState.materialCode)
            soundEnabled = savedState.soundEnabled
            voiceOverEnabled = savedState.voiceOverEnabled
            vibrationEnabled = savedState.vibrationEnabled
            tapToCount = savedState.tapToCount
            volumeDownToCount = savedState.volumeDownToCount
            leftHanded = savedState.leftHanded
            keepScreenOn = savedState.keepScreenOn
            val loadedIndex = savedState.phraseIndex.coerceIn(0, TasbihDhikrCatalog.items.lastIndex)
            selectedIndex = loadedIndex
            countsByDhikr.clear()
            countsByDhikr.putAll(TasbihStrandEngine.decodeCountsMap(savedState.countsByDhikrEncoded))
            val loadedItem = TasbihDhikrCatalog.byIndex(loadedIndex)
            if (countsByDhikr.isEmpty() && savedState.count > 0) {
                countsByDhikr[loadedItem.id] = savedState.count
            }
            targetsByDhikr.clear()
            targetsByDhikr.putAll(TasbihStrandEngine.decodeTargetsMap(savedState.targetsByDhikrEncoded))
            todayTotal = if (savedState.todayDateIso == todayIso) savedState.todayTotal else 0
            totalSets = savedState.totalSets
            val loadedTarget = targetsByDhikr[loadedItem.id] ?: loadedItem.totalTarget
            val loadedCount = (countsByDhikr[loadedItem.id] ?: 0).let {
                if (loadedTarget > 0) it.coerceIn(0, loadedTarget) else it.coerceAtLeast(0)
            }
            strandPos = TasbihStrandEngine.countingBeadsToSlot(loadedCount, loadedTarget)
            hydrated = true
        }
    }
    val displayState = TasbihStrandEngine.displayState(
        item = activeItem,
        rawCount = currentRawCount,
        language = language,
        targetOverride = targetsByDhikr[activeItem.id]
    )

    // Keep screen awake, enforce true immersive full screen, and bind volume keys to MEDIA stream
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && window != null) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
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

    // Direct 48kHz stereo AudioTrack(MODE_STATIC) engine on USAGE_MEDIA with fixed MediaPlayer fallback
    val audioEngine = remember(context) { TasbihAudioEngine(context, scope) }
    val lastClickVariationIdx = remember { mutableMapOf<TasbihMaterial, Int>() }
    var mediaVolumeMuted by remember { mutableStateOf(audioEngine.isMediaVolumeZero()) }
    DisposableEffect(audioEngine) {
        onDispose { audioEngine.release() }
    }

    // Gentle offline voice-over engine for the currently selected dhikr phrase
    val voiceOverEngine = remember(context) { TasbihVoiceOverEngine(context) }
    DisposableEffect(voiceOverEngine) {
        onDispose { voiceOverEngine.release() }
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
        if (!hydrated) return
        val active = TasbihDhikrCatalog.byIndex(selectedIndex)
        val activeTarget = targetsByDhikr[active.id] ?: active.totalTarget
        onUpdateState(
            TasbihSavedState(
                phraseIndex = selectedIndex,
                count = countsByDhikr[active.id] ?: 0,
                targetCount = activeTarget,
                totalSets = totalSets,
                materialCode = material.code,
                soundEnabled = soundEnabled,
                voiceOverEnabled = voiceOverEnabled,
                vibrationEnabled = vibrationEnabled,
                tapToCount = tapToCount,
                volumeDownToCount = volumeDownToCount,
                leftHanded = leftHanded,
                keepScreenOn = keepScreenOn,
                todayTotal = todayTotal,
                todayDateIso = todayIso,
                countsByDhikrEncoded = TasbihStrandEngine.encodeCountsMap(countsByDhikr),
                targetsByDhikrEncoded = TasbihStrandEngine.encodeTargetsMap(targetsByDhikr)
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

    fun playSoundRes(rawResId: Int, volume: Float = 1.0f, rate: Float = 1.0f) {
        if (!soundEnabled) return
        mediaVolumeMuted = audioEngine.isMediaVolumeZero()
        audioEngine.play(rawResId, volume, rate)
    }

    fun playMaterialClick(targetMaterial: TasbihMaterial) {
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
        // Exact 1.0f pitch preserves every distinct real video click's true natural tone!
        playSoundRes(variations[nextIdx], 1.0f, 1.0f)
    }

    fun playBeadFeedback(
        isDivider: Boolean,
        isImameComplete: Boolean,
        reversePitch: Boolean = false
    ) {
        when {
            isImameComplete && !reversePitch -> {
                playSoundRes(R.raw.tasbih_imame_complete, 1.0f, 1.0f)
                vibrateTick(isHeavy = true)
            }
            isDivider && !reversePitch -> {
                playSoundRes(material.dividerSoundRes, 1.0f, 1.0f)
                vibrateTick(isHeavy = true)
            }
            reversePitch -> {
                val rate = if (material == TasbihMaterial.OLTU_STONE) 0.92f else 1.0f
                val vol = if (material == TasbihMaterial.OLTU_STONE) 0.78f else 1.0f
                playSoundRes(material.reverseSoundRes, vol, rate)
                vibrateTick(isHeavy = false)
            }
            else -> {
                playMaterialClick(material)
                vibrateTick(isHeavy = false)
            }
        }
    }

    fun playResetRestoreSound() {
        playSoundRes(R.raw.tasbih_reset_restore, 1.0f, 1.0f)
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
    val activeProgress = remember { Animatable(0f) } // 0f = resting edge, 1f = touching opposite stack
    // After touching the neighboring stack, carries the bead AND stack together up to +1 full bead step
    var activePushDir by remember { mutableIntStateOf(0) } // +1 pushing lower stack down, -1 pushing upper stack up
    val activePushPx = remember { Animatable(0f) }
    var activePushMaxPx by remember { mutableFloatStateOf(1f) }

    // Subtle physical collision recoil on the receiving stack + gentle settle slide on source stack
    val lowerImpactPx = remember { Animatable(0f) }
    val upperImpactPx = remember { Animatable(0f) }
    val lowerSettlePx = remember { Animatable(0f) }
    val upperSettlePx = remember { Animatable(0f) }
    val resetCascadePx = remember { Animatable(0f) }

    // Realistic pendulum sway across the hanging strand & subtle stone rotation impulse on impact
    val strandSwayPx = remember { Animatable(0f) }
    val impactRoll = remember { Animatable(0f) }
    var lastSwaySign by remember { mutableFloatStateOf(1f) }
    var dragHorizontalBiasPx by remember { mutableFloatStateOf(0f) }

    var activeTapJob by remember { mutableStateOf<Job?>(null) }

    /**
     * Advances or rewinds the physical strand by EXACTLY ONE piece (`dir` = +1 or -1).
     * Flat disk dividers and the pointed start/end imame slide & play their distinct acoustic
     * feedback WITHOUT incrementing or decrementing the dhikr count or today's total!
     */
    fun stepStrandByOne(dir: Int) {
        if (dir == 0) return
        val item = TasbihDhikrCatalog.byIndex(selectedIndex)
        val target = targetsByDhikr[item.id] ?: item.totalTarget
        val maxSlot = TasbihStrandEngine.maxStrandSlot(target)
        val prevSlot = strandPos
        val nextSlot = (prevSlot + if (dir > 0) 1 else -1).coerceIn(0, maxSlot)
        if (nextSlot == prevSlot) return

        // Identify the exact physical piece that just slid across the twisted silk cord
        val movedPiece = if (dir > 0) {
            TasbihStrandEngine.pieceAtSlot(nextSlot, target)
        } else {
            TasbihStrandEngine.pieceAtSlot(prevSlot, target)
        }

        strandPos = nextSlot

        val prevCount = countsByDhikr[item.id] ?: 0
        val newCount = TasbihStrandEngine.countForSlot(nextSlot, target)
        val countDelta = newCount - prevCount

        if (movedPiece == StrandPiece.BEAD && countDelta != 0) {
            countsByDhikr[item.id] = newCount
            if (countDelta > 0) {
                todayTotal += countDelta
                if (target > 0 && newCount >= target && prevCount < target) {
                    totalSets += 1
                }
            } else {
                todayTotal = (todayTotal + countDelta).coerceAtLeast(0)
            }
        }

        val endSlot = TasbihStrandEngine.endImameSlot(target)
        when {
            dir > 0 && movedPiece == StrandPiece.IMAME && endSlot != null && nextSlot == endSlot -> {
                playBeadFeedback(isDivider = false, isImameComplete = true, reversePitch = false)
            }
            dir > 0 && movedPiece == StrandPiece.DISK_DIVIDER -> {
                playBeadFeedback(isDivider = true, isImameComplete = false, reversePitch = false)
            }
            dir < 0 -> {
                playBeadFeedback(
                    isDivider = movedPiece == StrandPiece.DISK_DIVIDER,
                    isImameComplete = false,
                    reversePitch = true
                )
            }
            else -> {
                playBeadFeedback(isDivider = false, isImameComplete = false, reversePitch = false)
            }
        }
        // Softly play the real recorded male dhikr voice when a counting bead advances forward
        if (soundEnabled && voiceOverEnabled && dir > 0 && movedPiece == StrandPiece.BEAD && countDelta > 0) {
            val spokenState = TasbihStrandEngine.displayState(
                item = item,
                rawCount = (newCount - 1).coerceAtLeast(0),
                language = language,
                targetOverride = target
            )
            voiceOverEngine.playDhikr(
                dhikrId = item.id,
                phaseIndex = spokenState.phaseIndex,
                volume = 0.45f
            )
        }
        persist()
    }

    fun pieceStepPxForCurrentMaterial(piece: StrandPiece): Float {
        val w = canvasWidthPx.coerceAtLeast(200f)
        val beadW = (w * if (material == TasbihMaterial.AMBER) 0.220f else 0.238f).coerceAtLeast(8f)
        val beadH = (beadW * material.beadHeightToWidth).coerceAtLeast(8f)
        val divW = (w * if (material == TasbihMaterial.TURQUOISE) 0.212f else 0.258f).coerceAtLeast(12f)
        val divH = (divW * material.dividerHeightToWidth).coerceAtLeast(6f)
        val imameW = (w * 0.248f).coerceAtLeast(8f)
        val imameH = (imameW * material.imameHeightToWidth).coerceAtLeast(16f)
        return when (piece) {
            StrandPiece.BEAD -> beadH * 1.022f
            StrandPiece.DISK_DIVIDER -> divH * 1.08f
            StrandPiece.IMAME -> imameH * 0.99f
        }
    }

    fun triggerPendulumSway(intensity: Float = 1f) {
        lastSwaySign = -lastSwaySign
        val w = canvasWidthPx.coerceAtLeast(320f)
        val kickPx = (w * 0.026f * intensity * (0.82f + Random.nextFloat() * 0.34f))
            .coerceIn(5f, 26f) * lastSwaySign
        scope.launch {
            strandSwayPx.animateTo(
                targetValue = (strandSwayPx.value * 0.35f + kickPx).coerceIn(-30f, 30f),
                animationSpec = tween(durationMillis = 85, easing = FastOutLinearInEasing)
            )
            // Soft heavy pendulum oscillation (2-3 gentle swings)
            strandSwayPx.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.28f, stiffness = 150f)
            )
        }
        scope.launch {
            impactRoll.snapTo(lastSwaySign * 0.14f * intensity.coerceIn(0.6f, 1.4f))
            impactRoll.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.38f, stiffness = 220f)
            )
        }
    }

    /**
     * Phase 2 (after contact):
     * - The newly docked bead AND the touched stack move together from contact position
     *   down/up into the exact resting place of the touched bead (zero jump!).
     * - The remaining trailing beads on the source side finish gliding smoothly into the
     *   exact starting place of the dragged bead.
     * - Sends a realistic damped pendulum sway & subtle rotational settle down the cord!
     */
    fun triggerFollowAndCarry(toLower: Boolean, movedPiece: StrandPiece) {
        val stepPx = pieceStepPxForCurrentMaterial(movedPiece)
        val remainingFollowPx = stepPx * 0.22f
        val swayWeight = when (movedPiece) {
            StrandPiece.BEAD -> 1.0f
            StrandPiece.DISK_DIVIDER -> 0.78f
            StrandPiece.IMAME -> 1.28f
        }
        triggerPendulumSway(intensity = swayWeight)
        scope.launch {
            if (toLower) {
                lowerImpactPx.snapTo(-stepPx)
                lowerImpactPx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 430f)
                )
            } else {
                upperImpactPx.snapTo(stepPx)
                upperImpactPx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 430f)
                )
            }
        }
        scope.launch {
            if (toLower) {
                upperSettlePx.snapTo(-remainingFollowPx)
                upperSettlePx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 390f)
                )
            } else {
                lowerSettlePx.snapTo(remainingFollowPx)
                lowerSettlePx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 390f)
                )
            }
        }
    }

    fun launchSingleBeadTap() {
        val item = TasbihDhikrCatalog.byIndex(selectedIndex)
        val target = targetsByDhikr[item.id] ?: item.totalTarget
        val maxSlot = TasbihStrandEngine.maxStrandSlot(target)
        if (strandPos >= maxSlot) return

        // If a previous tap bead is still mid-flight, finish it immediately so rapid tapping never drops steps
        if (activeTapJob?.isActive == true) {
            activeTapJob?.cancel()
            activeDragDir = 0
            val pendingPiece = TasbihStrandEngine.pieceAtSlot(strandPos + 1, target)
            stepStrandByOne(1)
            triggerFollowAndCarry(toLower = true, movedPiece = pendingPiece)
        }

        if (strandPos >= maxSlot) return

        activeTapJob = scope.launch {
            val movingPiece = TasbihStrandEngine.pieceAtSlot(strandPos + 1, target)
            activeDragDir = 1
            activeProgress.snapTo(0f)
            activeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 155, easing = FastOutLinearInEasing)
            )
            activeDragDir = 0
            activeProgress.snapTo(0f)
            stepStrandByOne(1)
            triggerFollowAndCarry(toLower = true, movedPiece = movingPiece)
        }
    }

    val latestStepOne by rememberUpdatedState<(Int) -> Unit> { dir ->
        stepStrandByOne(dir)
    }
    val latestLaunchTap by rememberUpdatedState { launchSingleBeadTap() }
    val latestTapToCount by rememberUpdatedState(tapToCount)
    val latestLeftHanded by rememberUpdatedState(leftHanded)
    val latestStrandPos by rememberUpdatedState(strandPos)
    val latestTarget by rememberUpdatedState(effectiveTarget)

    // Loaded photorealistic sprites for the selected material (including 7 unique studio-lit turquoise beads!)
    val beadBitmap = ImageBitmap.imageResource(material.beadDrawableRes)
    val beadVariantBitmaps = material.beadVariantDrawables.map { ImageBitmap.imageResource(it) }
    val dividerBitmap = ImageBitmap.imageResource(material.dividerDrawableRes)
    val imameBitmap = ImageBitmap.imageResource(material.imameDrawableRes)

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
                var contactDistPx = 120f
                var pushDistPx = 140f
                var committedInThisDrag = false // STRICT: one drag gesture moves at most ONE bead!
                val velocityTracker = VelocityTracker()

                detectVerticalDragGestures(
                    onDragStart = {
                        activeTapJob?.cancel()
                        dragDir = 0
                        dragOffsetPx = 0f
                        committedInThisDrag = false
                        activePushDir = 0
                        velocityTracker.resetTracking()
                        scope.launch {
                            activeProgress.snapTo(0f)
                            activePushPx.snapTo(0f)
                            lowerImpactPx.snapTo(0f)
                            upperImpactPx.snapTo(0f)
                            lowerSettlePx.snapTo(0f)
                            upperSettlePx.snapTo(0f)
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        val h = canvasHeightPx.coerceAtLeast(300f)
                        val w = canvasWidthPx.coerceAtLeast(200f)
                        val gapHeight = h * 0.236f
                        val pos = latestStrandPos
                        val maxSlot = TasbihStrandEngine.maxStrandSlot(latestTarget)

                        // Lock drag direction & compute exact gap + 1-bead push travel for the grabbed piece
                        if (dragDir == 0 && !committedInThisDrag && abs(dragAmount) > 1.5f) {
                            if (dragAmount > 0f && pos < maxSlot) {
                                val movingPiece = TasbihStrandEngine.pieceAtSlot(pos + 1, latestTarget)
                                val ph = when (movingPiece) {
                                    StrandPiece.BEAD -> (w * if (material == TasbihMaterial.AMBER) 0.220f else 0.238f) * material.beadHeightToWidth
                                    StrandPiece.DISK_DIVIDER -> (w * if (material == TasbihMaterial.TURQUOISE) 0.212f else 0.258f) * material.dividerHeightToWidth
                                    StrandPiece.IMAME -> (w * 0.248f) * material.imameHeightToWidth
                                }
                                contactDistPx = (gapHeight - ph).coerceAtLeast(32f)
                                pushDistPx = pieceStepPxForCurrentMaterial(movingPiece).coerceAtLeast(24f)
                                activePushMaxPx = pushDistPx
                                dragDir = 1
                                activeDragDir = 1
                                lastSwaySign = -lastSwaySign
                                dragHorizontalBiasPx = lastSwaySign * 5f
                            } else if (dragAmount < 0f && pos > 0) {
                                val movingPiece = TasbihStrandEngine.pieceAtSlot(pos, latestTarget)
                                val ph = when (movingPiece) {
                                    StrandPiece.BEAD -> (w * if (material == TasbihMaterial.AMBER) 0.220f else 0.238f) * material.beadHeightToWidth
                                    StrandPiece.DISK_DIVIDER -> (w * if (material == TasbihMaterial.TURQUOISE) 0.212f else 0.258f) * material.dividerHeightToWidth
                                    StrandPiece.IMAME -> (w * 0.248f) * material.imameHeightToWidth
                                }
                                contactDistPx = (gapHeight - ph).coerceAtLeast(32f)
                                pushDistPx = pieceStepPxForCurrentMaterial(movingPiece).coerceAtLeast(24f)
                                activePushMaxPx = pushDistPx
                                dragDir = -1
                                activeDragDir = -1
                                lastSwaySign = -lastSwaySign
                                dragHorizontalBiasPx = lastSwaySign * 5f
                            }
                        }

                        val maxDragPx = contactDistPx + pushDistPx

                        if (dragDir == 1) {
                            if (!committedInThisDrag) {
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxDragPx)
                                val prog = (dragOffsetPx / contactDistPx).coerceIn(0f, 1f)
                                scope.launch { activeProgress.snapTo(prog) }

                                // Phase 1 -> Phase 2 transition right at exact kissing contact with lower stack:
                                // Click + soft voice + haptic + pendulum sway fire on impact,
                                // AND the grabbed bead stays locked with the lower stack under your finger!
                                if (dragOffsetPx >= contactDistPx) {
                                    committedInThisDrag = true
                                    val pushNow = (dragOffsetPx - contactDistPx).coerceIn(0f, pushDistPx)
                                    val movedPiece = TasbihStrandEngine.pieceAtSlot(pos + 1, latestTarget)
                                    activeDragDir = 0
                                    activePushDir = 1
                                    activePushMaxPx = pushDistPx
                                    dragHorizontalBiasPx = 0f
                                    scope.launch {
                                        activeProgress.snapTo(0f)
                                        activePushPx.snapTo(pushNow)
                                    }
                                    latestStepOne(1)
                                    triggerPendulumSway(
                                        intensity = when (movedPiece) {
                                            StrandPiece.BEAD -> 1.0f
                                            StrandPiece.DISK_DIVIDER -> 0.78f
                                            StrandPiece.IMAME -> 1.28f
                                        }
                                    )
                                }
                            } else {
                                // Phase 2: bead keeps following the hand TOGETHER with the touched lower stack,
                                // and stops hard after moving exactly ONE bead height down!
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(contactDistPx, maxDragPx)
                                val pushNow = (dragOffsetPx - contactDistPx).coerceIn(0f, pushDistPx)
                                scope.launch { activePushPx.snapTo(pushNow) }
                            }
                        } else if (dragDir == -1) {
                            if (!committedInThisDrag) {
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-maxDragPx, 0f)
                                val prog = (-dragOffsetPx / contactDistPx).coerceIn(0f, 1f)
                                scope.launch { activeProgress.snapTo(prog) }

                                // Exact kissing contact with upper stack (rewinding 1 bead)
                                if (-dragOffsetPx >= contactDistPx) {
                                    committedInThisDrag = true
                                    val pushNow = (-dragOffsetPx - contactDistPx).coerceIn(0f, pushDistPx)
                                    val movedPiece = TasbihStrandEngine.pieceAtSlot(pos, latestTarget)
                                    activeDragDir = 0
                                    activePushDir = -1
                                    activePushMaxPx = pushDistPx
                                    dragHorizontalBiasPx = 0f
                                    scope.launch {
                                        activeProgress.snapTo(0f)
                                        activePushPx.snapTo(pushNow)
                                    }
                                    latestStepOne(-1)
                                    triggerPendulumSway(
                                        intensity = when (movedPiece) {
                                            StrandPiece.BEAD -> 1.0f
                                            StrandPiece.DISK_DIVIDER -> 0.78f
                                            StrandPiece.IMAME -> 1.28f
                                        }
                                    )
                                }
                            } else {
                                // Phase 2: bead keeps following the hand TOGETHER with the touched upper stack,
                                // and stops hard after moving exactly ONE bead height up!
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(-maxDragPx, -contactDistPx)
                                val pushNow = (-dragOffsetPx - contactDistPx).coerceIn(0f, pushDistPx)
                                scope.launch { activePushPx.snapTo(pushNow) }
                            }
                        }
                    },
                    onDragEnd = {
                        if (committedInThisDrag) {
                            val finishedPushDir = activePushDir
                            val finishMax = activePushMaxPx.coerceAtLeast(1f)
                            committedInThisDrag = false
                            dragDir = 0
                            dragOffsetPx = 0f
                            dragHorizontalBiasPx = 0f
                            scope.launch {
                                // Smoothly glide the pushed stack the remaining fraction of the single bead step
                                if (activePushPx.value < finishMax - 0.5f) {
                                    activePushPx.animateTo(
                                        targetValue = finishMax,
                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                                    )
                                }
                                if (finishedPushDir == activePushDir) {
                                    activePushDir = 0
                                    activePushPx.snapTo(0f)
                                }
                            }
                            return@detectVerticalDragGestures
                        }

                        val velY = velocityTracker.calculateVelocity().y
                        val currentProg = activeProgress.value
                        val finishingDir = dragDir
                        val pos = latestStrandPos
                        val target = latestTarget
                        dragDir = 0
                        dragOffsetPx = 0f
                        dragHorizontalBiasPx = 0f

                        if (finishingDir == 1) {
                            val shouldCommit = currentProg >= 0.45f || velY > 750f
                            scope.launch {
                                if (shouldCommit) {
                                    val movedPiece = TasbihStrandEngine.pieceAtSlot(pos + 1, target)
                                    activeProgress.animateTo(1f, tween(95, easing = FastOutLinearInEasing))
                                    activeDragDir = 0
                                    activeProgress.snapTo(0f)
                                    latestStepOne(1)
                                    triggerFollowAndCarry(toLower = true, movedPiece = movedPiece)
                                } else {
                                    activeProgress.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 540f))
                                    activeDragDir = 0
                                }
                            }
                        } else if (finishingDir == -1) {
                            val shouldCommit = currentProg >= 0.45f || velY < -750f
                            scope.launch {
                                if (shouldCommit) {
                                    val movedPiece = TasbihStrandEngine.pieceAtSlot(pos, target)
                                    activeProgress.animateTo(1f, tween(95, easing = FastOutLinearInEasing))
                                    activeDragDir = 0
                                    activeProgress.snapTo(0f)
                                    latestStepOne(-1)
                                    triggerFollowAndCarry(toLower = false, movedPiece = movedPiece)
                                } else {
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
                        val wasCommitted = committedInThisDrag
                        val finishMax = activePushMaxPx.coerceAtLeast(1f)
                        committedInThisDrag = false
                        dragDir = 0
                        dragOffsetPx = 0f
                        dragHorizontalBiasPx = 0f
                        scope.launch {
                            if (wasCommitted) {
                                activePushPx.animateTo(finishMax, spring(dampingRatio = 0.80f, stiffness = 420f))
                                activePushDir = 0
                                activePushPx.snapTo(0f)
                            } else {
                                activeProgress.animateTo(0f, spring(dampingRatio = 0.80f, stiffness = 560f))
                                activeDragDir = 0
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val strandCenterX = if (latestLeftHanded) {
                        canvasWidthPx * 0.305f
                    } else {
                        canvasWidthPx * 0.695f
                    }
                    val nearStrand = abs(offset.x - strandCenterX) <= canvasWidthPx * 0.27f
                    if (latestTapToCount || nearStrand) {
                        latestLaunchTap()
                    }
                }
            }
            .testTag("tasbih_counter_screen")
    ) {
        // FULL-SCREEN photorealistic Tasbih strand with static cord, non-counting 33-bead disk dividers,
        // start/end pointed imame only, and strict one-bead-per-scrub physics
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tasbih_tap_circle")
        ) {
            val w = size.width
            val h = size.height
            if (w <= 2f || h <= 2f || !w.isFinite() || !h.isFinite()) return@Canvas

            val cx = if (leftHanded) w * 0.305f else w * 0.695f
            val gapCenterY = h * 0.50f
            val glowRadius = (w * 0.36f).coerceAtLeast(16f)

            // Ultra-subtle ambient depth directly behind the cord while keeping background pure OLED black
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(material.glowColor.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, gapCenterY),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(cx, gapCenterY)
            )

            // Proportions matched to the reference screenshots
            val beadW = (w * if (material == TasbihMaterial.AMBER) 0.220f else 0.238f).coerceAtLeast(8f)
            val beadH = (beadW * material.beadHeightToWidth).coerceAtLeast(8f)
            val divW = (w * if (material == TasbihMaterial.TURQUOISE) 0.174f else 0.258f).coerceAtLeast(12f)
            val divH = (divW * material.dividerHeightToWidth).coerceAtLeast(6f)
            val imameW = (w * 0.248f).coerceAtLeast(8f)
            val imameH = (imameW * material.imameHeightToWidth).coerceAtLeast(16f)
            val gapHeight = h * 0.236f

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

            val prog = activeProgress.value.let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
            val dragDir = activeDragDir
            val cascadeOffset = resetCascadePx.value.let { if (it.isFinite()) it else 0f }
            val rollImpulse = impactRoll.value.let { if (it.isFinite()) it else 0f }
            // Smooth pendulum sway combining damped impulse + tiny mid-drag pull
            val dragSwingCurve = if (dragDir != 0) sin(prog * PI.toFloat()) * dragHorizontalBiasPx else 0f
            val baseSwayPx = (strandSwayPx.value + dragSwingCurve).let { if (it.isFinite()) it else 0f }
            val isTurquoise = material == TasbihMaterial.TURQUOISE

            val upperStack = TasbihStrandEngine.upperStackBySlot(
                strandPos = strandPos,
                totalTarget = effectiveTarget,
                maxVisible = 7
            )
            val lowerStack = TasbihStrandEngine.lowerStackBySlot(
                strandPos = strandPos,
                totalTarget = effectiveTarget,
                maxVisible = 7
            )
            val endSlot = TasbihStrandEngine.endImameSlot(effectiveTarget)
            val clampedLowerStartSlot = if (endSlot != null && strandPos > endSlot) endSlot else strandPos.coerceAtLeast(0)
            val upperStartSlot = strandPos.coerceAtLeast(0) + 1

            // Phase 2 locked push-carry offset: right at contact, pushPx=0 -> stack sits shifted by -stepPx
            // (so the newly touched bead is at the exact kissing position, 0px jump!).
            // As the user keeps dragging down/up, BOTH the bead and stack glide together 1:1 until pushPx == maxPush
            // (one full bead step), where it rests flush at 0f and stops!
            val pushDir = activePushDir
            val pushPx = activePushPx.value.let { if (it.isFinite()) it.coerceIn(0f, activePushMaxPx) else 0f }
            val pushRemaining = (pushPx - activePushMaxPx).coerceIn(-activePushMaxPx, 0f)
            val pushLowerShift = if (pushDir == 1) pushRemaining else 0f
            val pushUpperShift = if (pushDir == -1) -pushRemaining else 0f

            // Subtle trailing glide on the source stack while crossing the gap / pushing
            val followCurve = ((prog - 0.10f) / 0.90f).coerceIn(0f, 1f) * 0.25f
            val upperFollowShift = when {
                dragDir == 1 && upperStack.isNotEmpty() -> pieceStepGap(upperStack.first()) * followCurve
                pushDir == 1 -> pushRemaining * 0.75f
                else -> 0f
            }
            val lowerFollowShift = when {
                dragDir == -1 && lowerStack.isNotEmpty() -> -pieceStepGap(lowerStack.first()) * followCurve
                pushDir == -1 -> -pushRemaining * 0.75f
                else -> 0f
            }

            // Compute exact live bead-hole contact points so cord AO & color bounce track every bead cleanly
            val liveLowerTopY = gapBottomY + lowerImpactPx.value + lowerSettlePx.value + cascadeOffset + lowerFollowShift + pushLowerShift
            val liveUpperBottomY = gapTopY + upperImpactPx.value + upperSettlePx.value + cascadeOffset + upperFollowShift + pushUpperShift
            val cordUpperContactY = when {
                dragDir == 1 && upperStack.size > 1 -> liveUpperBottomY - pieceStepGap(upperStack.first())
                dragDir == 1 -> null
                upperStack.isNotEmpty() -> liveUpperBottomY
                else -> null
            }
            val cordLowerContactY = when {
                dragDir == -1 && lowerStack.size > 1 -> liveLowerTopY + pieceStepGap(lowerStack.first())
                dragDir == -1 -> null
                lowerStack.isNotEmpty() -> liveLowerTopY
                else -> null
            }
            val movingTopForCord = when {
                dragDir == 1 && upperStack.isNotEmpty() -> {
                    val ph = pieceHeight(upperStack.first())
                    (gapTopY - ph) + (gapBottomY - gapTopY) * prog
                }
                dragDir == -1 && lowerStack.isNotEmpty() -> gapBottomY + (gapTopY - gapBottomY) * prog
                else -> null
            }
            val movingBottomForCord = when {
                dragDir == 1 && upperStack.isNotEmpty() -> movingTopForCord?.plus(pieceHeight(upperStack.first()))
                dragDir == -1 && lowerStack.isNotEmpty() -> movingTopForCord?.plus(pieceHeight(lowerStack.first()))
                else -> null
            }

            // Full-height realistic 3D twisted silk cord curved naturally by the live pendulum swing
            val cordW = (w * if (isTurquoise) 0.0175f else 0.0155f).coerceAtLeast(4.5f)
            with(TasbihTurquoiseRenderer) {
                drawRealisticCord(
                    material = material,
                    cx = cx,
                    canvasH = h,
                    cordWidthPx = cordW,
                    baseSwayPx = baseSwayPx,
                    upperBeadBottomY = cordUpperContactY,
                    lowerBeadTopY = cordLowerContactY,
                    movingBeadTopY = movingTopForCord,
                    movingBeadBottomY = movingBottomForCord
                )
            }

            fun renderPiece(
                piece: StrandPiece,
                slot: Int,
                topY: Float,
                pw: Float,
                ph: Float,
                extraRotY: Float = 0f,
                extraRotX: Float = 0f,
                extraLateralPx: Float = 0f
            ) {
                val midY = topY + ph * 0.5f
                val localSway = TasbihTurquoiseRenderer.swayAtY(midY, h, baseSwayPx) + extraLateralPx
                val pieceCx = cx + localSway
                val tiltDeg = (localSway / w.coerceAtLeast(1f)) * 125f

                if (piece == StrandPiece.BEAD) {
                    if (material == TasbihMaterial.AMBER) {
                        with(TasbihTurquoiseRenderer) {
                            drawMaterialBead3D(
                                material = material,
                                slot = slot,
                                cx = pieceCx,
                                topY = topY,
                                pw = pw,
                                ph = ph,
                                canvasH = h,
                                extraRotY = extraRotY,
                                extraRotX = extraRotX,
                                tiltDeg = tiltDeg
                            )
                        }
                    } else {
                        val bitmapForPiece = if (beadVariantBitmaps.size > 1) {
                            // Authentic cadence matching the reference video: alternating smooth luminous sky-blue,
                            // delicately cracked, and heavily spiderweb-veined turquoise stones
                            val cadence = intArrayOf(1, 0, 3, 6, 4, 5, 2)
                            val posIdx = ((slot % cadence.size) + cadence.size) % cadence.size
                            beadVariantBitmaps[cadence[posIdx]]
                        } else {
                            pieceBitmap(piece)
                        }
                        with(TasbihTurquoiseRenderer) {
                            drawPhotorealisticBead3D(
                                material = material,
                                bitmap = bitmapForPiece,
                                slot = slot,
                                cx = pieceCx,
                                topY = topY,
                                pw = pw,
                                ph = ph,
                                canvasH = h,
                                extraRotY = extraRotY,
                                extraRotX = extraRotX,
                                tiltDeg = tiltDeg
                            )
                        }
                    }
                } else {
                    drawStrandPiece(
                        bitmap = pieceBitmap(piece),
                        cx = pieceCx,
                        topY = topY,
                        pw = pw,
                        ph = ph,
                        canvasH = h,
                        tiltDeg = tiltDeg
                    )
                }
            }

            // Draw LOWER stack (skip index 0 when dragging it upward; carries together with bead during Phase 2!)
            val lowerSkipFirst = dragDir == -1 && lowerStack.isNotEmpty()
            var lowerCursorY = gapBottomY + lowerImpactPx.value + lowerSettlePx.value + cascadeOffset + lowerFollowShift + pushLowerShift
            lowerStack.forEachIndexed { idx, piece ->
                val ph = pieceHeight(piece)
                val pw = pieceWidth(piece)
                if (!(idx == 0 && lowerSkipFirst)) {
                    val slot = clampedLowerStartSlot - idx
                    val decay = (1f - idx * 0.22f).coerceAtLeast(0.15f)
                    val swayExtra = if (idx == 0) 0f else baseSwayPx * 0.08f * idx
                    renderPiece(
                        piece = piece,
                        slot = slot,
                        topY = lowerCursorY,
                        pw = pw,
                        ph = ph,
                        extraRotY = rollImpulse * decay * (if (idx % 2 == 0) 1f else -0.7f),
                        extraRotX = rollImpulse * 0.55f * decay,
                        extraLateralPx = swayExtra * (if (idx % 2 == 0) 0.1f else -0.08f)
                    )
                }
                lowerCursorY += pieceStepGap(piece)
            }

            // Draw UPPER stack (skip index 0 when dragging it downward; carries together with bead during Phase 2!)
            val upperSkipFirst = dragDir == 1 && upperStack.isNotEmpty()
            var upperCursorBottomY = gapTopY + upperImpactPx.value + upperSettlePx.value + cascadeOffset + upperFollowShift + pushUpperShift
            upperStack.forEachIndexed { idx, piece ->
                val ph = pieceHeight(piece)
                val pw = pieceWidth(piece)
                val topY = upperCursorBottomY - ph
                if (!(idx == 0 && upperSkipFirst)) {
                    val slot = upperStartSlot + idx
                    val decay = (1f - idx * 0.24f).coerceAtLeast(0.15f)
                    renderPiece(
                        piece = piece,
                        slot = slot,
                        topY = topY,
                        pw = pw,
                        ph = ph,
                        extraRotY = rollImpulse * 0.65f * decay * (if (idx % 2 == 0) -1f else 0.7f),
                        extraRotX = -rollImpulse * 0.35f * decay
                    )
                }
                upperCursorBottomY -= pieceStepGap(piece)
            }

            // Draw THE SINGLE DETACHED MOVING BEAD sliding smoothly along the curving cord & rotating on its axis!
            if (dragDir == 1 && upperStack.isNotEmpty()) {
                val movingPiece = upperStack.first()
                val movingSlot = upperStartSlot
                val pw = pieceWidth(movingPiece)
                val ph = pieceHeight(movingPiece)
                val startTopY = gapTopY - ph
                val endTopY = gapBottomY - ph
                val drawTopY = startTopY + (endTopY - startTopY) * prog
                val spec = TasbihTurquoiseRenderer.specForSlot(movingSlot)
                // Noticeable natural stone tumble/rotation during the drop!
                val dropEase = sin(prog * PI.toFloat() * 0.5f)
                renderPiece(
                    piece = movingPiece,
                    slot = movingSlot,
                    topY = drawTopY,
                    pw = pw,
                    ph = ph,
                    extraRotY = spec.dropTwistY * dropEase,
                    extraRotX = spec.dropRollX * dropEase
                )
            } else if (dragDir == -1 && lowerStack.isNotEmpty()) {
                val movingPiece = lowerStack.first()
                val movingSlot = clampedLowerStartSlot
                val pw = pieceWidth(movingPiece)
                val ph = pieceHeight(movingPiece)
                val startTopY = gapBottomY
                val endTopY = gapTopY
                val drawTopY = startTopY + (endTopY - startTopY) * prog
                val spec = TasbihTurquoiseRenderer.specForSlot(movingSlot)
                val dropEase = sin(prog * PI.toFloat() * 0.5f)
                renderPiece(
                    piece = movingPiece,
                    slot = movingSlot,
                    topY = drawTopY,
                    pw = pw,
                    ph = ph,
                    extraRotY = -spec.dropTwistY * dropEase,
                    extraRotX = -spec.dropRollX * dropEase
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
                        if (!soundEnabled) voiceOverEngine.stop()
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

                        Spacer(modifier = Modifier.height(32.dp))

                        // Odometer vertical scroll transition: scrolls UP on increase, DOWN on decrease
                        AnimatedContent(
                            targetState = displayState.displayCount,
                            transitionSpec = {
                                val movingUp = targetState >= initialState
                                val enter = slideInVertically(
                                    animationSpec = tween(durationMillis = 190)
                                ) { fullHeight -> if (movingUp) fullHeight else -fullHeight } +
                                    fadeIn(animationSpec = tween(durationMillis = 150))
                                val exit = slideOutVertically(
                                    animationSpec = tween(durationMillis = 170)
                                ) { fullHeight -> if (movingUp) -fullHeight else fullHeight } +
                                    fadeOut(animationSpec = tween(durationMillis = 130))
                                (enter togetherWith exit).using(SizeTransform(clip = true))
                            },
                            label = "tasbih_rolling_count"
                        ) { animatedCount ->
                            Text(
                                text = animatedCount.toString(),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraLight,
                                fontSize = 96.sp,
                                lineHeight = 98.sp,
                                letterSpacing = (-3).sp,
                                color = TextPrimary,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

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
                                AppLanguage.AMHARIC -> "ያለ ገደብ"
                                AppLanguage.OROMIC -> "Daangaa malee"
                                AppLanguage.ARABIC -> "بلا حد"
                                AppLanguage.ENGLISH -> "No limit"
                            }
                        }
                        Text(
                            text = statusLabel,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = if (displayState.isComplete) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.5.sp,
                            color = if (displayState.isComplete) material.accentColor else TextSecondary
                        )

                        if (displayState.segmentFractions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))

                            // 3 broken segments ONLY for 33-partition Salah dhikr; single continuous bar for all others
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val barCount = displayState.segmentFractions.size
                                val barWidth = if (barCount == 1) 136.dp else 41.dp
                                displayState.segmentFractions.forEach { frac ->
                                    Box(
                                        modifier = Modifier
                                            .width(barWidth)
                                            .height(3.dp)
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
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val formattedToday = remember(todayTotal) {
                            NumberFormat.getIntegerInstance(Locale.US).format(todayTotal)
                        }
                        Text(
                            text = when (language) {
                                AppLanguage.AMHARIC -> "ዛሬ $formattedToday"
                                AppLanguage.OROMIC -> "Har'a $formattedToday"
                                AppLanguage.ARABIC -> "$formattedToday اليوم"
                                AppLanguage.ENGLISH -> "$formattedToday today"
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

            // Quiet bottom Reset control aligned under the text column (opposite the bead strand),
            // plus a discreet tap-to-unmute pill ONLY when system media volume is literally 0.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = if (leftHanded) Arrangement.End else Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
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

                if (soundEnabled && mediaVolumeMuted) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E1B16))
                            .clickable {
                                audioEngine.raiseMediaVolumeToAudible()
                                mediaVolumeMuted = audioEngine.isMediaVolumeZero()
                                playMaterialClick(material)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("tasbih_unmute_volume_pill"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = material.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.AMHARIC -> "ድምፅ ጨምር"
                                AppLanguage.OROMIC -> "Sagalee dabali"
                                AppLanguage.ARABIC -> "ارفع الصوت"
                                AppLanguage.ENGLISH -> "Turn up volume"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = material.accentColor
                        )
                    }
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
            targetsByDhikr = targetsByDhikr,
            accentColor = material.accentColor,
            onSelect = { idx ->
                activeTapJob?.cancel()
                activeDragDir = 0
                selectedIndex = idx
                val nextItem = TasbihDhikrCatalog.byIndex(idx)
                val nextTarget = targetsByDhikr[nextItem.id] ?: nextItem.totalTarget
                val savedCount = (countsByDhikr[nextItem.id] ?: 0).let {
                    if (nextTarget > 0) it.coerceIn(0, nextTarget) else it.coerceAtLeast(0)
                }
                countsByDhikr[nextItem.id] = savedCount
                strandPos = TasbihStrandEngine.countingBeadsToSlot(savedCount, nextTarget)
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
            selectedTarget = effectiveTarget,
            soundEnabled = soundEnabled,
            voiceOverEnabled = voiceOverEnabled,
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
            onSelectTarget = { newTarget ->
                activeTapJob?.cancel()
                activeDragDir = 0
                targetsByDhikr[activeItem.id] = newTarget
                val clampedCount = (countsByDhikr[activeItem.id] ?: 0).let {
                    if (newTarget > 0) it.coerceIn(0, newTarget) else it.coerceAtLeast(0)
                }
                countsByDhikr[activeItem.id] = clampedCount
                strandPos = TasbihStrandEngine.countingBeadsToSlot(clampedCount, newTarget)
                persist()
            },
            onToggleSound = { enabled ->
                soundEnabled = enabled
                if (!enabled) voiceOverEngine.stop()
                persist()
                if (enabled) {
                    playMaterialClick(material)
                }
            },
            onToggleVoiceOver = { enabled ->
                voiceOverEnabled = enabled
                if (!enabled) {
                    voiceOverEngine.stop()
                } else if (soundEnabled) {
                    val active = TasbihDhikrCatalog.byIndex(selectedIndex)
                    val st = TasbihStrandEngine.displayState(
                        item = active,
                        rawCount = countsByDhikr[active.id] ?: 0,
                        language = language,
                        targetOverride = targetsByDhikr[active.id]
                    )
                    voiceOverEngine.playDhikr(
                        dhikrId = active.id,
                        phaseIndex = st.phaseIndex,
                        volume = 0.45f
                    )
                }
                persist()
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
                strandPos = 0
                showResetDialog = false
                voiceOverEngine.stop()
                persist()
                playResetRestoreSound()
                // Physical cascading drop settle + pendulum swing back onto the starting imame!
                triggerPendulumSway(intensity = 1.35f)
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
    canvasH: Float,
    tiltDeg: Float = 0f
) {
    if (topY < canvasH + ph && topY + ph > -ph) {
        val pivot = Offset(cx, topY + ph * 0.5f)
        if (abs(tiltDeg) > 0.05f) {
            rotate(degrees = tiltDeg, pivot = pivot) {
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
        } else {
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
}
