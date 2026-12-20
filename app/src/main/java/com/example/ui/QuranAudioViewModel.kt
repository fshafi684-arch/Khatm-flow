package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.audio.OfflineAudioDownloadManager
import com.example.audio.OfflineAudioStorageSnapshot
import com.example.audio.QuranPlaybackService
import com.example.audio.QuranReciter
import com.example.audio.ReciterCatalog
import com.example.audio.ResolvedAudioSource
import com.example.domain.QuranSpotCheckCatalog
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioPlaybackUiState(
    val selectedReciterId: String = ReciterCatalog.DEFAULT_RECITER_ID,
    val activeSurahNumber: Int? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isPlayingOfflineFile: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatSurah: Boolean = false,
    val rangeStartSurah: Int = 1,
    val rangeEndSurah: Int = 1,
    val repeatSelectionCount: Int = 1, // 0 = infinite loop
    val repeatSurahCount: Int = 1,
    val errorMessage: String? = null
) {
    val activeReciter: QuranReciter
        get() = ReciterCatalog.findById(selectedReciterId)
}

class QuranAudioViewModel(
    private val appContext: Context,
    val downloadManager: OfflineAudioDownloadManager
) : ViewModel() {

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _playbackState = MutableStateFlow(AudioPlaybackUiState())
    val playbackState: StateFlow<AudioPlaybackUiState> = _playbackState.asStateFlow()

    val downloadState: StateFlow<OfflineAudioStorageSnapshot> = downloadManager.state

    private var pendingControllerAction: (() -> Unit)? = null
    private var currentTrackUrlFallbackAttempted = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _playbackState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val tag = mediaItem?.mediaId ?: return
            val parts = tag.split(":")
            val surah = parts.getOrNull(1)?.toIntOrNull()
            val isOffline = parts.getOrNull(2).let { it == "offline" || it == "bundled" }
            if (surah != null) {
                _playbackState.update {
                    it.copy(
                        activeSurahNumber = surah,
                        isPlayingOfflineFile = isOffline,
                        errorMessage = null
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            val controller = mediaController
            _playbackState.update {
                it.copy(
                    isBuffering = state == Player.STATE_BUFFERING,
                    durationMs = controller?.duration?.takeIf { d -> d > 0L } ?: it.durationMs,
                    errorMessage = if (state == Player.STATE_READY) null else it.errorMessage
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val current = _playbackState.value
            val surah = current.activeSurahNumber
            val reciter = current.activeReciter
            if (surah != null && !current.isPlayingOfflineFile && !currentTrackUrlFallbackAttempted) {
                val fallback = reciter.buildFallbackSurahUrl(surah)
                if (fallback != null) {
                    currentTrackUrlFallbackAttempted = true
                    loadAndPlayMediaItem(
                        uri = Uri.parse(fallback),
                        reciter = reciter,
                        surahNumber = surah,
                        isOffline = false
                    )
                    return
                }
            }
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = if (!isDeviceOnline(appContext)) {
                        "Offline — download this Surah first to listen without internet."
                    } else {
                        "Unable to play recitation right now. Try again or download offline."
                    }
                )
            }
        }
    }

    init {
        viewModelScope.launch {
            downloadManager.refreshIndex()
        }
        // Connect MediaController lazily on first playback to avoid starting QuranPlaybackService
        // (and Media3's Android Auto connection probe) when the user hasn't played audio.
        viewModelScope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null && _playbackState.value.activeSurahNumber != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
                    if (pos != _playbackState.value.positionMs || dur != _playbackState.value.durationMs) {
                        _playbackState.update { it.copy(positionMs = pos, durationMs = dur) }
                    }
                }
                delay(500L)
            }
        }
    }

    private fun connectController() {
        if (controllerFuture != null) return
        val token = SessionToken(appContext, ComponentName(appContext, QuranPlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    controller.repeatMode = if (_playbackState.value.repeatSurah) {
                        Player.REPEAT_MODE_ONE
                    } else {
                        Player.REPEAT_MODE_OFF
                    }
                    controller.setPlaybackSpeed(_playbackState.value.playbackSpeed)
                    val action = pendingControllerAction
                    pendingControllerAction = null
                    action?.invoke()
                }.onFailure {
                    controllerFuture = null
                    pendingControllerAction = null
                    _playbackState.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Unable to connect audio service. Please try again."
                        )
                    }
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    fun syncSelectedReciter(reciterId: String) {
        val safeId = ReciterCatalog.findById(reciterId).id
        if (_playbackState.value.selectedReciterId != safeId) {
            _playbackState.update { it.copy(selectedReciterId = safeId) }
        }
    }

    fun selectReciter(reciterId: String, autoSwitchIfPlaying: Boolean = true) {
        val reciter = ReciterCatalog.findById(reciterId)
        val currentSurah = _playbackState.value.activeSurahNumber
        val wasPlaying = _playbackState.value.isPlaying
        _playbackState.update { it.copy(selectedReciterId = reciter.id, errorMessage = null) }
        if (autoSwitchIfPlaying && currentSurah != null && wasPlaying) {
            playSurah(currentSurah, reciterIdOverride = reciter.id)
        }
    }

    fun playOrPauseSurah(surahNumber: Int) {
        val current = _playbackState.value
        val controller = mediaController
        if (current.activeSurahNumber == surahNumber && controller != null && controller.mediaItemCount > 0) {
            if (controller.isPlaying) {
                controller.pause()
            } else {
                controller.play()
            }
        } else {
            playSurah(surahNumber)
        }
    }

    fun playSurah(surahNumber: Int, reciterIdOverride: String? = null) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val reciter = ReciterCatalog.findById(reciterIdOverride ?: _playbackState.value.selectedReciterId)
        val localFile = downloadManager.getDownloadedFileIfReady(reciter.id, safeSurah)
        val resolved = ReciterCatalog.resolveAudioSource(reciter, safeSurah, localFile?.absolutePath)

        if (resolved is ResolvedAudioSource.OnlineStream && !isDeviceOnline(appContext)) {
            _playbackState.update {
                it.copy(
                    selectedReciterId = reciter.id,
                    activeSurahNumber = safeSurah,
                    isPlaying = false,
                    isBuffering = false,
                    isPlayingOfflineFile = false,
                    errorMessage = "Offline — download Surah $safeSurah for ${reciter.shortName} when online."
                )
            }
            return
        }

        if (mediaController == null) {
            pendingControllerAction = { playSurah(safeSurah, reciterIdOverride = reciter.id) }
            _playbackState.update {
                it.copy(
                    selectedReciterId = reciter.id,
                    activeSurahNumber = safeSurah,
                    isBuffering = true,
                    errorMessage = null
                )
            }
            connectController()
            return
        }

        currentTrackUrlFallbackAttempted = false
        val uri: Uri
        val isOffline: Boolean
        val offlineFlag: String
        when (resolved) {
            is ResolvedAudioSource.LocalDownload -> {
                uri = Uri.fromFile(java.io.File(resolved.absolutePath))
                isOffline = true
                offlineFlag = "offline"
            }
            is ResolvedAudioSource.BundledAsset -> {
                uri = Uri.parse(resolved.assetUri)
                isOffline = true
                offlineFlag = "bundled"
            }
            is ResolvedAudioSource.OnlineStream -> {
                uri = Uri.parse(resolved.url)
                isOffline = false
                offlineFlag = "online"
            }
        }
        loadAndPlayMediaItem(
            uri = uri,
            reciter = reciter,
            surahNumber = safeSurah,
            isOffline = isOffline,
            offlineFlag = offlineFlag
        )
    }

    fun updateAudioRange(
        startSurah: Int,
        endSurah: Int,
        repeatSelectionCount: Int,
        repeatSurahCount: Int
    ) {
        val safeStart = startSurah.coerceIn(1, 114)
        val safeEnd = endSurah.coerceIn(safeStart, 114)
        val safeSel = if (repeatSelectionCount == 0) 0 else repeatSelectionCount.coerceIn(1, 10)
        val safeSurah = repeatSurahCount.coerceIn(1, 10)
        _playbackState.update {
            it.copy(
                rangeStartSurah = safeStart,
                rangeEndSurah = safeEnd,
                repeatSelectionCount = safeSel,
                repeatSurahCount = safeSurah
            )
        }
    }

    fun playSurahRange(
        startSurah: Int,
        endSurah: Int,
        repeatSelectionCount: Int,
        repeatSurahCount: Int,
        reciterIdOverride: String? = null
    ) {
        val safeStart = startSurah.coerceIn(1, 114)
        val safeEnd = endSurah.coerceIn(safeStart, 114)
        val safeSel = if (repeatSelectionCount == 0) 0 else repeatSelectionCount.coerceIn(1, 10)
        val safeSurahRep = repeatSurahCount.coerceIn(1, 10)
        val reciter = ReciterCatalog.findById(reciterIdOverride ?: _playbackState.value.selectedReciterId)

        updateAudioRange(safeStart, safeEnd, safeSel, safeSurahRep)

        val online = isDeviceOnline(appContext)
        val expandedQueue = buildSurahRangeQueue(
            startSurah = safeStart,
            endSurah = safeEnd,
            repeatSurahCount = safeSurahRep,
            repeatSelectionCount = if (safeSel == 0) 1 else safeSel
        )

        val mediaItems = expandedQueue.mapNotNull { surahNum ->
            val localFile = downloadManager.getDownloadedFileIfReady(reciter.id, surahNum)
            val resolved = ReciterCatalog.resolveAudioSource(reciter, surahNum, localFile?.absolutePath)
            if (resolved is ResolvedAudioSource.OnlineStream && !online) {
                null
            } else {
                val uri: Uri
                val offlineFlag: String
                val albumLabel: String
                when (resolved) {
                    is ResolvedAudioSource.LocalDownload -> {
                        uri = Uri.fromFile(java.io.File(resolved.absolutePath))
                        offlineFlag = "offline"
                        albumLabel = "Offline Quran Audio"
                    }
                    is ResolvedAudioSource.BundledAsset -> {
                        uri = Uri.parse(resolved.assetUri)
                        offlineFlag = "bundled"
                        albumLabel = "Built-in Offline Quran Audio"
                    }
                    is ResolvedAudioSource.OnlineStream -> {
                        uri = Uri.parse(resolved.url)
                        offlineFlag = "online"
                        albumLabel = "KhatmFlow Audio"
                    }
                }
                val surahInfo = QuranSpotCheckCatalog.surahs.firstOrNull { it.number == surahNum }
                val title = surahInfo?.let { "${it.number}. ${it.englishName}" } ?: "Surah $surahNum"
                MediaItem.Builder()
                    .setMediaId("${reciter.id}:$surahNum:$offlineFlag")
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(title)
                            .setArtist(reciter.displayName)
                            .setAlbumTitle(albumLabel)
                            .build()
                    )
                    .build()
            }
        }

        if (mediaItems.isEmpty()) {
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Offline — download Surahs $safeStart–$safeEnd for ${reciter.shortName} first."
                )
            }
            return
        }

        val controller = mediaController
        if (controller == null) {
            pendingControllerAction = {
                playSurahRange(safeStart, safeEnd, safeSel, safeSurahRep, reciterIdOverride = reciter.id)
            }
            _playbackState.update {
                it.copy(
                    selectedReciterId = reciter.id,
                    activeSurahNumber = safeStart,
                    isBuffering = true,
                    errorMessage = null
                )
            }
            connectController()
            return
        }

        val firstSurah = mediaItems.first().mediaId.split(":").getOrNull(1)?.toIntOrNull() ?: safeStart
        val firstOffline = mediaItems.first().mediaId.let { it.endsWith(":offline") || it.endsWith(":bundled") }
        currentTrackUrlFallbackAttempted = false
        controller.repeatMode = if (safeSel == 0) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        controller.setMediaItems(mediaItems, /* resetPosition = */ true)
        controller.prepare()
        controller.play()

        _playbackState.update {
            it.copy(
                selectedReciterId = reciter.id,
                activeSurahNumber = firstSurah,
                isPlayingOfflineFile = firstOffline,
                isBuffering = !firstOffline,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }
    }

    private fun loadAndPlayMediaItem(
        uri: Uri,
        reciter: QuranReciter,
        surahNumber: Int,
        isOffline: Boolean,
        offlineFlag: String = if (isOffline) "offline" else "online"
    ) {
        val controller = mediaController ?: return
        val surahInfo = QuranSpotCheckCatalog.surahs.firstOrNull { it.number == surahNumber }
        val title = surahInfo?.let { "${it.number}. ${it.englishName}" } ?: "Surah $surahNumber"

        val mediaItem = MediaItem.Builder()
            .setMediaId("${reciter.id}:$surahNumber:$offlineFlag")
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(reciter.displayName)
                    .setAlbumTitle(
                        when (offlineFlag) {
                            "bundled" -> "Built-in Offline Quran Audio"
                            "offline" -> "Offline Quran Audio"
                            else -> "KhatmFlow Audio"
                        }
                    )
                    .build()
            )
            .build()

        _playbackState.update {
            it.copy(
                selectedReciterId = reciter.id,
                activeSurahNumber = surahNumber,
                isPlayingOfflineFile = isOffline,
                isBuffering = !isOffline,
                positionMs = 0L,
                durationMs = 0L,
                errorMessage = null
            )
        }
        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()
    }

    fun seekTo(positionMs: Long) {
        mediaController?.seekTo(positionMs.coerceAtLeast(0L))
        _playbackState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipBy(deltaMs: Long) {
        val controller = mediaController ?: return
        val target = (controller.currentPosition + deltaMs).coerceAtLeast(0L)
        val clamped = if (controller.duration > 0L) target.coerceAtMost(controller.duration) else target
        controller.seekTo(clamped)
        _playbackState.update { it.copy(positionMs = clamped) }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        val currentIdx = speeds.indexOfFirst { kotlin.math.abs(it - _playbackState.value.playbackSpeed) < 0.01f }
        val next = speeds[(currentIdx + 1) % speeds.size]
        mediaController?.setPlaybackSpeed(next)
        _playbackState.update { it.copy(playbackSpeed = next) }
    }

    fun toggleRepeat() {
        val next = !_playbackState.value.repeatSurah
        mediaController?.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        _playbackState.update { it.copy(repeatSurah = next) }
    }

    fun stopPlayback() {
        pendingControllerAction = null
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _playbackState.update {
            it.copy(
                activeSurahNumber = null,
                isPlaying = false,
                isBuffering = false,
                positionMs = 0L,
                durationMs = 0L
            )
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
        downloadManager.clearError()
    }

    fun downloadSurah(
        reciterId: String,
        surahNumber: Int,
        onComplete: (String) -> Unit
    ) {
        val reciter = ReciterCatalog.findById(reciterId)
        if (reciter.isBundledOffline(surahNumber)) {
            onComplete("Surah $surahNumber (${reciter.shortName}) is already built in offline")
            return
        }
        if (!isDeviceOnline(appContext)) {
            onComplete("Connect to the internet to download Surah $surahNumber.")
            return
        }
        viewModelScope.launch {
            downloadManager.downloadSurahs(reciterId, listOf(surahNumber)) { ok, fail ->
                val msg = when {
                    fail > 0 -> "Failed to download Surah $surahNumber."
                    ok > 0 -> "Saved Surah $surahNumber (${reciter.shortName}) offline"
                    else -> "Surah $surahNumber already downloaded offline"
                }
                onComplete(msg)
            }
        }
    }

    fun downloadSurahsBatch(
        reciterId: String,
        surahNumbers: List<Int>,
        label: String,
        onComplete: (String) -> Unit
    ) {
        val reciter = ReciterCatalog.findById(reciterId)
        val targets = OfflineAudioDownloadManager.filterDownloadTargets(
            reciter = reciter,
            requestedSurahs = surahNumbers,
            alreadyDownloaded = downloadState.value.downloadedSurahs(reciter.id)
        )
        if (targets.isEmpty()) {
            onComplete("$label is already available offline")
            return
        }
        if (!isDeviceOnline(appContext)) {
            onComplete("Connect to the internet to download $label.")
            return
        }
        viewModelScope.launch {
            downloadManager.downloadSurahs(reciterId, targets) { ok, fail ->
                val msg = when {
                    fail > 0 && ok == 0 -> "Could not download $label."
                    fail > 0 -> "Downloaded $ok for $label ($fail failed)."
                    ok > 0 -> "Saved $label offline ($ok Surah${if (ok == 1) "" else "s"})"
                    else -> "$label is already saved offline"
                }
                onComplete(msg)
            }
        }
    }

    fun deleteSurah(reciterId: String, surahNumber: Int, onDone: (String) -> Unit) {
        val reciter = ReciterCatalog.findById(reciterId)
        if (reciter.isBundledOffline(surahNumber) && !downloadState.value.isDownloaded(reciterId, surahNumber)) {
            onDone("Built-in offline audio cannot be removed")
            return
        }
        viewModelScope.launch {
            downloadManager.deleteSurah(reciterId, surahNumber)
            onDone("Removed Surah $surahNumber offline audio")
        }
    }

    fun deleteSurahs(reciterId: String, surahNumbers: List<Int>, label: String, onDone: (String) -> Unit) {
        val removable = surahNumbers.filter { downloadState.value.isDownloaded(reciterId, it) }
        if (removable.isEmpty()) {
            onDone("Built-in offline audio cannot be removed")
            return
        }
        viewModelScope.launch {
            downloadManager.deleteSurahs(reciterId, removable)
            onDone("Removed $label offline downloads")
        }
    }

    fun deleteAllForReciter(reciterId: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val reciterName = ReciterCatalog.findById(reciterId).shortName
            downloadManager.deleteAllForReciter(reciterId)
            onDone("Cleared downloaded offline audio for $reciterName")
        }
    }

    override fun onCleared() {
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        controllerFuture = null
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = context.applicationContext
            return QuranAudioViewModel(
                appContext = app,
                downloadManager = OfflineAudioDownloadManager(app)
            ) as T
        }
    }

    companion object {
        /**
         * Expands a Surah range into an ordered queue honoring per-Surah repeat and selection repeat counts.
         * Capped at 120 items per queue so Media3 stays snappy even for wide ranges.
         */
        fun buildSurahRangeQueue(
            startSurah: Int,
            endSurah: Int,
            repeatSurahCount: Int,
            repeatSelectionCount: Int
        ): List<Int> {
            val safeStart = startSurah.coerceIn(1, 114)
            val safeEnd = endSurah.coerceIn(safeStart, 114)
            val perSurah = repeatSurahCount.coerceIn(1, 10)
            val selReps = repeatSelectionCount.coerceIn(1, 10)
            val out = mutableListOf<Int>()
            repeat(selReps) {
                for (s in safeStart..safeEnd) {
                    repeat(perSurah) {
                        if (out.size < 120) out.add(s)
                    }
                }
            }
            return out
        }
    }
}
