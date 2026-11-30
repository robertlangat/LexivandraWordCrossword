package com.mobitech.lexivandrawordcrossword.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class Sound { Tap, Found, Bonus, Wrong, Hint, Complete }

/**
 * Small, original synthesized chimes (no audio files needed). Each sound is a
 * few soft sine notes with a gentle decay, generated once and replayed from
 * static AudioTracks. Any audio failure is swallowed: sound is optional.
 */
class SoundPlayer {
    private val sampleRate = 22050
    private val tracks = HashMap<Sound, AudioTrack>()

    private fun notes(sound: Sound): List<Pair<Double, Double>> = when (sound) {
        // (frequency Hz, duration seconds)
        Sound.Tap -> listOf(880.0 to 0.05)
        Sound.Found -> listOf(659.25 to 0.09, 987.77 to 0.16)
        Sound.Bonus -> listOf(783.99 to 0.08, 987.77 to 0.08, 1318.5 to 0.16)
        Sound.Wrong -> listOf(246.94 to 0.12, 220.0 to 0.14)
        Sound.Hint -> listOf(587.33 to 0.08, 880.0 to 0.12)
        Sound.Complete -> listOf(523.25 to 0.1, 659.25 to 0.1, 783.99 to 0.1, 1046.5 to 0.3)
    }

    private fun synth(sound: Sound): ShortArray {
        val parts = notes(sound)
        val total = parts.sumOf { (it.second * sampleRate).toInt() }
        val out = ShortArray(total)
        var offset = 0
        for ((freq, dur) in parts) {
            val n = (dur * sampleRate).toInt()
            for (i in 0 until n) {
                val t = i.toDouble() / sampleRate
                val attack = (i / (sampleRate * 0.006)).coerceAtMost(1.0)
                val env = attack * exp(-t * 9.0)
                val v = (sin(2 * PI * freq * t) * 0.8 + sin(4 * PI * freq * t) * 0.15) * env
                out[offset + i] = (v * 0.35 * Short.MAX_VALUE).toInt().toShort()
            }
            offset += n
        }
        return out
    }

    private fun track(sound: Sound): AudioTrack? = tracks[sound] ?: runCatching {
        val data = synth(sound)
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(data.size * 2)
            .build()
        t.write(data, 0, data.size)
        tracks[sound] = t
        t
    }.getOrNull()

    @Synchronized
    fun play(sound: Sound) {
        runCatching {
            val t = track(sound) ?: return
            if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
            t.setPlaybackHeadPosition(0)
            t.play()
        }
    }

    @Synchronized
    fun release() {
        tracks.values.forEach { runCatching { it.release() } }
        tracks.clear()
    }
}
