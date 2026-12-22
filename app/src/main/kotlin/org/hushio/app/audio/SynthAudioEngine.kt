package org.hushio.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.hushio.app.prefs.HushioPrefs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class NoiseColorMode(val index: Int) {
    White(0),
    Pink(1),
    Brown(2),
    Blue(3),
    Violet(4);

    companion object {
        fun fromIndex(index: Int): NoiseColorMode = entries.firstOrNull { it.index == index } ?: Pink
    }
}

enum class BinauralPreset(val index: Int, val beatHz: Double) {
    Delta(0, 2.5),
    Theta(1, 6.0),
    Alpha(2, 10.0),
    Beta(3, 16.0);

    companion object {
        fun fromIndex(index: Int): BinauralPreset = entries.firstOrNull { it.index == index } ?: Delta
    }
}

/**
 * Zero-asset realtime AudioTrack synthesizer providing:
 * 1) Seamless algorithmic colored noise with a 6-band biquad EQ (Chroma Doze style).
 * 2) Stereo binaural beats (Delta/Theta/Alpha/Beta, Moodist/Metiq style).
 */
class SynthAudioEngine private constructor(context: Context) {

    private val prefs = HushioPrefs(context.applicationContext)

    @Volatile
    var onAnyStateChanged: (() -> Unit)? = null

    @Volatile
    private var globalScale = 1f

    private val _noisePlaying = MutableStateFlow(false)
    val noisePlaying: StateFlow<Boolean> = _noisePlaying.asStateFlow()

    private val _noiseMode = MutableStateFlow(NoiseColorMode.fromIndex(prefs.noiseModeIndex))
    val noiseMode: StateFlow<NoiseColorMode> = _noiseMode.asStateFlow()

    private val _noiseVolume = MutableStateFlow(prefs.noiseVolume)
    val noiseVolume: StateFlow<Float> = _noiseVolume.asStateFlow()

    private val _noiseEqBands = MutableStateFlow(loadEqBands(prefs.noiseEqCsv))
    val noiseEqBands: StateFlow<List<Float>> = _noiseEqBands.asStateFlow()

    private val _binauralPlaying = MutableStateFlow(false)
    val binauralPlaying: StateFlow<Boolean> = _binauralPlaying.asStateFlow()

    private val _binauralPreset = MutableStateFlow(BinauralPreset.fromIndex(prefs.binauralPresetIndex))
    val binauralPreset: StateFlow<BinauralPreset> = _binauralPreset.asStateFlow()

    private val _binauralCarrierHz = MutableStateFlow(prefs.binauralCarrierHz)
    val binauralCarrierHz: StateFlow<Float> = _binauralCarrierHz.asStateFlow()

    private val _binauralVolume = MutableStateFlow(prefs.binauralVolume)
    val binauralVolume: StateFlow<Float> = _binauralVolume.asStateFlow()

    @Volatile
    private var noiseThread: Thread? = null

    @Volatile
    private var noiseStopFlag = false

    @Volatile
    private var noiseTargetVol = prefs.noiseVolume

    @Volatile
    private var noiseTargetMode = NoiseColorMode.fromIndex(prefs.noiseModeIndex)

    @Volatile
    private var noiseEqSnapshot: FloatArray = loadEqBands(prefs.noiseEqCsv).toFloatArray()

    @Volatile
    private var noiseEqDirty = true

    @Volatile
    private var binauralThread: Thread? = null

    @Volatile
    private var binauralStopFlag = false

    @Volatile
    private var binauralTargetVol = prefs.binauralVolume

    @Volatile
    private var binauralTargetPreset = BinauralPreset.fromIndex(prefs.binauralPresetIndex)

    @Volatile
    private var binauralTargetCarrier = prefs.binauralCarrierHz

    val activeCount: Int
        get() = (if (_noisePlaying.value) 1 else 0) + (if (_binauralPlaying.value) 1 else 0)

    fun setGlobalScale(scale: Float) {
        globalScale = scale.coerceIn(0f, 1f)
    }

    fun toggleNoise() {
        if (_noisePlaying.value) stopNoise() else startNoise()
    }

    fun startNoise() {
        if (_noisePlaying.value) return
        noiseStopFlag = false
        noiseEqDirty = true
        _noisePlaying.value = true
        val thread = Thread({ runNoiseLoop() }, "hushio-noise-synth").apply {
            priority = Thread.NORM_PRIORITY + 1
            isDaemon = true
        }
        noiseThread = thread
        thread.start()
        onAnyStateChanged?.invoke()
    }

    fun stopNoise() {
        noiseStopFlag = true
        noiseThread = null
        if (_noisePlaying.value) {
            _noisePlaying.value = false
            onAnyStateChanged?.invoke()
        }
    }

    fun setNoiseMode(mode: NoiseColorMode) {
        prefs.noiseModeIndex = mode.index
        _noiseMode.value = mode
        noiseTargetMode = mode
    }

