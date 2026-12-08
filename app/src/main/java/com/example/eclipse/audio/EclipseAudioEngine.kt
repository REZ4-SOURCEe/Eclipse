package com.example.eclipse.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    SWING,
    HIT_ENEMY,
    POGO_CLANG,
    JUMP,
    DOUBLE_JUMP,
    DASH,
    SPELL,
    HEAL,
    DAMAGE,
    CHECKPOINT,
    PICKUP,
    WALL_BREAK,
    BOSS_ROAR
}

enum class MusicMood {
    TITLE,
    FORGOTTEN_KINGDOM,
    UNDERGROUND_FOREST,
    SUNKEN_CITY,
    ABYSSAL_DEPTHS,
    BOSS
}

class EclipseAudioEngine {
    private val sampleRate = 22050
    private val sfxBuffers = HashMap<SfxType, ShortArray>()
    private val sfxExecutor = Executors.newFixedThreadPool(4)

    @Volatile
    var musicVolume: Float = 0.68f

    @Volatile
    var sfxVolume: Float = 0.85f

    @Volatile
    private var currentMood: MusicMood = MusicMood.TITLE

    @Volatile
    private var isRunning = false

    @Volatile
    private var isPaused = false

    private var musicThread: Thread? = null
    private var initialized = false

    fun initialize() {
        if (initialized) return
        initialized = true
        try {
            prebuildSfx()
            startMusicLoop()
        } catch (_: Throwable) {
            // Gracefully ignore in environments without audio hardware (e.g. JVM unit tests)
        }
    }

    fun setMood(mood: MusicMood) {
        currentMood = mood
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
    }

