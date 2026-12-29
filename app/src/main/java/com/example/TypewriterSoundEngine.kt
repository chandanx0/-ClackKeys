package com.example

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class TypewriterSoundType {
    KEY_CLACK,
    SPACE_CLUNK,
    BACKSPACE_TICK,
    CARRIAGE_RETURN_BELL,
}

/**
 * Low-latency, 100% offline procedural typewriter sound engine.
 *
 * Synthesizes filtered noise bursts, metallic typebar resonances, wooden/steel spacebar clunks,
 * and a multi-partial carriage return bell in memory using AudioTrack (MODE_STATIC) with subtle
 * per-keystroke pitch jitter (0.94f..1.06f). Also includes an optional SoundPool override map so
 * recorded res/raw WAV samples can be plugged in seamlessly later.
 */
class TypewriterSoundEngine(
    private val context: Context,
    private val optionalRawResIds: Map<TypewriterSoundType, Int> = emptyMap(),
) {
    private val sampleRate = 44100
    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ClackKeysAudio").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
        }
    }
    private val isReleased = AtomicBoolean(false)

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    // Optional SoundPool hook for swapping in real res/raw/*.wav recordings later.
    private val soundPool: SoundPool? = if (optionalRawResIds.isNotEmpty()) {
        SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(audioAttributes)
            .build()
    } else {
        null
    }
    private val soundPoolIds = mutableMapOf<TypewriterSoundType, Int>()

    // Synthesized PCM banks indexed by active sound pack (excluding SILENT).
    private val pcmBanks = mutableMapOf<SoundPack, Map<TypewriterSoundType, ShortArray>>()
    // Round-robin AudioTrack pools for overlap-free rapid typing.
    private val trackPools = mutableMapOf<Pair<SoundPack, TypewriterSoundType>, TrackPool>()
    private val initLock = Any()
    @Volatile
    private var isPrepared = false

    private class TrackPool(
        val tracks: Array<AudioTrack>,
        var cursor: Int = 0,
    ) {
        fun next(): AudioTrack {
            val track = tracks[cursor]
            cursor = (cursor + 1) % tracks.size
            return track
        }

        fun releaseAll() {
            tracks.forEach { track ->
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    init {
        audioExecutor.execute { prepareInternal() }
    }

    private fun prepareInternal() {
        if (isReleased.get() || isPrepared) return
        synchronized(initLock) {
            if (isReleased.get() || isPrepared) return

            optionalRawResIds.forEach { (type, resId) ->
                soundPool?.let { pool ->
                    val loadedId = pool.load(context, resId, 1)
                    if (loadedId != 0) soundPoolIds[type] = loadedId
                }
            }

            SoundPack.entries
                .filter { it != SoundPack.SILENT }
                .forEach { pack ->
                    val bank = synthesizePack(pack)
                    pcmBanks[pack] = bank
                }

            isPrepared = true
        }
    }

    fun playKeystroke(
        type: TypewriterSoundType,
        soundPack: SoundPack,
        volume: Float,
    ) {
        val clampedVolume = volume.coerceIn(0f, 1f)
        if (isReleased.get() || soundPack == SoundPack.SILENT || clampedVolume <= 0.001f) return

        val pitch = if (type == TypewriterSoundType.CARRIAGE_RETURN_BELL) {
            Random.nextFloat() * 0.03f + 0.985f
        } else {
            Random.nextFloat() * 0.12f + 0.94f
        }

        audioExecutor.execute {
            if (isReleased.get()) return@execute
            if (!isPrepared) prepareInternal()

            // Prefer optional SoundPool .wav sample if configured for this sound type.
            val sampleId = soundPoolIds[type]
            if (sampleId != null && soundPool != null) {
                soundPool.play(sampleId, clampedVolume, clampedVolume, 1, 0, pitch)
                return@execute
            }

            val pool = getOrCreatePool(soundPack, type) ?: return@execute
            val track = pool.next()
            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.reloadStaticData()
                track.setVolume(clampedVolume)
                track.playbackRate = (sampleRate * pitch).toInt().coerceIn(8000, 96000)
                track.play()
            } catch (_: Throwable) {
                // Ignore transient audio device routing exceptions during app backgrounding.
            }
        }
    }

    private fun getOrCreatePool(pack: SoundPack, type: TypewriterSoundType): TrackPool? {
        val key = pack to type
        synchronized(initLock) {
            trackPools[key]?.let { return it }
            val pcm = pcmBanks[pack]?.get(type) ?: return null
            val poolSize = when (type) {
                TypewriterSoundType.KEY_CLACK -> 5
                TypewriterSoundType.SPACE_CLUNK -> 2
                TypewriterSoundType.BACKSPACE_TICK -> 2
                TypewriterSoundType.CARRIAGE_RETURN_BELL -> 1
            }
            val tracks = Array(poolSize) { buildStaticTrack(pcm) }
            val pool = TrackPool(tracks)
            trackPools[key] = pool
            return pool
        }
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack {
        val byteSize = pcm.size * 2
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(audioAttributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()

        track.write(pcm, 0, pcm.size)
        return track
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        audioExecutor.execute {
            synchronized(initLock) {
                trackPools.values.forEach { it.releaseAll() }
                trackPools.clear()
                pcmBanks.clear()
                try {
                    soundPool?.release()
                } catch (_: Throwable) {
                }
            }
        }
        audioExecutor.shutdown()
    }

    private fun synthesizePack(pack: SoundPack): Map<TypewriterSoundType, ShortArray> {
        return mapOf(
            TypewriterSoundType.KEY_CLACK to synthesizeKeyClack(pack),
            TypewriterSoundType.SPACE_CLUNK to synthesizeSpaceClunk(pack),
            TypewriterSoundType.BACKSPACE_TICK to synthesizeBackspaceTick(pack),
            TypewriterSoundType.CARRIAGE_RETURN_BELL to synthesizeCarriageBell(pack),
        )
    }

    private fun synthesizeKeyClack(pack: SoundPack): ShortArray {
        val durationSec = when (pack) {
            SoundPack.CLASSIC_TYPEWRITER -> 0.052
            SoundPack.HEAVY_BRASS -> 0.068
            SoundPack.SOFT_RETRO -> 0.044
            SoundPack.SILENT -> 0.02
        }
        val length = (sampleRate * durationSec).toInt()
        val out = ShortArray(length)
        val rng = Random(101 + pack.ordinal)
        var prevNoise = 0.0
        var prevBand = 0.0

        for (i in 0 until length) {
            val t = i.toDouble() / sampleRate
            val rawNoise = rng.nextDouble(-1.0, 1.0)

            // High-pass derivative for metallic transient snap
            val hpNoise = rawNoise - 0.82 * prevNoise
            prevNoise = rawNoise
            // Simple damped smoothing for body noise
            val bpNoise = 0.65 * prevBand + 0.35 * hpNoise
            prevBand = bpNoise

            val sample = when (pack) {
                SoundPack.CLASSIC_TYPEWRITER -> {
                    val strike = hpNoise * exp(-t * 540.0) * 0.72
                    val metal = (
                        sin(2.0 * PI * 2140.0 * t) * 0.30 +
                            sin(2.0 * PI * 3680.0 * t) * 0.16 +
                            sin(2.0 * PI * 5420.0 * t) * 0.09
                        ) * exp(-t * 185.0)
                    val platenFreq = 250.0 - 115.0 * (t / durationSec)
                    val platen = sin(2.0 * PI * platenFreq * t) * exp(-t * 145.0) * 0.42
                    // Subtle secondary typebar bounce ~11 ms after strike
                    val bounceT = t - 0.011
                    val bounce = if (bounceT > 0.0) {
                        (bpNoise * 0.28 + sin(2.0 * PI * 2480.0 * bounceT) * 0.12) * exp(-bounceT * 460.0)
                    } else 0.0
                    strike + metal + platen + bounce
                }
                SoundPack.HEAVY_BRASS -> {
                    val strike = bpNoise * exp(-t * 360.0) * 0.68
                    val brass = (
                        sin(2.0 * PI * 1160.0 * t) * 0.32 +
                            sin(2.0 * PI * 2520.0 * t) * 0.18 +
                            sin(2.0 * PI * 3890.0 * t) * 0.08
                        ) * exp(-t * 135.0)
                    val thockFreq = 182.0 - 82.0 * (t / durationSec)
                    val thock = sin(2.0 * PI * thockFreq * t) * exp(-t * 105.0) * 0.65
                    val bounceT = t - 0.014
                    val bounce = if (bounceT > 0.0) {
                        bpNoise * exp(-bounceT * 310.0) * 0.26
                    } else 0.0
                    strike + brass + thock + bounce
                }
                SoundPack.SOFT_RETRO -> {
                    val tap = bpNoise * exp(-t * 480.0) * 0.45
                    val woody = (
                        sin(2.0 * PI * 340.0 * t) * 0.38 +
                            sin(2.0 * PI * 1480.0 * t) * 0.18
                        ) * exp(-t * 165.0)
                    tap + woody
                }
                SoundPack.SILENT -> 0.0
            }

            // Soft limiter & micro fade-out to avoid DC click at end of buffer
            val tailFade = if (i > length - 64) (length - i) / 64.0 else 1.0
            val limited = kotlin.math.tanh(sample * 1.15) * tailFade
            out[i] = (limited * Short.MAX_VALUE * 0.90).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt(),
            ).toShort()
        }
        return out
    }

    private fun synthesizeSpaceClunk(pack: SoundPack): ShortArray {
        val durationSec = 0.078
        val length = (sampleRate * durationSec).toInt()
        val out = ShortArray(length)
        val rng = Random(207 + pack.ordinal)
        var prev = 0.0
        val gainScale = when (pack) {
            SoundPack.HEAVY_BRASS -> 1.15
            SoundPack.SOFT_RETRO -> 0.65
            else -> 0.95
        }

        for (i in 0 until length) {
            val t = i.toDouble() / sampleRate
            val noise = rng.nextDouble(-1.0, 1.0)
            val filtered = 0.68 * prev + 0.32 * noise
            prev = filtered

            val baseFreq = if (pack == SoundPack.HEAVY_BRASS) 118.0 else 148.0
            val sweep = baseFreq - 46.0 * (t / durationSec)
            val body = sin(2.0 * PI * sweep * t) * exp(-t * 78.0) * 0.66
            val crossbar = filtered * exp(-t * 250.0) * 0.56
            val spring = sin(2.0 * PI * 490.0 * t) * exp(-t * 115.0) * 0.14
            val rattleT = t - 0.019
            val rattle = if (rattleT > 0.0) {
                filtered * exp(-rattleT * 340.0) * 0.25
            } else 0.0

            val tailFade = if (i > length - 80) (length - i) / 80.0 else 1.0
            val sample = kotlin.math.tanh((body + crossbar + spring + rattle) * gainScale) * tailFade
            out[i] = (sample * Short.MAX_VALUE * 0.90).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt(),
            ).toShort()
        }
        return out
    }

    private fun synthesizeBackspaceTick(pack: SoundPack): ShortArray {
        val durationSec = 0.042
        val length = (sampleRate * durationSec).toInt()
        val out = ShortArray(length)
        val rng = Random(311 + pack.ordinal)
        var prev = 0.0
        val gain = if (pack == SoundPack.SOFT_RETRO) 0.58 else 0.85

        for (i in 0 until length) {
            val t = i.toDouble() / sampleRate
            val raw = rng.nextDouble(-1.0, 1.0)
            val hp = raw - 0.78 * prev
            prev = raw

            val click = hp * exp(-t * 620.0) * 0.68
            val ratchet = (
                sin(2.0 * PI * 2880.0 * t) * 0.26 +
                    sin(2.0 * PI * 1820.0 * t) * 0.20
                ) * exp(-t * 240.0)
            val tailFade = if (i > length - 48) (length - i) / 48.0 else 1.0
            val sample = kotlin.math.tanh((click + ratchet) * gain) * tailFade
            out[i] = (sample * Short.MAX_VALUE * 0.86).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt(),
            ).toShort()
        }
        return out
    }

    private fun synthesizeCarriageBell(pack: SoundPack): ShortArray {
        val durationSec = 0.52
        val length = (sampleRate * durationSec).toInt()
        val out = ShortArray(length)
        val rng = Random(409 + pack.ordinal)
        val baseBell = when (pack) {
            SoundPack.HEAVY_BRASS -> 1880.0
            SoundPack.SOFT_RETRO -> 2420.0
            else -> 2190.0
        }
        val gain = if (pack == SoundPack.SOFT_RETRO) 0.52 else 0.72

        for (i in 0 until length) {
            val t = i.toDouble() / sampleRate
            val hammer = rng.nextDouble(-1.0, 1.0) * exp(-t * 780.0) * 0.35
            val bell = (
                sin(2.0 * PI * baseBell * t) * exp(-t * 5.2) * 0.55 +
                    sin(2.0 * PI * (baseBell * 2.008) * t) * exp(-t * 8.4) * 0.28 +
                    sin(2.0 * PI * (baseBell * 2.79) * t) * exp(-t * 12.6) * 0.16 +
                    sin(2.0 * PI * (baseBell * 3.92) * t) * exp(-t * 18.0) * 0.08
                )
            val clack = sin(2.0 * PI * 195.0 * t) * exp(-t * 120.0) * 0.25
            val attack = (t / 0.0018).coerceAtMost(1.0)
            val tailFade = if (i > length - 200) (length - i) / 200.0 else 1.0
            val sample = kotlin.math.tanh((hammer + bell + clack) * gain) * attack * tailFade
            out[i] = (sample * Short.MAX_VALUE * 0.88).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt(),
            ).toShort()
        }
        return out
    }
}
