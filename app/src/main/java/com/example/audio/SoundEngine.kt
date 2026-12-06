package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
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
    SKILL_UPGRADE,
    SHOP_BUY,
    STORY_EVENT,
    OBJECTIVE_COMPLETE
}

/**
 * Warm, non-blocking procedural PCM synthesizer.
 * Features soft attack/release cosine envelopes, low-pass smoothed noise,
 * epoch-based immediate stop on level end or app backgrounding,
 * lowered comfortable gains, and multi-variant timbre diversity per event.
 */
object GameSoundEngine {
    private const val SAMPLE_RATE = 22050
    private const val MASTER_VOLUME = 0.42f
    private const val MAX_POLYPHONY = 6
    private val executor = Executors.newFixedThreadPool(4)
    private val activeTracks = AtomicInteger(0)
    private val playbackEpoch = AtomicLong(0L)
    private val isAppForeground = AtomicBoolean(true)
    private val liveAudioTracks = Collections.synchronizedSet(mutableSetOf<AudioTrack>())

    @Volatile
    var soundEnabled: Boolean = true

    private val lastPlayedMs = mutableMapOf<SoundEvent, Long>()

    fun onAppBackgrounded() {
        isAppForeground.set(false)
        stopAllSounds()
    }

    fun onAppForegrounded() {
        isAppForeground.set(true)
    }

    fun isForegroundAudioActive(): Boolean = soundEnabled && isAppForeground.get()

