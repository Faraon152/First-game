package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEvent {
    SLASH,
    BOLT,
    HIT,
    CRIT,
    KILL,
    ORB,
    POWER_UP,
    PLACE_SENTRY,
    UPGRADE_SENTRY,
    RECLAIM,
    SENTRY_FROST,
    SENTRY_BALLISTA,
    SENTRY_LIGHTNING,
    SENTRY_VOID,
    SENTRY_MORTAR,
    EXPLOSION,
    DASH,
    CHRONO_ON,
    CHRONO_OFF,
    NOVA,
    BOSS_SPAWN,
    BOSS_SPLIT,
    WAVE_START,
    VICTORY,
    DEFEAT,
    UI_CLICK,
    SKILL_UPGRADE
}

/**
 * Lightweight procedural PCM synthesizer with randomized pitch/timbre variations
 * so repetitive actions (shots, hits, orb pickups, clicks) feel organic and alive.
 */
object GameSoundEngine {
    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile
    var soundEnabled: Boolean = true

    private val lastPlayedMs = mutableMapOf<SoundEvent, Long>()

    fun play(event: SoundEvent) {
        if (!soundEnabled) return
        val now = System.currentTimeMillis()
        val minGapMs = when (event) {
            SoundEvent.HIT, SoundEvent.BOLT -> 45L
            SoundEvent.ORB, SoundEvent.SLASH -> 50L
            SoundEvent.SENTRY_FROST, SoundEvent.SENTRY_BALLISTA, SoundEvent.SENTRY_LIGHTNING -> 65L
            SoundEvent.KILL -> 55L
            else -> 20L
        }
        synchronized(lastPlayedMs) {
            val prev = lastPlayedMs[event] ?: 0L
            if (now - prev < minGapMs) return
            lastPlayedMs[event] = now
        }

        executor.execute {
            runCatching {
                val samples = synthesize(event)
                playPcm(samples)
            }
        }
    }

    private fun pitchJitter(minFactor: Float = 0.87f, maxFactor: Float = 1.15f): Float =
        minFactor + Random.nextFloat() * (maxFactor - minFactor)

    private fun synthesize(event: SoundEvent): ShortArray {
        val pitch = when (event) {
            SoundEvent.VICTORY, SoundEvent.DEFEAT, SoundEvent.BOSS_SPAWN, SoundEvent.WAVE_START -> 1.0f
            SoundEvent.ORB -> pitchJitter(0.84f, 1.24f)
            else -> pitchJitter(0.86f, 1.16f)
        }
        return when (event) {
            SoundEvent.SLASH -> sweepWithNoise(durMs = 110, startHz = 560f * pitch, endHz = 170f * pitch, noiseMix = 0.45f, gain = 0.34f)
            SoundEvent.BOLT -> sweepTone(durMs = 85, startHz = 780f * pitch, endHz = 420f * pitch, gain = 0.25f)
            SoundEvent.HIT -> sweepTone(durMs = 70, startHz = 210f * pitch, endHz = 85f * pitch, gain = 0.30f)
            SoundEvent.CRIT -> chordArpeggio(listOf(880f * pitch, 1320f * pitch), stepMs = 35, gain = 0.32f)
            SoundEvent.KILL -> sweepWithNoise(durMs = 140, startHz = 360f * pitch, endHz = 690f * pitch, noiseMix = 0.25f, gain = 0.30f)
            SoundEvent.ORB -> sweepTone(durMs = 95, startHz = 820f * pitch, endHz = 1280f * pitch, gain = 0.22f)
            SoundEvent.POWER_UP -> chordArpeggio(listOf(523f, 659f, 784f, 1046f), stepMs = 55, gain = 0.34f)
            SoundEvent.PLACE_SENTRY -> chordArpeggio(listOf(180f * pitch, 310f * pitch), stepMs = 45, gain = 0.36f)
            SoundEvent.UPGRADE_SENTRY -> chordArpeggio(listOf(440f * pitch, 554f * pitch, 659f * pitch), stepMs = 50, gain = 0.34f)
            SoundEvent.RECLAIM -> sweepTone(durMs = 120, startHz = 520f * pitch, endHz = 240f * pitch, gain = 0.28f)
            SoundEvent.SENTRY_FROST -> sweepTone(durMs = 85, startHz = 1180f * pitch, endHz = 880f * pitch, gain = 0.20f)
            SoundEvent.SENTRY_BALLISTA -> sweepWithNoise(durMs = 95, startHz = 440f * pitch, endHz = 160f * pitch, noiseMix = 0.35f, gain = 0.24f)
            SoundEvent.SENTRY_LIGHTNING -> sweepWithNoise(durMs = 125, startHz = 1420f * pitch, endHz = 620f * pitch, noiseMix = 0.55f, gain = 0.24f)
            SoundEvent.SENTRY_VOID -> sweepTone(durMs = 140, startHz = 220f * pitch, endHz = 90f * pitch, gain = 0.28f)
            SoundEvent.SENTRY_MORTAR -> sweepWithNoise(durMs = 150, startHz = 175f * pitch, endHz = 60f * pitch, noiseMix = 0.45f, gain = 0.36f)
            SoundEvent.EXPLOSION -> sweepWithNoise(durMs = 240, startHz = 160f * pitch, endHz = 42f * pitch, noiseMix = 0.72f, gain = 0.44f)
            SoundEvent.DASH -> sweepWithNoise(durMs = 130, startHz = 320f * pitch, endHz = 980f * pitch, noiseMix = 0.40f, gain = 0.30f)
            SoundEvent.CHRONO_ON -> sweepTone(durMs = 260, startHz = 680f * pitch, endHz = 140f * pitch, gain = 0.38f)
            SoundEvent.CHRONO_OFF -> sweepTone(durMs = 190, startHz = 210f * pitch, endHz = 660f * pitch, gain = 0.32f)
            SoundEvent.NOVA -> chordArpeggio(listOf(140f, 340f, 680f, 1020f), stepMs = 45, gain = 0.42f)
            SoundEvent.BOSS_SPAWN -> chordArpeggio(listOf(110f, 104f, 147f), stepMs = 140, gain = 0.46f)
            SoundEvent.BOSS_SPLIT -> sweepWithNoise(durMs = 280, startHz = 460f, endHz = 115f, noiseMix = 0.50f, gain = 0.42f)
            SoundEvent.WAVE_START -> chordArpeggio(listOf(220f, 330f), stepMs = 90, gain = 0.34f)
            SoundEvent.VICTORY -> chordArpeggio(listOf(392f, 493.88f, 587.33f, 783.99f), stepMs = 95, gain = 0.40f)
            SoundEvent.DEFEAT -> chordArpeggio(listOf(330f, 293.66f, 220f, 164.81f), stepMs = 130, gain = 0.38f)
            SoundEvent.UI_CLICK -> sweepTone(durMs = 42, startHz = 620f * pitch, endHz = 430f * pitch, gain = 0.18f)
            SoundEvent.SKILL_UPGRADE -> chordArpeggio(listOf(494f * pitch, 740f * pitch), stepMs = 55, gain = 0.32f)
        }
    }

