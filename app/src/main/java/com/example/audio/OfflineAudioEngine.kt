package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.BodyZone
import com.example.data.ExerciseEntity
import com.example.data.NoiseMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline audio engine providing:
 * 1. Bundled Piper neural TTS (Alba & Eoin only — zero system TTS or fallback voice banks)
 * 2. Procedurally synthesized warm sine-bell chimes (also played gently if voice synthesis fails)
 * 3. Real-time synthesized Brown / Pink / Green noise bed for sensory grounding
 */
class OfflineAudioEngine(context: Context) : LocalizedCueProvider {

    override val localeTag: String = "en"

    override fun safetyLabel(key: String): String = EnglishCueCatalog.safetyLabel(key)

    override fun zoneLabel(zone: BodyZone): String = zone.label

    override fun startCue(exercise: ExerciseEntity): String = EnglishCueCatalog.startCue(exercise)

    override fun breathCadenceCue(exercise: ExerciseEntity, phase: String): String =
        EnglishCueCatalog.breathCadenceCue(exercise, phase)

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val piperEngine = PiperVoiceEngine(appContext)
    val piperStatus: StateFlow<PiperStatus> = piperEngine.status

    @Volatile
    var ttsEnabled: Boolean = true
    @Volatile
    var piperVoice: PiperVoice = PiperVoice.ALBA
    @Volatile
    var ttsRate: Float = 0.88f
    var ttsVolume: Float
        get() = piperEngine.volume
        set(value) { piperEngine.volume = value.coerceIn(0f, 1f) }
    @Volatile
    var chimesEnabled: Boolean = true

    @Volatile
    private var activeNoiseMode: NoiseMode = NoiseMode.OFF
    @Volatile
    private var noiseVolume: Float = 0.28f
    private var noiseJob: Job? = null

    fun preloadPiperVoice(voice: PiperVoice = piperVoice) {
        piperEngine.preload(voice)
    }

    fun selectPiperVoice(voice: PiperVoice) {
        piperVoice = voice
        piperEngine.preload(voice)
    }

    override fun speak(text: String, flush: Boolean, ignoreTtsDisabled: Boolean) {
        if ((!ttsEnabled && !ignoreTtsDisabled) || text.isBlank()) return
        piperEngine.speak(
            text = text,
            voice = piperVoice,
            speed = ttsRate,
            flush = flush,
            onError = { _, _ -> playVoiceUnavailableChime() }
        )
    }

    fun previewVoice(rate: Float = ttsRate) {
        val sample = "Take a soft breath in. Move slowly, and rest whenever you need."
        piperEngine.speak(
            text = sample,
            voice = piperVoice,
            speed = rate,
            flush = true,
            onError = { _, _ -> playVoiceUnavailableChime() }
        )
    }

    fun retryLastOrPreload(fallbackText: String? = null) {
        val err = piperStatus.value as? PiperStatus.Error
        val textToRetry = err?.failedText?.takeIf { it.isNotBlank() } ?: fallbackText
        if (textToRetry != null && (ttsEnabled || fallbackText != null)) {
            speak(textToRetry, flush = true, ignoreTtsDisabled = true)
        } else {
            piperEngine.preload(piperVoice)
        }
    }

    fun stopSpeech() {
        piperEngine.stop()
    }

    // ==================== PROCEDURAL CHIMES ====================

    fun playVoiceUnavailableChime() {
        playWarmBell(freqHz = 330.0, durationMs = 280, amplitude = 0.14)
    }

    fun playStartChime() {
        if (!chimesEnabled) return
        playWarmBell(freqHz = 396.0, durationMs = 480, amplitude = 0.24)
    }

    fun playSwitchSideChime() {
        if (!chimesEnabled) return
        scope.launch {
            playWarmBellBlocking(freqHz = 440.0, durationMs = 280, amplitude = 0.18)
            playWarmBellBlocking(freqHz = 528.0, durationMs = 360, amplitude = 0.18)
        }
    }

    fun playBreathCue(isInhale: Boolean) {
        if (!chimesEnabled) return
        playWarmBell(
            freqHz = if (isInhale) 330.0 else 264.0,
            durationMs = 380,
            amplitude = 0.14
        )
    }