    fun playSfx(type: SfxType) {
        if (!initialized || sfxVolume <= 0.01f) return
        val buffer = sfxBuffers[type] ?: return
        val vol = sfxVolume.coerceIn(0f, 1f)
        sfxExecutor.execute {
            try {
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.setVolume(vol)
                track.play()
                val durationMs = (buffer.size * 1000L / sampleRate) + 40L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        isRunning = false
        try {
            musicThread?.interrupt()
            sfxExecutor.shutdownNow()
        } catch (_: Throwable) {
        }
    }

    private fun startMusicLoop() {
        if (isRunning) return
        isRunning = true
        musicThread = Thread({
            var track: AudioTrack? = null
            try {
                val chunkSamples = 2048
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(chunkSamples * 4)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()

                val buf = ShortArray(chunkSamples)
                var sampleIndex = 0L
                var bellEnv = 0f
                var bellFreq = 440.0
                var subEnv = 0f
                var lastBeat = -1L

                while (isRunning) {
                    if (isPaused || musicVolume <= 0.01f) {
                        Thread.sleep(50)
                        continue
                    }

                    val mood = currentMood
                    val vol = musicVolume.coerceIn(0f, 1f) * 0.34f
                    val baseHz = when (mood) {
                        MusicMood.TITLE -> 73.42 // D2
                        MusicMood.FORGOTTEN_KINGDOM -> 69.30 // C#2
                        MusicMood.UNDERGROUND_FOREST -> 92.50 // F#2
                        MusicMood.SUNKEN_CITY -> 77.78 // Eb2
                        MusicMood.ABYSSAL_DEPTHS -> 61.74 // B1
                        MusicMood.BOSS -> 65.41 // C2
                    }
                    val scaleRatios = when (mood) {
                        MusicMood.TITLE -> doubleArrayOf(2.0, 2.25, 2.667, 3.0, 3.375, 4.0)
                        MusicMood.FORGOTTEN_KINGDOM -> doubleArrayOf(2.0, 2.4, 2.667, 3.0, 3.2, 4.0)
                        MusicMood.UNDERGROUND_FOREST -> doubleArrayOf(2.0, 2.25, 2.4, 3.0, 3.375, 4.0)
                        MusicMood.SUNKEN_CITY -> doubleArrayOf(2.0, 2.5, 2.812, 3.0, 3.75, 4.0)
                        MusicMood.ABYSSAL_DEPTHS -> doubleArrayOf(2.0, 2.133, 2.667, 3.0, 3.2, 4.0)
                        MusicMood.BOSS -> doubleArrayOf(2.0, 2.4, 2.84, 3.0, 3.2, 4.0)
                    }
                    val beatStepSamples = if (mood == MusicMood.BOSS) sampleRate / 4 else (sampleRate * 0.72).toInt()

                    for (i in 0 until chunkSamples) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val beat = sampleIndex / beatStepSamples
                        if (beat != lastBeat) {
                            lastBeat = beat
                            if (mood == MusicMood.BOSS || beat % 2L == 0L) {
                                val noteIdx = ((beat * 7 + mood.ordinal * 3) % scaleRatios.size).toInt()
                                bellFreq = baseHz * 2.0 * scaleRatios[noteIdx]
                                bellEnv = if (mood == MusicMood.BOSS) 0.55f else 0.42f
                            }
                            if (mood == MusicMood.BOSS) {
                                subEnv = 0.75f
                            }
                        }

                        // Warm layered atmospheric drone
                        val detune = 1.0 + 0.0025 * sin(t * 0.7)
                        val pad = sin(2.0 * PI * baseHz * t) * 0.38 +
                            sin(2.0 * PI * baseHz * 1.5 * detune * t) * 0.22 +
                            sin(2.0 * PI * baseHz * 2.0 * t) * 0.14

                        // Shimmering crystalline chime
                        val chime = (sin(2.0 * PI * bellFreq * t) + 0.35 * sin(2.0 * PI * bellFreq * 2.0 * t)) * bellEnv
                        bellEnv *= 0.99985f

                        // Boss rhythmic low pulse
                        val pulse = if (mood == MusicMood.BOSS) {
                            sin(2.0 * PI * (48.0 + 30.0 * subEnv) * t) * subEnv * 0.45
                        } else 0.0
                        subEnv *= 0.9992f

                        val sample = ((pad * 0.55 + chime * 0.52 + pulse) * vol).coerceIn(-0.95, 0.95)
                        buf[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                        sampleIndex++
                    }
                    track.write(buf, 0, chunkSamples)
                }
            } catch (_: InterruptedException) {
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }, "EclipseMusicThread").apply {
            isDaemon = true
            start()
        }
    }

    private fun prebuildSfx() {
        val rng = Random(42)
        sfxBuffers[SfxType.SWING] = synth(0.11f) { t, dur ->
            val env = (1f - t / dur) * exp(-t * 14f)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.45f
            val sweep = sin(2.0 * PI * (580.0 - 320.0 * (t / dur)) * t).toFloat() * 0.4f
            (noise + sweep) * env * 0.6f
        }
        sfxBuffers[SfxType.HIT_ENEMY] = synth(0.14f) { t, _ ->
            val env = exp(-t * 28f)
            val thud = sin(2.0 * PI * (150.0 - 95.0 * t * 6) * t).toFloat()
            val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 50f) * 0.7f
            (thud * 0.75f + crack) * env * 0.85f
        }
        sfxBuffers[SfxType.POGO_CLANG] = synth(0.22f) { t, _ ->
            val env = exp(-t * 14f)
            val f1 = sin(2.0 * PI * 980.0 * t).toFloat()
            val f2 = sin(2.0 * PI * 1470.0 * t).toFloat() * 0.6f
            (f1 + f2) * env * 0.6f
        }
        sfxBuffers[SfxType.JUMP] = synth(0.12f) { t, dur ->
            val env = (1f - t / dur) * exp(-t * 10f)
            val freq = 210.0 + 280.0 * (t / dur)
            sin(2.0 * PI * freq * t).toFloat() * env * 0.45f
        }
        sfxBuffers[SfxType.DOUBLE_JUMP] = synth(0.18f) { t, _ ->
            val env = exp(-t * 12f)
            val s1 = sin(2.0 * PI * (360.0 + 380.0 * t) * t).toFloat()
            val s2 = sin(2.0 * PI * (540.0 + 520.0 * t) * t).toFloat() * 0.5f
            (s1 + s2) * env * 0.5f
        }
        sfxBuffers[SfxType.DASH] = synth(0.16f) { t, dur ->
            val env = (1f - t / dur) * exp(-t * 12f)
            val noise = (rng.nextFloat() * 2f - 1f) * 0.55f
            val sub = sin(2.0 * PI * (190.0 - 110.0 * (t / dur)) * t).toFloat() * 0.55f
            (noise + sub) * env * 0.7f
        }
        sfxBuffers[SfxType.SPELL] = synth(0.28f) { t, _ ->
            val env = exp(-t * 9f)
            val s1 = sin(2.0 * PI * (520.0 - 240.0 * t) * t).toFloat()
            val s2 = sin(2.0 * PI * (780.0 + 210.0 * t) * t).toFloat() * 0.5f
            (s1 + s2) * env * 0.6f
        }
        sfxBuffers[SfxType.HEAL] = synth(0.36f) { t, _ ->
            val env = sin((t / 0.36f) * PI).toFloat()
            val c1 = sin(2.0 * PI * 440.0 * t).toFloat()
            val c2 = sin(2.0 * PI * 554.37 * t).toFloat()
            val c3 = sin(2.0 * PI * 659.25 * t).toFloat()
            (c1 + c2 * 0.7f + c3 * 0.6f) * 0.28f * env
        }
        sfxBuffers[SfxType.DAMAGE] = synth(0.24f) { t, _ ->
            val env = exp(-t * 16f)
            val low = sin(2.0 * PI * (110.0 - 55.0 * t * 3) * t).toFloat()
            val grit = (rng.nextFloat() * 2f - 1f) * 0.6f
            (low * 0.8f + grit * 0.5f) * env * 0.85f
        }
        sfxBuffers[SfxType.CHECKPOINT] = synth(0.45f) { t, _ ->
            val env = exp(-t * 5.5f)
            val c1 = sin(2.0 * PI * 392.0 * t).toFloat()
            val c2 = sin(2.0 * PI * 587.33 * t).toFloat() * 0.7f
            val c3 = sin(2.0 * PI * 783.99 * t).toFloat() * 0.5f
            (c1 + c2 + c3) * 0.3f * env
        }
        sfxBuffers[SfxType.PICKUP] = synth(0.34f) { t, _ ->
            val env = exp(-t * 7f)
            val freq = if (t < 0.12f) 587.33 else 880.0
            sin(2.0 * PI * freq * t).toFloat() * env * 0.55f
        }
        sfxBuffers[SfxType.WALL_BREAK] = synth(0.26f) { t, _ ->
            val env = exp(-t * 11f)
            val rumble = sin(2.0 * PI * 78.0 * t).toFloat() * 0.7f
            val gravel = (rng.nextFloat() * 2f - 1f) * 0.7f
            (rumble + gravel) * env * 0.75f
        }
        sfxBuffers[SfxType.BOSS_ROAR] = synth(0.48f) { t, _ ->
            val env = sin((t / 0.48f) * PI).toFloat()
            val roar = sin(2.0 * PI * (82.0 + 18.0 * sin(t * 25.0)) * t).toFloat()
            val sub = sin(2.0 * PI * 52.0 * t).toFloat() * 0.6f
            val rasp = (rng.nextFloat() * 2f - 1f) * 0.25f
            (roar + sub + rasp) * env * 0.65f
        }
    }

    private inline fun synth(durationSec: Float, gen: (t: Float, dur: Float) -> Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val sample = gen(t, durationSec).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
