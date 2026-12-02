package com.example.data.local

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SecurityUtils {
    private const val SALT = "SchoolSphere::v1::Salt"

    fun hashPassword(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$SALT:$raw".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(raw: String, expectedHash: String): Boolean {
        return hashPassword(raw) == expectedHash
    }
}

object DateUtils {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    private val shortFormat = SimpleDateFormat("dd MMM", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun todayDisplay(): String = displayFormat.format(Date())

    fun daysAgoIso(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return isoFormat.format(cal.time)
    }

    fun daysFromNowIso(daysAhead: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        return isoFormat.format(cal.time)
    }

    fun formatTimestamp(millis: Long): String {
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(millis))
    }

    fun shortDate(iso: String): String {
        return try {
            val d = isoFormat.parse(iso)
            if (d != null) shortFormat.format(d) else iso
        } catch (_: Exception) {
            iso
        }
    }
}

object SoftSoundPlayer {
    private const val SAMPLE_RATE = 22050

    // Crisp, pleasant 32ms tactile woodblock/bubble tap
    private val clickPcm: ShortArray by lazy {
        val samples = (SAMPLE_RATE * 0.032).toInt()
        ShortArray(samples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 660.0 + 260.0 * exp(-t * 90.0)
            val env = sin((i.toDouble() / samples) * PI) * exp(-t * 58.0)
            val wave = sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)
            (wave * env * 9500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    // Soft warm two-note ascending chime for completed actions
    private val successPcm: ShortArray by lazy {
        val samples = (SAMPLE_RATE * 0.16).toInt()
        val split = samples / 2
        ShortArray(samples) { i ->
            val isSecond = i >= split
            val localI = if (isSecond) i - split else i
            val localLen = if (isSecond) samples - split else split
            val t = localI.toDouble() / SAMPLE_RATE
            val freq = if (isSecond) 880.0 else 659.25 // E5 -> A5 gentle chime
            val env = sin((localI.toDouble() / localLen) * PI) * exp(-t * 14.0)
            val wave = sin(2.0 * PI * freq * t) + 0.18 * sin(2.0 * PI * freq * 2.0 * t)
            (wave * env * 8500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    @Volatile
    private var lastClickAt: Long = 0L

    fun playClick(enabled: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastClickAt < 55L) return
        lastClickAt = now
        playPcmAsync(clickPcm)
    }

    fun playSuccess(enabled: Boolean) {
        if (!enabled) return
        lastClickAt = System.currentTimeMillis()
        playPcmAsync(successPcm)
    }

    private fun playPcmAsync(pcm: ShortArray) {
        thread(isDaemon = true, name = "SchoolSphereAudio") {
            var track: AudioTrack? = null
            try {
                val byteCount = pcm.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 40L
                Thread.sleep(durationMs)
            } catch (_: Exception) {
                // Gracefully ignore if device audio sink is unavailable
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}