    fun stopAllSounds() {
        playbackEpoch.incrementAndGet()
        synchronized(lastPlayedMs) {
            lastPlayedMs.clear()
        }
        val snapshot = synchronized(liveAudioTracks) { liveAudioTracks.toList() }
        snapshot.forEach { track ->
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.stop()
                track.release()
            }
            liveAudioTracks.remove(track)
        }
    }

    fun stopCombatAndPlayFinish(event: SoundEvent) {
        stopAllSounds()
        if (soundEnabled && isAppForeground.get()) {
            play(event)
        }
    }

    fun play(event: SoundEvent) {
        if (!soundEnabled || !isAppForeground.get()) return
        val isHighPriority = when (event) {
            SoundEvent.VICTORY, SoundEvent.DEFEAT, SoundEvent.BOSS_SPAWN,
            SoundEvent.BOSS_SPLIT, SoundEvent.NOVA, SoundEvent.OBJECTIVE_COMPLETE,
            SoundEvent.SHOP_BUY, SoundEvent.WAVE_START -> true
            else -> false
        }
        val activeNow = activeTracks.get()
        if (activeNow >= (if (isHighPriority) MAX_POLYPHONY + 2 else MAX_POLYPHONY - 1)) return

        val now = System.currentTimeMillis()
        val minGapMs = when (event) {
            SoundEvent.HIT -> 75L
            SoundEvent.BOLT -> 65L
            SoundEvent.ORB, SoundEvent.SLASH -> 60L
            SoundEvent.SENTRY_FROST, SoundEvent.SENTRY_BALLISTA, SoundEvent.SENTRY_LIGHTNING -> 85L
            SoundEvent.KILL -> 70L
            else -> 25L
        }
        synchronized(lastPlayedMs) {
            val prev = lastPlayedMs[event] ?: 0L
            if (now - prev < minGapMs) return
            lastPlayedMs[event] = now
        }

        val scheduledEpoch = playbackEpoch.get()
        executor.execute {
            if (!soundEnabled || !isAppForeground.get() || playbackEpoch.get() != scheduledEpoch) {
                return@execute
            }
            if (activeTracks.incrementAndGet() > MAX_POLYPHONY + 2) {
                activeTracks.decrementAndGet()
                return@execute
            }
            try {
                val samples = synthesize(event)
                if (soundEnabled && isAppForeground.get() && playbackEpoch.get() == scheduledEpoch) {
                    playPcm(samples, scheduledEpoch)
                }
            } catch (_: Throwable) {
                // Ignore audio errors on headless/test runtimes
            } finally {
                activeTracks.decrementAndGet()
            }
        }
    }

    private fun pitchJitter(minFactor: Float = 0.88f, maxFactor: Float = 1.14f): Float =
        minFactor + Random.nextFloat() * (maxFactor - minFactor)

    private fun synthesize(event: SoundEvent): ShortArray {
        val variant = Random.nextInt(3)
        val pitch = when (event) {
            SoundEvent.VICTORY, SoundEvent.DEFEAT, SoundEvent.BOSS_SPAWN,
            SoundEvent.WAVE_START, SoundEvent.OBJECTIVE_COMPLETE -> 1.0f
            SoundEvent.ORB -> pitchJitter(0.86f, 1.22f)
            else -> pitchJitter(0.88f, 1.14f)
        }
        return when (event) {
            SoundEvent.SLASH -> when (variant) {
                0 -> warmSweep(durMs = 115, startHz = 410f * pitch, endHz = 155f * pitch, noiseMix = 0.28f, gain = 0.22f)
                1 -> warmSweep(durMs = 105, startHz = 480f * pitch, endHz = 190f * pitch, noiseMix = 0.22f, gain = 0.21f)
                else -> warmSweep(durMs = 125, startHz = 360f * pitch, endHz = 135f * pitch, noiseMix = 0.30f, gain = 0.22f)
            }
            SoundEvent.BOLT -> when (variant) {
                0 -> warmTone(durMs = 85, startHz = 560f * pitch, endHz = 310f * pitch, gain = 0.16f)
                1 -> warmTone(durMs = 78, startHz = 620f * pitch, endHz = 360f * pitch, gain = 0.15f)
                else -> warmTone(durMs = 92, startHz = 510f * pitch, endHz = 275f * pitch, gain = 0.16f)
            }
            SoundEvent.HIT -> when (variant) {
                0 -> warmTone(durMs = 68, startHz = 175f * pitch, endHz = 78f * pitch, gain = 0.19f)
                1 -> warmTone(durMs = 74, startHz = 195f * pitch, endHz = 86f * pitch, gain = 0.18f)
                else -> warmSweep(durMs = 70, startHz = 160f * pitch, endHz = 72f * pitch, noiseMix = 0.18f, gain = 0.18f)
            }
            SoundEvent.CRIT -> when (variant) {
                0 -> warmChord(listOf(620f * pitch, 930f * pitch), stepMs = 36, gain = 0.21f)
                1 -> warmChord(listOf(587f * pitch, 880f * pitch), stepMs = 38, gain = 0.21f)
                else -> warmChord(listOf(659f * pitch, 988f * pitch), stepMs = 34, gain = 0.21f)
            }
            SoundEvent.KILL -> when (variant) {
                0 -> warmSweep(durMs = 140, startHz = 290f * pitch, endHz = 520f * pitch, noiseMix = 0.16f, gain = 0.20f)
                1 -> warmChord(listOf(330f * pitch, 495f * pitch), stepMs = 45, gain = 0.20f)
                else -> warmTone(durMs = 135, startHz = 260f * pitch, endHz = 470f * pitch, gain = 0.20f)
            }
            SoundEvent.ORB -> when (variant) {
                0 -> warmTone(durMs = 96, startHz = 660f * pitch, endHz = 990f * pitch, gain = 0.15f)
                1 -> warmTone(durMs = 102, startHz = 740f * pitch, endHz = 1110f * pitch, gain = 0.15f)
                else -> warmChord(listOf(680f * pitch, 1020f * pitch), stepMs = 35, gain = 0.14f)
            }
            SoundEvent.POWER_UP -> warmChord(listOf(440f, 554.37f, 659.25f, 880f), stepMs = 56, gain = 0.23f)
            SoundEvent.PLACE_SENTRY -> when (variant) {
                0 -> warmChord(listOf(175f * pitch, 290f * pitch), stepMs = 44, gain = 0.25f)
                else -> warmChord(listOf(196f * pitch, 315f * pitch), stepMs = 42, gain = 0.25f)
            }
            SoundEvent.UPGRADE_SENTRY -> warmChord(listOf(392f * pitch, 493.88f * pitch, 587.33f * pitch), stepMs = 48, gain = 0.24f)
            SoundEvent.RECLAIM -> warmTone(durMs = 120, startHz = 430f * pitch, endHz = 210f * pitch, gain = 0.19f)
            SoundEvent.SENTRY_FROST -> when (variant) {
                0 -> warmTone(durMs = 90, startHz = 880f * pitch, endHz = 640f * pitch, gain = 0.14f)
                else -> warmTone(durMs = 86, startHz = 960f * pitch, endHz = 710f * pitch, gain = 0.14f)
            }
            SoundEvent.SENTRY_BALLISTA -> warmSweep(durMs = 98, startHz = 360f * pitch, endHz = 145f * pitch, noiseMix = 0.22f, gain = 0.18f)
            SoundEvent.SENTRY_LIGHTNING -> warmSweep(durMs = 120, startHz = 920f * pitch, endHz = 440f * pitch, noiseMix = 0.32f, gain = 0.16f)
            SoundEvent.SENTRY_VOID -> warmTone(durMs = 145, startHz = 195f * pitch, endHz = 88f * pitch, gain = 0.20f)
            SoundEvent.SENTRY_MORTAR -> warmSweep(durMs = 155, startHz = 155f * pitch, endHz = 58f * pitch, noiseMix = 0.30f, gain = 0.24f)
            SoundEvent.EXPLOSION -> warmSweep(durMs = 240, startHz = 135f * pitch, endHz = 42f * pitch, noiseMix = 0.48f, gain = 0.28f)
            SoundEvent.DASH -> warmSweep(durMs = 130, startHz = 260f * pitch, endHz = 640f * pitch, noiseMix = 0.24f, gain = 0.20f)
            SoundEvent.CHRONO_ON -> warmTone(durMs = 260, startHz = 520f * pitch, endHz = 145f * pitch, gain = 0.24f)
            SoundEvent.CHRONO_OFF -> warmTone(durMs = 185, startHz = 200f * pitch, endHz = 510f * pitch, gain = 0.21f)
            SoundEvent.NOVA -> warmChord(listOf(146.83f, 293.66f, 440f, 659.25f), stepMs = 46, gain = 0.27f)
            SoundEvent.BOSS_SPAWN -> warmChord(listOf(98f, 116.54f, 146.83f), stepMs = 140, gain = 0.30f)
            SoundEvent.BOSS_SPLIT -> warmSweep(durMs = 270, startHz = 360f, endHz = 105f, noiseMix = 0.32f, gain = 0.27f)
            SoundEvent.WAVE_START -> warmChord(listOf(220f, 329.63f), stepMs = 88, gain = 0.23f)
            SoundEvent.VICTORY -> warmChord(listOf(349.23f, 440f, 523.25f, 698.46f), stepMs = 95, gain = 0.26f)
            SoundEvent.DEFEAT -> warmChord(listOf(293.66f, 261.63f, 220f, 164.81f), stepMs = 130, gain = 0.25f)
            SoundEvent.UI_CLICK -> when (variant) {
                0 -> warmTone(durMs = 44, startHz = 520f * pitch, endHz = 380f * pitch, gain = 0.13f)
                else -> warmTone(durMs = 40, startHz = 480f * pitch, endHz = 350f * pitch, gain = 0.13f)
            }
            SoundEvent.SKILL_UPGRADE -> warmChord(listOf(440f * pitch, 659.25f * pitch), stepMs = 54, gain = 0.22f)
            SoundEvent.SHOP_BUY -> warmChord(listOf(523.25f, 659.25f, 783.99f), stepMs = 50, gain = 0.24f)
            SoundEvent.STORY_EVENT -> warmChord(listOf(329.63f, 392f, 493.88f), stepMs = 68, gain = 0.22f)
            SoundEvent.OBJECTIVE_COMPLETE -> warmChord(listOf(440f, 554.37f, 659.25f, 880f, 1108.73f), stepMs = 55, gain = 0.26f)
        }
    }

    private fun softEnvelope(i: Int, total: Int, attackSamples: Int, releaseSamples: Int): Float {
        val attack = if (i < attackSamples) {
            0.5f * (1f - cos(PI.toFloat() * i / attackSamples))
        } else 1f
        val rem = total - 1 - i
        val release = if (rem < releaseSamples) {
            0.5f * (1f - cos(PI.toFloat() * rem / releaseSamples))
        } else 1f
        return attack * release
    }

    private fun warmTone(durMs: Int, startHz: Float, endHz: Float, gain: Float): ShortArray {
        val count = (SAMPLE_RATE * durMs / 1000).coerceAtLeast(16)
        val attackSamples = (SAMPLE_RATE * 10 / 1000).coerceAtMost(count / 3)
        val releaseSamples = (SAMPLE_RATE * 14 / 1000).coerceAtMost(count / 3)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val hz = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * hz / SAMPLE_RATE
            val wave = (0.84 * sin(phase) + 0.16 * sin(phase * 2.0)).toFloat()
            val decay = exp(-2.1f * t)
            val env = softEnvelope(i, count, attackSamples, releaseSamples) * decay
            val sample = (wave * env * gain * MASTER_VOLUME).coerceIn(-0.92f, 0.92f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun warmSweep(
        durMs: Int,
        startHz: Float,
        endHz: Float,
        noiseMix: Float,
        gain: Float
    ): ShortArray {
        val count = (SAMPLE_RATE * durMs / 1000).coerceAtLeast(16)
        val attackSamples = (SAMPLE_RATE * 10 / 1000).coerceAtMost(count / 3)
        val releaseSamples = (SAMPLE_RATE * 16 / 1000).coerceAtMost(count / 3)
        val out = ShortArray(count)
        var phase = 0.0
        var lowPassNoise = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val hz = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * hz / SAMPLE_RATE
            val decay = exp(-2.0f * t)
            val env = softEnvelope(i, count, attackSamples, releaseSamples) * decay
            val tone = (0.85 * sin(phase) + 0.15 * sin(phase * 2.0)).toFloat()
            val rawNoise = Random.nextFloat() * 2f - 1f
            lowPassNoise = lowPassNoise * 0.78f + rawNoise * 0.22f
            val mixed = (tone * (1f - noiseMix) + lowPassNoise * noiseMix) * env * gain * MASTER_VOLUME
            out[i] = (mixed.coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun warmChord(freqs: List<Float>, stepMs: Int, gain: Float): ShortArray {
        val stepSamples = (SAMPLE_RATE * stepMs / 1000).coerceAtLeast(1)
        val noteDurSamples = (SAMPLE_RATE * (stepMs * 2.5f).toInt() / 1000).coerceAtLeast(stepSamples)
        val total = stepSamples * (freqs.size - 1) + noteDurSamples
        val mix = FloatArray(total)
        val attackSamples = (SAMPLE_RATE * 10 / 1000).coerceAtMost(noteDurSamples / 3)
        val releaseSamples = (SAMPLE_RATE * 16 / 1000).coerceAtMost(noteDurSamples / 3)
        freqs.forEachIndexed { idx, hz ->
            val offset = idx * stepSamples
            var phase = 0.0
            for (i in 0 until noteDurSamples) {
                if (offset + i >= total) break
                val t = i.toFloat() / noteDurSamples
                phase += 2.0 * PI * hz / SAMPLE_RATE
                val wave = (0.82 * sin(phase) + 0.18 * sin(phase * 2.0)).toFloat()
                val env = softEnvelope(i, noteDurSamples, attackSamples, releaseSamples) * exp(-2.4f * t)
                mix[offset + i] += wave * env * gain * MASTER_VOLUME
            }
        }
        val out = ShortArray(total)
        for (i in 0 until total) {
            out[i] = (mix[i].coerceIn(-0.92f, 0.92f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray, scheduledEpoch: Long) {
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

        if (!soundEnabled || !isAppForeground.get() || playbackEpoch.get() != scheduledEpoch) {
            runCatching { track.release() }
            return
        }

        liveAudioTracks.add(track)
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val totalMs = (samples.size * 1000L / SAMPLE_RATE) + 25L
            var waited = 0L
            while (waited < totalMs) {
                if (!soundEnabled || !isAppForeground.get() || playbackEpoch.get() != scheduledEpoch) {
                    break
                }
                val chunk = (totalMs - waited).coerceAtMost(20L)
                Thread.sleep(chunk)
                waited += chunk
            }
        } finally {
            liveAudioTracks.remove(track)
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.stop()
                track.release()
            }
        }
    }
}
