package com.example.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.R

/**
 * Pure lookup table mapping every Tasbih dhikr phrase (and each After-Prayer stage)
 * to its bundled real human male Arabic studio recording in `res/raw/`.
 * Source: Hisn al-Muslim Arabic audio collection (Internet Archive: peacefulmankind_Hisnul_Muslim).
 */
internal object TasbihVoiceOverCatalog {

    val allDhikrRawResources: List<Int> = listOf(
        R.raw.dhikr_subhanallah,
        R.raw.dhikr_alhamdulillah,
        R.raw.dhikr_allahu_akbar,
        R.raw.dhikr_la_ilaha_illallah,
        R.raw.dhikr_astaghfirullah,
        R.raw.dhikr_salawat,
        R.raw.dhikr_subhanallahi_wa_bihamdihi,
        R.raw.dhikr_la_hawla,
        R.raw.dhikr_hasbunallah
    )

    fun rawResFor(dhikrId: String, phaseIndex: Int = 0): Int? = when (dhikrId) {
        "after_prayer" -> when (phaseIndex.coerceIn(0, 2)) {
            0 -> R.raw.dhikr_subhanallah
            1 -> R.raw.dhikr_alhamdulillah
            else -> R.raw.dhikr_allahu_akbar
        }
        "subhanallah" -> R.raw.dhikr_subhanallah
        "alhamdulillah" -> R.raw.dhikr_alhamdulillah
        "allahu_akbar" -> R.raw.dhikr_allahu_akbar
        "la_ilaha_illallah" -> R.raw.dhikr_la_ilaha_illallah
        "astaghfirullah" -> R.raw.dhikr_astaghfirullah
        "salawat" -> R.raw.dhikr_salawat
        "subhanallahi_wa_bihamdihi" -> R.raw.dhikr_subhanallahi_wa_bihamdihi
        "la_hawla" -> R.raw.dhikr_la_hawla
        "hasbunallah" -> R.raw.dhikr_hasbunallah
        "free_count" -> null
        else -> null
    }
}

/**
 * Plays real, bundled offline human male Arabic dhikr recordings softly as each bead advances.
 * Never uses TextToSpeech or synthetic/AI voices.
 */
internal class TasbihVoiceOverEngine(context: Context) {

    private val appContext = context.applicationContext
    private val lock = Any()
    private var activePlayer: MediaPlayer? = null
    @Volatile
    private var released = false

    private val speechAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /**
     * Plays the recorded male voice clip for the active dhikr phrase at a calm, soft volume.
     * Immediately stops any previous clip so rapid counting stays clean and never overlaps.
     */
    fun playDhikr(
        dhikrId: String,
        phaseIndex: Int = 0,
        volume: Float = 0.45f
    ) {
        if (released) return
        val resId = TasbihVoiceOverCatalog.rawResFor(dhikrId, phaseIndex) ?: return
        val clampedVol = volume.coerceIn(0.08f, 0.85f)

        synchronized(lock) {
            if (released) return
            releaseActiveLocked()

            runCatching {
                val player = MediaPlayer()
                var ownershipTransferred = false
                try {
                    player.setAudioAttributes(speechAttributes)
                    appContext.resources.openRawResourceFd(resId).use { afd ->
                        player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    player.setVolume(clampedVol, clampedVol)
                    player.setOnCompletionListener { mp ->
                        synchronized(lock) {
                            if (activePlayer === mp) {
                                activePlayer = null
                            }
                        }
                        runCatching { mp.release() }
                    }
                    player.setOnErrorListener { mp, what, extra ->
                        Log.w("TasbihVoiceOver", "MediaPlayer error what=$what extra=$extra")
                        synchronized(lock) {
                            if (activePlayer === mp) {
                                activePlayer = null
                            }
                        }
                        runCatching { mp.release() }
                        true
                    }
                    player.prepare()
                    player.start()
                    activePlayer = player
                    ownershipTransferred = true
                } finally {
                    if (!ownershipTransferred) {
                        runCatching { player.release() }
                    }
                }
            }.onFailure {
                Log.w("TasbihVoiceOver", "Failed to play dhikr audio resId=$resId", it)
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            releaseActiveLocked()
        }
    }

    fun release() {
        released = true
        synchronized(lock) {
            releaseActiveLocked()
        }
    }

    private fun releaseActiveLocked() {
        val player = activePlayer ?: return
        activePlayer = null
        runCatching {
            if (player.isPlaying) {
                player.stop()
            }
        }
        runCatching { player.release() }
    }
}