    fun playCountdownTick() {
        if (!chimesEnabled) return
        playWarmBell(freqHz = 512.0, durationMs = 95, amplitude = 0.11)
    }

    fun playCompleteChime() {
        if (!chimesEnabled) return
        scope.launch {
            playWarmBellBlocking(freqHz = 396.0, durationMs = 360, amplitude = 0.20)
            playWarmBellBlocking(freqHz = 495.0, durationMs = 360, amplitude = 0.18)
            playWarmBellBlocking(freqHz = 594.0, durationMs = 680, amplitude = 0.20)
        }
    }

    fun playGentleStopChime() {
        if (!chimesEnabled) return
        playWarmBell(freqHz = 294.0, durationMs = 520, amplitude = 0.16)
    }

    private fun playWarmBell(freqHz: Double, durationMs: Int, amplitude: Double) {
        scope.launch { playWarmBellBlocking(freqHz, durationMs, amplitude) }
    }

    private fun playWarmBellBlocking(freqHz: Double, durationMs: Int, amplitude: Double) {
        runCatching {
            val sampleRate = 22050
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (i.toDouble() / (sampleRate * 0.018)).coerceAtMost(1.0)
                val decay = exp(-5.2 * i.toDouble() / numSamples)
                val wave = sin(2.0 * PI * freqHz * t) + 0.22 * sin(2.0 * PI * (freqHz * 2.0) * t)
                val sample = (wave * amplitude * attack * decay * Short.MAX_VALUE).toInt()
                pcm[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationMs + 40).toLong())
            track.stop()
            track.release()
        }
    }

    // ==================== OFFLINE BROWN / PINK NOISE BED ====================

    fun updateNoiseBed(mode: NoiseMode, volume: Float, isSessionActive: Boolean) {
        noiseVolume = volume.coerceIn(0.05f, 0.8f)
        val desired = if (isSessionActive) mode else NoiseMode.OFF
        if (desired == activeNoiseMode && (desired == NoiseMode.OFF || noiseJob?.isActive == true)) {
            return
        }
        activeNoiseMode = desired
        noiseJob?.cancel()
        noiseJob = null

        if (desired == NoiseMode.OFF) return

        noiseJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val sampleRate = 16000
                val bufferSamples = 2048
                val minBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(bufferSamples * 2)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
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
                    .setBufferSizeInBytes(minBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                val buf = ShortArray(bufferSamples)
                var lastBrown = 0.0
                var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
                var greenLp1 = 0.0; var greenLp2 = 0.0
                var greenInPrev = 0.0; var greenHpPrev = 0.0

                while (isActive && activeNoiseMode != NoiseMode.OFF) {
                    val gain = noiseVolume * 0.45
                    for (i in buf.indices) {
                        val white = Random.nextDouble(-1.0, 1.0)
                        val sample = when (activeNoiseMode) {
                            NoiseMode.BROWN -> {
                                lastBrown = (lastBrown + 0.025 * white) / 1.025
                                lastBrown * 3.2
                            }
                            NoiseMode.PINK -> {
                                b0 = 0.997 * b0 + white * 0.029
                                b1 = 0.985 * b1 + white * 0.032
                                b2 = 0.950 * b2 + white * 0.048
                                (b0 + b1 + b2 + white * 0.08) * 1.1
                            }
                            NoiseMode.GREEN -> {
                                // 2-stage lowpass (~850 Hz) + highpass (~220 Hz) for soft midrange nature noise
                                greenLp1 += 0.25 * (white - greenLp1)
                                greenLp2 += 0.25 * (greenLp1 - greenLp2)
                                val hp = 0.92 * (greenHpPrev + greenLp2 - greenInPrev)
                                greenInPrev = greenLp2
                                greenHpPrev = hp
                                hp * 2.4
                            }
                            NoiseMode.OFF -> 0.0
                        }
                        val v = (sample * gain * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buf[i] = v.toShort()
                    }
                    track.write(buf, 0, buf.size)
                }

                track.stop()
                track.release()
            }
        }
    }

    fun stopNoiseBed() {
        activeNoiseMode = NoiseMode.OFF
        noiseJob?.cancel()
        noiseJob = null
    }

    fun stopAll() {
        stopSpeech()
        stopNoiseBed()
    }

    fun shutdown() {
        stopAll()
        piperEngine.shutdown()
    }
}
