package com.periodtrader.app

import android.app.Application
import com.periodtrader.app.audio.AndroidPeriodTraderFeedback
import com.periodtrader.app.audio.PeriodTraderFeedback
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.notifications.AndroidPeriodTraderNotifier
import com.periodtrader.app.notifications.PeriodTraderNotificationHelper
import com.periodtrader.app.notifications.PeriodTraderNotifier
import java.io.File

/** Application class holding shared repositories for simulation state, market data, and save slots. */
class PeriodTraderApplication : Application() {
    val marketRepository: MarketDataRepository by lazy {
        MarketDataRepository(this)
    }

    val saveRepository: IronmanSaveRepository by lazy {
        IronmanSaveRepository(File(filesDir, "ironman_saves"))
    }

    val notifier: PeriodTraderNotifier by lazy {
        AndroidPeriodTraderNotifier(this)
    }

    val feedback: PeriodTraderFeedback by lazy {
        AndroidPeriodTraderFeedback(this)
    }

    override fun onCreate() {
        super.onCreate()
        PeriodTraderNotificationHelper.ensureChannels(this)
    }
}
