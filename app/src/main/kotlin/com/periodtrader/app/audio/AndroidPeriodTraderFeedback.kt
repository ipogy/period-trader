package com.periodtrader.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import java.io.File
import java.util.EnumMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** Plays low-latency synthesized WAV chimes via SoundPool (with AudioTrack fallback) and tactile haptics. */
class AndroidPeriodTraderFeedback(private val appContext: Context) : PeriodTraderFeedback {
    private val executor = Executors.newSingleThreadExecutor()
    private val pcmCache = SoundCue.entries.associateWith { cue ->
        SynthWaveBuilder.buildPcmSamples(cue, SynthWaveBuilder.DEFAULT_SAMPLE_RATE)
    }
    private val soundIdByCue = EnumMap<SoundCue, Int>(SoundCue::class.java)
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    private val soundPool: SoundPool = createSoundPool()

    init {
        executor.execute { preloadCuesIntoSoundPool() }
    }

    override fun play(cue: SoundCue, enabled: Boolean) {
        if (!enabled) return
        triggerHaptic(cue)
        executor.execute { playAudioSafely(cue) }
    }

    private fun createSoundPool(): SoundPool {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        return SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(attrs)
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds.add(sampleId)
                    } else {
                        Log.w(TAG, "SoundPool load failed for id=$sampleId status=$status")
                    }
                }
            }
    }

    private fun preloadCuesIntoSoundPool() {
        runCatching {
            val sfxDir = File(appContext.cacheDir, "sfx_cues").apply { mkdirs() }
            SoundCue.entries.forEach { cue ->
                val wavFile = File(sfxDir, "cue_${cue.name.lowercase()}.wav")
                wavFile.writeBytes(SynthWaveBuilder.buildWavBytes(cue, SynthWaveBuilder.DEFAULT_SAMPLE_RATE))
                val sid = soundPool.load(wavFile.absolutePath, 1)
                if (sid > 0) soundIdByCue[cue] = sid
            }
            Log.i(TAG, "Preloaded ${soundIdByCue.size} SoundPool SFX cues")
        }.onFailure { err ->
            Log.w(TAG, "Failed preloading SoundPool cues", err)
        }
    }

    private fun playAudioSafely(cue: SoundCue) {
        if (!isMediaAudioAudible()) {
            Log.d(TAG, "Skipped audio $cue: silent mode or media volume 0")
            return
        }
        val sid = soundIdByCue[cue]
        if (sid != null && loadedSoundIds.contains(sid)) {
            val streamId = soundPool.play(sid, VOLUME_FULL, VOLUME_FULL, 1, 0, RATE_NORMAL)
            Log.d(TAG, "SoundPool play $cue sid=$sid streamId=$streamId")
            if (streamId != 0) return
        }
        Log.d(TAG, "SoundPool fallback to AudioTrack stream for $cue")
        playStreamFallbackSafely(cue)
    }

    private fun isMediaAudioAudible(): Boolean {
        val am = appContext.getSystemService(AudioManager::class.java)
        val notSilent = am == null || am.ringerMode != AudioManager.RINGER_MODE_SILENT
        val hasVol = am == null || runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 }.getOrDefault(true)
        return notSilent && hasVol
    }

    private fun triggerHaptic(cue: SoundCue) {
        val ms = when (cue) {
            SoundCue.TAP -> HAPTIC_TAP_MS
            SoundCue.QUEUE_ORDER -> HAPTIC_QUEUE_MS
            SoundCue.PROFIT_CHIME, SoundCue.CELEBRATION -> HAPTIC_WIN_MS
            SoundCue.LOSS_PULSE, SoundCue.ALERT -> HAPTIC_WARN_MS
        }
        runCatching {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            }
            if (vib?.hasVibrator() == true) {
                vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun playStreamFallbackSafely(cue: SoundCue) {
        val samples = pcmCache[cue] ?: return
        val minBuf = AudioTrack.getMinBufferSize(
            SynthWaveBuilder.DEFAULT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(MIN_STREAM_BUFFER_BYTES)
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val fmt = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SynthWaveBuilder.DEFAULT_SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(fmt)
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.playStreamAndDrain(samples)
        }.onFailure { err ->
            Log.w(TAG, "AudioTrack stream fallback failed for $cue", err)
        }
    }

    private fun AudioTrack.playStreamAndDrain(samples: ShortArray) {
        try {
            if (state != AudioTrack.STATE_INITIALIZED) return
            play()
            write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
            val tail = ShortArray(FALLBACK_SILENCE_SAMPLES)
            write(tail, 0, tail.size, AudioTrack.WRITE_BLOCKING)
            Thread.sleep(FALLBACK_DRAIN_WAIT_MS)
        } finally {
            runCatching { stop() }
            runCatching { release() }
        }
    }

    private companion object {
        const val TAG = "PeriodTraderAudio"
        const val MAX_STREAMS = 4
        const val VOLUME_FULL = 1.0f
        const val RATE_NORMAL = 1.0f
        const val MIN_STREAM_BUFFER_BYTES = 16_384
        const val FALLBACK_SILENCE_SAMPLES = 4_410
        const val FALLBACK_DRAIN_WAIT_MS = 140L
        const val HAPTIC_TAP_MS = 10L
        const val HAPTIC_QUEUE_MS = 18L
        const val HAPTIC_WIN_MS = 24L
        const val HAPTIC_WARN_MS = 32L
    }
}
