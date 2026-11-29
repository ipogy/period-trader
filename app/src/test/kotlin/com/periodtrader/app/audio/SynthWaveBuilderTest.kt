package com.periodtrader.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SynthWaveBuilderTest {
    @Test
    fun buildPcmSamples_generatesStrongAudibleBoundedWaveformsForAllCues() {
        SoundCue.entries.forEach { cue ->
            val samples = SynthWaveBuilder.buildPcmSamples(cue)
            assertTrue("Expected samples for $cue", samples.isNotEmpty())
            val peak = samples.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Expected strong audible peak for $cue, was $peak", peak in MIN_PEAK..Short.MAX_VALUE)
        }
    }

    @Test
    fun buildWavBytes_createsValidPcm16MonoRiffWav() {
        SoundCue.entries.forEach { cue ->
            val pcm = SynthWaveBuilder.buildPcmSamples(cue)
            val wav = SynthWaveBuilder.buildWavBytes(cue)
            assertEquals("WAV byte count mismatch for $cue", WAV_HEADER_BYTES + pcm.size * 2, wav.size)
            assertEquals("RIFF", String(wav, 0, RIFF_MAGIC_LEN, Charsets.US_ASCII))
            assertEquals("WAVE", String(wav, WAVE_MAGIC_OFFSET, RIFF_MAGIC_LEN, Charsets.US_ASCII))
        }
    }

    private companion object {
        const val MIN_PEAK = 8_000
        const val WAV_HEADER_BYTES = 44
        const val RIFF_MAGIC_LEN = 4
        const val WAVE_MAGIC_OFFSET = 8
    }
}