    private fun sweepTone(durMs: Int, startHz: Float, endHz: Float, gain: Float): ShortArray {
        val count = (SAMPLE_RATE * durMs / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val hz = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * hz / SAMPLE_RATE
            val env = (1f - t) * exp(-2.2f * t)
            val sample = (sin(phase) * env * gain).coerceIn(-0.98, 0.98)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun sweepWithNoise(
        durMs: Int,
        startHz: Float,
        endHz: Float,
        noiseMix: Float,
        gain: Float
    ): ShortArray {
        val count = (SAMPLE_RATE * durMs / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val hz = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * hz / SAMPLE_RATE
            val env = (1f - t) * exp(-2.0f * t)
            val tone = sin(phase)
            val noise = (Random.nextFloat() * 2f - 1f)
            val mixed = (tone * (1f - noiseMix) + noise * noiseMix) * env * gain
            out[i] = (mixed.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun chordArpeggio(freqs: List<Float>, stepMs: Int, gain: Float): ShortArray {
        val stepSamples = (SAMPLE_RATE * stepMs / 1000).coerceAtLeast(1)
        val noteDurSamples = (SAMPLE_RATE * (stepMs * 2.2f).toInt() / 1000).coerceAtLeast(stepSamples)
        val total = stepSamples * (freqs.size - 1) + noteDurSamples
        val mix = FloatArray(total)
        freqs.forEachIndexed { idx, hz ->
            val offset = idx * stepSamples
            var phase = 0.0
            for (i in 0 until noteDurSamples) {
                if (offset + i >= total) break
                val t = i.toFloat() / noteDurSamples
                phase += 2.0 * PI * hz / SAMPLE_RATE
                val env = (1f - t) * exp(-2.5f * t)
                mix[offset + i] += (sin(phase).toFloat() * env * gain)
            }
        }
        val out = ShortArray(total)
        for (i in 0 until total) {
            out[i] = (mix[i].coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        val byteLen = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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
            .setBufferSizeInBytes(byteLen)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(samples, 0, samples.size)
        track.play()
        val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 25L
        Thread.sleep(sleepMs)
        runCatching {
            track.stop()
            track.release()
        }
    }
}
