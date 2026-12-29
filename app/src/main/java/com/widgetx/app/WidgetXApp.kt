package com.widgetx.app

import android.app.Application
import com.widgetx.ai.AiCredentialStore
import com.widgetx.ai.AiWidgetDesignerClient
import com.widgetx.ai.HttpAiWidgetDesignerClient
import com.widgetx.core.database.WidgetXDatabase
import com.widgetx.core.database.prefs.WidgetXPreferences
import com.widgetx.data.external.ExternalDataCache
import com.widgetx.data.external.MarketFeedProvider
import com.widgetx.data.external.OpenMeteoWeatherProvider
import com.widgetx.data.system.SystemTelemetryProvider
import com.widgetx.host.WidgetRefreshWorker

class WidgetXApp : Application() {
    lateinit var preferences: WidgetXPreferences
        private set
    lateinit var database: WidgetXDatabase
        private set
    lateinit var telemetryProvider: SystemTelemetryProvider
        private set
    lateinit var externalDataCache: ExternalDataCache
        private set
    lateinit var weatherProvider: OpenMeteoWeatherProvider
        private set
    lateinit var marketProvider: MarketFeedProvider
        private set
    lateinit var aiCredentialStore: AiCredentialStore
        private set
    lateinit var aiDesignerClient: AiWidgetDesignerClient
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = WidgetXPreferences(this)
        database = WidgetXDatabase.getInstance(this)
        telemetryProvider = SystemTelemetryProvider(this)
        externalDataCache = ExternalDataCache(this)
        weatherProvider = OpenMeteoWeatherProvider(externalDataCache)
        marketProvider = MarketFeedProvider(externalDataCache)
        aiCredentialStore = AiCredentialStore(this)
        aiDesignerClient = HttpAiWidgetDesignerClient(aiCredentialStore)
        WidgetRefreshWorker.schedule(this, intervalMinutes = 30)
    }
}
