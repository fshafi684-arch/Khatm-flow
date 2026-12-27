package com.example.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections

private data class PcmClip(
    val sampleRate: Int,
    val channelCount: Int,
    val pcmBytes: ByteArray
)

/**
 * Reliable, zero-latency audio engine for real Tasbih bead clicks (48 kHz stereo PCM).
 *
 * Uses AudioTrack(MODE_STATIC) routed directly to USAGE_MEDIA / STREAM_MUSIC so clicks never
 * depend on muted "Touch/System" settings or drop ultra-short transients on Android fast-track
 * mixers, with a properly ordered MediaPlayer fallback (setAudioAttributes BEFORE prepare()).
 */
internal class TasbihAudioEngine(
    private val context: Context,
    scope: CoroutineScope
) {
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private val pcmCache = Collections.synchronizedMap(mutableMapOf<Int, PcmClip>())
    private val activeTracks = Collections.synchronizedList(mutableListOf<AudioTrack>())
    private val activePlayers = Collections.synchronizedList(mutableListOf<MediaPlayer>())

    @Volatile
    private var released = false

    init {
        val allResIds = buildSet {
            TasbihMaterial.entries.forEach { mat ->
                addAll(mat.clickSoundVariations)
                add(mat.dividerSoundRes)
                add(mat.reverseSoundRes)
            }
            add(com.example.R.raw.tasbih_imame_complete)
            add(com.example.R.raw.tasbih_reset_restore)
        }
        scope.launch(Dispatchers.IO) {
            allResIds.forEach { resId ->
                if (released) return@forEach
                loadWavClip(resId)?.let { pcmCache[resId] = it }
            }
        }
    }

    fun isMediaVolumeZero(): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am != null && am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
        }.getOrDefault(false)
    }

    fun raiseMediaVolumeToAudible() {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (maxVol * 0.55f).toInt().coerceAtLeast(1)
            am.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                target,
                AudioManager.FLAG_SHOW_UI
            )
        }
    }

    fun play(resId: Int, volume: Float = 1.0f, rate: Float = 1.0f) {
        if (released || resId == 0) return
        val clampedVol = volume.coerceIn(0f, 1f)
        val clampedRate = rate.coerceIn(0.80f, 1.20f)

        val clip = pcmCache[resId] ?: loadWavClip(resId)?.also { pcmCache[resId] = it }
        if (clip != null && playWithAudioTrack(clip, clampedVol, clampedRate)) {
            return
        }
        playWithMediaPlayer(resId, clampedVol)
    }

    private fun playWithAudioTrack(clip: PcmClip, volume: Float, rate: Float): Boolean {
        return runCatching {
            val channelMask = if (clip.channelCount == 1) {
                AudioFormat.CHANNEL_OUT_MONO
            } else {
                AudioFormat.CHANNEL_OUT_STEREO
            }
            val effectiveSampleRate = (clip.sampleRate * rate).toInt().coerceIn(8000, 96000)
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(effectiveSampleRate)
                .setChannelMask(channelMask)
                .build()

            pruneTracks(maxActive = 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(clip.pcmBytes.size.coerceAtLeast(4096))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setPerformanceMode(AudioTrack.PERFORMANCE_MODE_NONE)
                    }
                }
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return@runCatching false
            }

            val written = track.write(clip.pcmBytes, 0, clip.pcmBytes.size)
            if (written <= 0) {
                track.release()
                return@runCatching false
            }
            track.setVolume(volume)
            activeTracks.add(track)
            track.play()
            true
        }.onFailure {
            Log.w("TasbihAudio", "AudioTrack playback failed", it)
        }.getOrDefault(false)
    }

    private fun pruneTracks(maxActive: Int) {
        synchronized(activeTracks) {
            // Release any tracks that finished playing
            val iterator = activeTracks.iterator()
            while (iterator.hasNext()) {
                val t = iterator.next()
                val done = runCatching {
                    t.playState != AudioTrack.PLAYSTATE_PLAYING
                }.getOrDefault(true)
                if (done) {
                    runCatching { t.release() }
                    iterator.remove()
                }
            }
            // Enforce hard ceiling so we never hit AudioFlinger binder limits
            while (activeTracks.size >= maxActive) {
                val oldest = activeTracks.removeAt(0)
                runCatching {
                    oldest.stop()
                    oldest.release()
                }
            }
        }
    }

    private fun playWithMediaPlayer(resId: Int, volume: Float) {
        runCatching {
            val afd = context.resources.openRawResourceFd(resId) ?: return
            val mp = MediaPlayer()
            afd.use {
                mp.setAudioAttributes(audioAttributes)
                mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                mp.setVolume(volume, volume)
                mp.setOnCompletionListener { player ->
                    activePlayers.remove(player)
                    runCatching { player.release() }
                }
                mp.setOnErrorListener { player, what, extra ->
                    Log.w("TasbihAudio", "MediaPlayer error what=$what extra=$extra")
                    activePlayers.remove(player)
                    runCatching { player.release() }
                    true
                }
                mp.prepare()
            }
            activePlayers.add(mp)
            mp.start()
        }.onFailure {
            Log.w("TasbihAudio", "MediaPlayer fallback failed for resId=$resId", it)
        }
    }

    private fun loadWavClip(resId: Int): PcmClip? {
        return runCatching {
            val rawBytes = context.resources.openRawResource(resId).use { input ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                while (true) {
                    val read = input.read(chunk)
                    if (read <= 0) break
                    buffer.write(chunk, 0, read)
                }
                buffer.toByteArray()
            }
            parseWavPcm(rawBytes)
        }.onFailure {
            Log.w("TasbihAudio", "Failed to read WAV resId=$resId", it)
        }.getOrNull()
    }

    private fun parseWavPcm(bytes: ByteArray): PcmClip? {
        if (bytes.size < 44) return null
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
            bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte()
        ) return null

        var offset = 12
        var sampleRate = 48000
        var channels = 2
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(offset + 4)
            offset += 8
            if (chunkSize < 0 || offset + chunkSize > bytes.size) break
            when (id) {
                "fmt " -> if (chunkSize >= 16) {
                    channels = bb.getShort(offset + 2).toInt().coerceIn(1, 2)
                    sampleRate = bb.getInt(offset + 4).coerceIn(8000, 96000)
                }
                "data" -> {
                    val pcm = bytes.copyOfRange(offset, offset + chunkSize)
                    return PcmClip(sampleRate, channels, pcm)
                }
            }
            offset += chunkSize + (chunkSize and 1)
        }
        return null
    }

    fun release() {
        released = true
        synchronized(activeTracks) {
            activeTracks.forEach { t ->
                runCatching {
                    t.stop()
                    t.release()
                }
            }
            activeTracks.clear()
        }
        synchronized(activePlayers) {
            activePlayers.forEach { p ->
                runCatching { p.release() }
            }
            activePlayers.clear()
        }
        pcmCache.clear()
    }
}
