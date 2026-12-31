package com.example.audio

import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileOutputStream

enum class PiperVoice(
    val id: String,
    val displayName: String,
    val accent: String,
    val description: String,
    val assetDir: String,
    val onnxFile: String,
    val speakerId: Int,
    val noiseScale: Float,
    val noiseScaleW: Float,
    val licenseLabel: String
) {
    ALBA(
        id = "alba",
        displayName = "Alba (Medium)",
        accent = "English (GB · Scottish)",
        description = "Warm, gentle, and unhurried feminine voice",
        assetDir = "piper/en_GB-alba-medium",
        onnxFile = "en_GB-alba-medium.onnx",
        speakerId = 0,
        noiseScale = 0.5f,
        noiseScaleW = 0.333f,
        licenseLabel = "CC BY 4.0"
    ),
    EOIN(
        id = "eoin",
        displayName = "Eoin (Medium)",
        accent = "English (GB · VCTK p245)",
        description = "Calm, grounded, and clear masculine voice",
        assetDir = "piper/en_GB-vctk-medium",
        onnxFile = "en_GB-vctk-medium.onnx",
        speakerId = 97,
        noiseScale = 0.333f,
        noiseScaleW = 0.5f,
        licenseLabel = "CC BY 4.0"
    );

    companion object {
        fun fromId(id: String): PiperVoice = when (id.lowercase()) {
            "eoin", "alan" -> EOIN
            else -> ALBA
        }
    }
}

sealed interface PiperStatus {
    data object Idle : PiperStatus
    data class Loading(val voice: PiperVoice) : PiperStatus
    data class Ready(val voice: PiperVoice) : PiperStatus
    data class Error(
        val voice: PiperVoice,
        val message: String,
        val failedText: String? = null
    ) : PiperStatus
}

/**
 * 100% offline neural TTS powered exclusively by bundled Sherpa-ONNX (Apache-2.0) +
 * Piper VITS models (CC BY 4.0): Alba Medium & Eoin Medium (VCTK speaker p245 / sid 97).
 *
 * Uses a single shared espeak-ng-data directory extracted once to internal storage,
 * while reading the uncompressed .onnx weights directly from APK assets.
 * Never falls back to any system or third-party voice bank.
 */
class PiperVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val engineMutex = Mutex()

    private var tts: OfflineTts? = null
    private var loadedVoice: PiperVoice? = null
    private var espeakDataDir: String? = null

    private var speakJob: Job? = null
    @Volatile
    private var activeTrack: AudioTrack? = null
    @Volatile
    var volume: Float = 1.0f

    private val _status = MutableStateFlow<PiperStatus>(PiperStatus.Idle)
    val status: StateFlow<PiperStatus> = _status.asStateFlow()

    fun preload(voice: PiperVoice) {
        scope.launch {
            ensureLoaded(voice)
        }
    }

    fun speak(
        text: String,
        voice: PiperVoice,
        speed: Float,
        flush: Boolean = true,
        onError: ((failedText: String, message: String) -> Unit)? = null
    ) {
        if (text.isBlank()) return
        if (flush) {
            stop()
        }
        val previous = speakJob
        speakJob = scope.launch {
            if (!flush) {
                previous?.join()
            }
            if (!isActive) return@launch

            val engine = ensureLoaded(voice, failedText = text)
            if (engine == null) {
                val msg = (_status.value as? PiperStatus.Error)?.message
                    ?: "Could not load ${voice.displayName}"
                onError?.invoke(text, msg)
                return@launch
            }
            if (!isActive) return@launch

            val generated = runCatching {
                engineMutex.withLock {
                    engine.generate(
                        text = text,
                        sid = voice.speakerId,
                        speed = speed.coerceIn(0.6f, 1.4f)
                    )
                }
            }.getOrElse { err ->
                val msg = err.message?.takeIf { it.isNotBlank() } ?: "Synthesis failed"
                _status.value = PiperStatus.Error(voice, msg, failedText = text)
                onError?.invoke(text, msg)
                return@launch
            }

            if (!isActive || generated.samples.isEmpty()) {
                if (isActive) {
                    val msg = "No audio produced by ${voice.displayName}"
                    _status.value = PiperStatus.Error(voice, msg, failedText = text)
                    onError?.invoke(text, msg)
                }
                return@launch
            }
            playSamples(generated.samples, generated.sampleRate)
        }
    }

    private fun playSamples(samples: FloatArray, sampleRate: Int) {
        val vol = volume.coerceIn(0f, 1f)
        val pcm = ShortArray(samples.size) { idx ->
            val clamped = (samples[idx] * vol).coerceIn(-1f, 1f)
            (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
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
        }.getOrNull() ?: return

        activeTrack = track
        runCatching {
            track.play()
            var offset = 0
            val chunk = 2048
            while (offset < pcm.size && activeTrack === track) {
                val len = minOf(chunk, pcm.size - offset)
                val written = track.write(pcm, offset, len)
                if (written <= 0) break
                offset += written
            }
        }
        runCatching {
            track.stop()
            track.release()
        }
        if (activeTrack === track) {
            activeTrack = null
        }
    }

    private suspend fun ensureLoaded(
        voice: PiperVoice,
        failedText: String? = null
    ): OfflineTts? = engineMutex.withLock {
        if (loadedVoice == voice && tts != null) {
            return@withLock tts
        }
        _status.value = PiperStatus.Loading(voice)
        runCatching {
            val dataDir = ensureEspeakDataCopied()
            tts?.release()
            tts = null
            loadedVoice = null

            val vitsConfig = OfflineTtsVitsModelConfig(
                model = "${voice.assetDir}/${voice.onnxFile}",
                lexicon = "",
                tokens = "${voice.assetDir}/tokens.txt",
                dataDir = dataDir,
                dictDir = "",
                noiseScale = voice.noiseScale,
                noiseScaleW = voice.noiseScaleW,
                lengthScale = 1.0f
            )
            val modelConfig = OfflineTtsModelConfig(
                vits = vitsConfig,
                numThreads = 2,
                debug = false,
                provider = "cpu"
            )
            val config = OfflineTtsConfig(
                model = modelConfig,
                ruleFsts = "",
                ruleFars = "",
                maxNumSentences = 2,
                silenceScale = 0.25f
            )
            val created = OfflineTts(assetManager = appContext.assets, config = config)
            tts = created
            loadedVoice = voice
            _status.value = PiperStatus.Ready(voice)
            created
        }.getOrElse { err ->
            val msg = err.message?.takeIf { it.isNotBlank() } ?: "Could not load ${voice.displayName}"
            _status.value = PiperStatus.Error(voice, msg, failedText = failedText)
            null
        }
    }

    private fun ensureEspeakDataCopied(): String {
        espeakDataDir?.let { cached ->
            if (File(cached, "phontab").exists()) return cached
        }
        val targetRoot = File(appContext.filesDir, "piper")
        val targetDir = File(targetRoot, "espeak-ng-data")
        val marker = File(targetDir, ".ready_v2")
        if (marker.exists() && File(targetDir, "phontab").exists()) {
            espeakDataDir = targetDir.absolutePath
            return targetDir.absolutePath
        }
        if (targetDir.exists()) {
            targetDir.deleteRecursively()
        }
        copyAssetTree(appContext.assets, "piper/espeak-ng-data", targetDir)
        marker.parentFile?.mkdirs()
        marker.writeText("ok")
        espeakDataDir = targetDir.absolutePath
        return targetDir.absolutePath
    }

    private fun copyAssetTree(assets: AssetManager, assetPath: String, dest: File) {
        val children = assets.list(assetPath)
        if (children.isNullOrEmpty()) {
            dest.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
        } else {
            dest.mkdirs()
            for (child in children) {
                copyAssetTree(assets, "$assetPath/$child", File(dest, child))
            }
        }
    }

    fun stop() {
        speakJob?.cancel()
        speakJob = null
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
    }

    fun shutdown() {
        stop()
        scope.launch {
            engineMutex.withLock {
                runCatching { tts?.release() }
                tts = null
                loadedVoice = null
            }
        }
    }
}