    fun setNoiseVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.noiseVolume = clamped
        _noiseVolume.value = clamped
        noiseTargetVol = clamped
    }

    fun setNoiseEqBand(index: Int, value: Float) {
        if (index !in 0 until EQ_BAND_COUNT) return
        val clamped = value.coerceIn(0f, 1f)
        val updated = _noiseEqBands.value.toMutableList().apply { this[index] = clamped }
        _noiseEqBands.value = updated
        noiseEqSnapshot = updated.toFloatArray()
        noiseEqDirty = true
        prefs.noiseEqCsv = updated.joinToString(",") { "%.3f".format(it) }
    }

    fun resetNoiseEq() {
        val flat = List(EQ_BAND_COUNT) { 0.5f }
        _noiseEqBands.value = flat
        noiseEqSnapshot = flat.toFloatArray()
        noiseEqDirty = true
        prefs.noiseEqCsv = ""
    }

    fun toggleBinaural() {
        if (_binauralPlaying.value) stopBinaural() else startBinaural()
    }

    fun startBinaural() {
        if (_binauralPlaying.value) return
        binauralStopFlag = false
        _binauralPlaying.value = true
        val thread = Thread({ runBinauralLoop() }, "hushio-binaural-synth").apply {
            priority = Thread.NORM_PRIORITY + 1
            isDaemon = true
        }
        binauralThread = thread
        thread.start()
        onAnyStateChanged?.invoke()
    }

    fun stopBinaural() {
        binauralStopFlag = true
        binauralThread = null
        if (_binauralPlaying.value) {
            _binauralPlaying.value = false
            onAnyStateChanged?.invoke()
        }
    }

    fun setBinauralPreset(preset: BinauralPreset) {
        prefs.binauralPresetIndex = preset.index
        _binauralPreset.value = preset
        binauralTargetPreset = preset
    }

    fun setBinauralCarrierHz(hz: Float) {
        val clamped = hz.coerceIn(120f, 360f)
        prefs.binauralCarrierHz = clamped
        _binauralCarrierHz.value = clamped
        binauralTargetCarrier = clamped
    }

    fun setBinauralVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.binauralVolume = clamped
        _binauralVolume.value = clamped
        binauralTargetVol = clamped
    }

    fun stopAll() {
        stopNoise()
        stopBinaural()
    }

    private fun runNoiseLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(BUFFER_FRAMES * 2)
        val track = createTrack(AudioFormat.CHANNEL_OUT_MONO, minBuf) ?: run {
            _noisePlaying.value = false
            onAnyStateChanged?.invoke()
            return
        }
        val pcm = ShortArray(BUFFER_FRAMES)
        val filters = Array(EQ_BAND_COUNT) { BiquadFilter() }
        val rng = Random(System.nanoTime())

        // Paul Kellet pink noise state.
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        var b3 = 0.0
        var b4 = 0.0
        var b5 = 0.0
        var b6 = 0.0
        // Brown / Blue / Violet filter states.
        var brownState = 0.0
        var prevWhite = 0.0
        var prevBlue = 0.0

        var env = 0.0
        var smoothGain = noiseTargetVol * globalScale.toDouble()
        try {
            track.play()
            while (true) {
                if (noiseEqDirty) {
                    val eq = noiseEqSnapshot
                    for (i in 0 until EQ_BAND_COUNT) {
                        val db = (eq[i] - 0.5f) * 24f // -12 dB .. +12 dB
                        filters[i].configurePeaking(EQ_FREQUENCIES[i], SAMPLE_RATE.toDouble(), EQ_Q, db.toDouble())
                    }
                    noiseEqDirty = false
                }
                val mode = noiseTargetMode
                val targetGain = (noiseTargetVol * globalScale).toDouble()
                val stopping = noiseStopFlag

                for (i in pcm.indices) {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    var sample = when (mode) {
                        NoiseColorMode.White -> white * 0.48
                        NoiseColorMode.Pink -> {
                            b0 = 0.99886 * b0 + white * 0.0555179
                            b1 = 0.99332 * b1 + white * 0.0750759
                            b2 = 0.96900 * b2 + white * 0.1538520
                            b3 = 0.86650 * b3 + white * 0.3104856
                            b4 = 0.55000 * b4 + white * 0.5329522
                            b5 = -0.7616 * b5 - white * 0.0168980
                            val p = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
                            b6 = white * 0.115926
                            p * 0.11
                        }
                        NoiseColorMode.Brown -> {
                            brownState = (brownState + 0.025 * white) / 1.025
                            brownState * 2.8
                        }
                        NoiseColorMode.Blue -> {
                            val blue = (white - prevWhite) * 0.5
                            prevWhite = white
                            blue * 0.55
                        }
                        NoiseColorMode.Violet -> {
                            val blue = (white - prevWhite) * 0.5
                            val violet = (blue - prevBlue) * 0.5
                            prevWhite = white
                            prevBlue = blue
                            violet * 0.72
                        }
                    }
                    // Apply 6-band biquad EQ in series.
                    for (band in 0 until EQ_BAND_COUNT) {
                        sample = filters[band].process(sample)
                    }
                    // Smooth gain + fade-in / fade-out envelope (prevents clicks).
                    smoothGain += (targetGain - smoothGain) * 0.0025
                    val envTarget = if (stopping) 0.0 else 1.0
                    env += (envTarget - env) * if (stopping) 0.0022 else 0.0004
                    val out = tanh(sample * smoothGain * env * 1.15)
                    pcm[i] = (out * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                track.write(pcm, 0, pcm.size)
                if (stopping && env < 0.002) break
            }
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun runBinauralLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(BUFFER_FRAMES * 4)
        val track = createTrack(AudioFormat.CHANNEL_OUT_STEREO, minBuf) ?: run {
            _binauralPlaying.value = false
            onAnyStateChanged?.invoke()
            return
        }
        val pcm = ShortArray(BUFFER_FRAMES * 2)
        var phaseL = 0.0
        var phaseR = 0.0
        var smoothCarrier = binauralTargetCarrier.toDouble()
        var smoothBeat = binauralTargetPreset.beatHz
        var smoothGain = binauralTargetVol * globalScale.toDouble()
        var env = 0.0
        val twoPiOverSr = (2.0 * PI) / SAMPLE_RATE.toDouble()
        try {
            track.play()
            while (true) {
                val targetCarrier = binauralTargetCarrier.toDouble()
                val targetBeat = binauralTargetPreset.beatHz
                val targetGain = (binauralTargetVol * globalScale).toDouble()
                val stopping = binauralStopFlag

                for (i in 0 until BUFFER_FRAMES) {
                    smoothCarrier += (targetCarrier - smoothCarrier) * 0.002
                    smoothBeat += (targetBeat - smoothBeat) * 0.002
                    smoothGain += (targetGain - smoothGain) * 0.0025
                    val envTarget = if (stopping) 0.0 else 1.0
                    env += (envTarget - env) * if (stopping) 0.0022 else 0.0005

                    val amp = smoothGain * env * 0.42
                    val left = (sin(phaseL) * amp * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    val right = (sin(phaseR) * amp * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    pcm[i * 2] = left
                    pcm[i * 2 + 1] = right

                    phaseL += twoPiOverSr * smoothCarrier
                    phaseR += twoPiOverSr * (smoothCarrier + smoothBeat)
                    if (phaseL >= 2.0 * PI) phaseL -= 2.0 * PI
                    if (phaseR >= 2.0 * PI) phaseR -= 2.0 * PI
                }
                track.write(pcm, 0, pcm.size)
                if (stopping && env < 0.002) break
            }
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun createTrack(channelMask: Int, bufferBytes: Int): AudioTrack? = try {
        AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(channelMask)
                    .build(),
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    } catch (_: Exception) {
        null
    }

    private class BiquadFilter {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        fun configurePeaking(freqHz: Double, sampleRate: Double, q: Double, gainDb: Double) {
            if (kotlin.math.abs(gainDb) < 0.05) {
                b0 = 1.0
                b1 = 0.0
                b2 = 0.0
                a1 = 0.0
                a2 = 0.0
                return
            }
            val a = 10.0.pow(gainDb / 40.0)
            val omega = 2.0 * PI * freqHz / sampleRate
            val sn = sin(omega)
            val cs = cos(omega)
            val alpha = sn / (2.0 * q)
            val invA0 = 1.0 / (1.0 + alpha / a)
            b0 = (1.0 + alpha * a) * invA0
            b1 = (-2.0 * cs) * invA0
            b2 = (1.0 - alpha * a) * invA0
            a1 = (-2.0 * cs) * invA0
            a2 = (1.0 - alpha / a) * invA0
        }

        fun process(x0: Double): Double {
            val y0 = b0 * x0 + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            return y0
        }
    }

    companion object {
        const val EQ_BAND_COUNT = 6
        val EQ_FREQUENCIES = doubleArrayOf(125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0)
        val EQ_LABELS = listOf("125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz")
        private const val EQ_Q = 1.2
        private const val SAMPLE_RATE = 44100
        private const val BUFFER_FRAMES = 1024

        private fun loadEqBands(csv: String): List<Float> {
            if (csv.isBlank()) return List(EQ_BAND_COUNT) { 0.5f }
            val parts = csv.split(',').mapNotNull { it.toFloatOrNull()?.coerceIn(0f, 1f) }
            return if (parts.size == EQ_BAND_COUNT) parts else List(EQ_BAND_COUNT) { 0.5f }
        }

        @Volatile
        private var instance: SynthAudioEngine? = null

        fun getInstance(context: Context): SynthAudioEngine =
            instance ?: synchronized(this) {
                instance ?: SynthAudioEngine(context).also { instance = it }
            }
    }
}
