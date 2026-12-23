package com.pisa.app.core.config

import com.pisa.app.BuildKonfig
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/** Exposes the generated [BuildKonfig] values as an injectable [AppConfig]. */
@Module
class ConfigModule {
    @Single
    fun appConfig(): AppConfig = AppConfig(apiBaseUrl = BuildKonfig.API_BASE_URL, apiKey = BuildKonfig.API_KEY)
}
