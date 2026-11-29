package com.periodtrader.app.audio

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/** Synthesizes clean polyphonic 16-bit PCM chimes and WAV payloads without external asset files. */
internal object SynthWaveBuilder {
    const val DEFAULT_SAMPLE_RATE = 44_100
    private const val MS_PER_SEC = 1000.0
    private const val MAX_AMP = 26_500.0
    private const val TAP_HZ_A = 932.33
    private const val TAP_HZ_B = 1244.51
    private const val QUEUE_E5 = 659.25
    private const val QUEUE_B5 = 987.77
    private const val C5 = 523.25
    private const val E5 = 659.25
    private const val G5 = 783.99
    private const val C6 = 1046.50
    private const val G4 = 392.00
    private const val D4 = 293.66
    private const val D4_FLAT = 277.18
    private const val A4 = 440.0
    private const val HARMONIC_MIX = 0.25
    private const val DECAY_RATE = 3.2
    private const val FADE_EDGE = 0.008
    private const val TAIL_PAD_MS = 45
    private const val SOFT_CLIP_KNEE = 0.85
    private const val RIFF_PREFIX_BYTES = 8
    private const val WAV_HEADER_EXTRA_BYTES = 36
    private const val PCM_SUBCHUNK_SIZE = 16
    private const val PCM_FORMAT = 1
    private const val MONO_CHANNELS = 1
    private const val BITS_PER_SAMPLE = 16
    private const val BYTES_PER_SAMPLE = 2
    private const val BYTE_MASK = 0xFF
    private const val SHIFT_8 = 8
    private const val SHIFT_16 = 16
    private const val SHIFT_24 = 24

    private data class ToneStep(val freqHz: Double, val startMs: Int, val durationMs: Int, val gain: Double)

    private val CUE_STEPS: Map<SoundCue, List<ToneStep>> = mapOf(
        SoundCue.TAP to listOf(
            ToneStep(TAP_HZ_A, 0, 55, 0.72),
            ToneStep(TAP_HZ_B, 28, 70, 0.65)
        ),
        SoundCue.QUEUE_ORDER to listOf(
            ToneStep(QUEUE_E5, 0, 100, 0.76),
            ToneStep(QUEUE_B5, 65, 145, 0.82)
        ),
        SoundCue.PROFIT_CHIME to listOf(
            ToneStep(C5, 0, 130, 0.68),
            ToneStep(E5, 75, 140, 0.72),
            ToneStep(G5, 150, 160, 0.76),
            ToneStep(C6, 225, 220, 0.84)
        ),
        SoundCue.LOSS_PULSE to listOf(
            ToneStep(G4, 0, 140, 0.78),
            ToneStep(D4, 110, 200, 0.82)
        ),
        SoundCue.CELEBRATION to listOf(
            ToneStep(C5, 0, 160, 0.66),
            ToneStep(E5, 85, 185, 0.72),
            ToneStep(G5, 170, 210, 0.76),
            ToneStep(C6, 255, 310, 0.88)
        ),
        SoundCue.ALERT to listOf(
            ToneStep(A4, 0, 110, 0.82),
            ToneStep(D4_FLAT, 120, 175, 0.84)
        )
    )

    fun buildPcmSamples(cue: SoundCue, sampleRate: Int = DEFAULT_SAMPLE_RATE): ShortArray {
        val steps = CUE_STEPS.getValue(cue)
        val totalMs = steps.maxOf { it.startMs + it.durationMs } + TAIL_PAD_MS
        val totalSamples = ((totalMs / MS_PER_SEC) * sampleRate).toInt().coerceAtLeast(1)
        val accum = DoubleArray(totalSamples)
        steps.forEach { step -> mixStep(accum, step, sampleRate) }
        return ShortArray(totalSamples) { i ->
            val limited = softLimit(accum[i]).coerceIn(-1.0, 1.0)
            (limited * Short.MAX_VALUE).roundToInt().toShort()
        }
    }

    fun buildWavBytes(cue: SoundCue, sampleRate: Int = DEFAULT_SAMPLE_RATE): ByteArray {
        val samples = buildPcmSamples(cue, sampleRate)
        val dataSize = samples.size * BYTES_PER_SAMPLE
        val byteRate = sampleRate * MONO_CHANNELS * BYTES_PER_SAMPLE
        val out = ByteArrayOutputStream(WAV_HEADER_EXTRA_BYTES + RIFF_PREFIX_BYTES + dataSize)
        writeAscii(out, "RIFF")
        writeIntLe(out, WAV_HEADER_EXTRA_BYTES + dataSize)
        writeAscii(out, "WAVE")
        writeAscii(out, "fmt ")
        writeIntLe(out, PCM_SUBCHUNK_SIZE)
        writeShortLe(out, PCM_FORMAT)
        writeShortLe(out, MONO_CHANNELS)
        writeIntLe(out, sampleRate)
        writeIntLe(out, byteRate)
        writeShortLe(out, MONO_CHANNELS * BYTES_PER_SAMPLE)
        writeShortLe(out, BITS_PER_SAMPLE)
        writeAscii(out, "data")
        writeIntLe(out, dataSize)
        samples.forEach { sample -> writeShortLe(out, sample.toInt()) }
        return out.toByteArray()
    }

    private fun mixStep(accum: DoubleArray, step: ToneStep, sampleRate: Int) {
        val startIdx = ((step.startMs / MS_PER_SEC) * sampleRate).toInt()
        val len = ((step.durationMs / MS_PER_SEC) * sampleRate).toInt().coerceAtLeast(1)
        val endIdx = (startIdx + len).coerceAtMost(accum.size)
        val scale = (MAX_AMP / Short.MAX_VALUE) * step.gain
        val attackSamples = (FADE_EDGE * sampleRate).toInt().coerceAtLeast(1)
        for (i in startIdx until endIdx) {
            val local = i - startIdx
            val t = local.toDouble() / sampleRate
            val normT = local.toDouble() / len
            val env = (if (local < attackSamples) local.toDouble() / attackSamples else 1.0) *
                exp(-DECAY_RATE * normT)
            val wave = sin(2.0 * PI * step.freqHz * t) +
                HARMONIC_MIX * sin(2.0 * PI * (step.freqHz * 2.0) * t)
            accum[i] += wave * env * scale
        }
    }

    private fun softLimit(x: Double): Double = if (abs(x) <= SOFT_CLIP_KNEE) x else tanh(x)

    private fun writeAscii(out: ByteArrayOutputStream, text: String) {
        text.forEach { ch -> out.write(ch.code and BYTE_MASK) }
    }

    private fun writeIntLe(out: ByteArrayOutputStream, v: Int) {
        out.write(v and BYTE_MASK)
        out.write((v ushr SHIFT_8) and BYTE_MASK)
        out.write((v ushr SHIFT_16) and BYTE_MASK)
        out.write((v ushr SHIFT_24) and BYTE_MASK)
    }

    private fun writeShortLe(out: ByteArrayOutputStream, v: Int) {
        out.write(v and BYTE_MASK)
        out.write((v ushr SHIFT_8) and BYTE_MASK)
    }
}
