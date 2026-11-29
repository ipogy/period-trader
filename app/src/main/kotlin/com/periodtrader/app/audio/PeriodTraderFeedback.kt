package com.periodtrader.app.audio

/** Decoupled sound and haptic dispatcher so JVM/Robolectric tests run without audio hardware. */
interface PeriodTraderFeedback {
    fun play(cue: SoundCue, enabled: Boolean)
}

/** No-op feedback implementation for headless unit and Robolectric tests. */
object NoOpPeriodTraderFeedback : PeriodTraderFeedback {
    override fun play(cue: SoundCue, enabled: Boolean) = Unit
}
