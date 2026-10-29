package com.pisa.app.core.network

import com.pisa.app.core.config.AppConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

/**
 * Builds the shared [HttpClient]. Requests use paths relative to [AppConfig.apiBaseUrl]
 * (e.g. `get("questions")`), so features never hardcode hosts.
 */
fun createHttpClient(engine: HttpClientEngine, config: AppConfig): HttpClient =
    HttpClient(engine) {
        defaultRequest { url(config.apiBaseUrl) }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                },
            )
        }
        install(Logging) { level = LogLevel.INFO }
    }

/** Shared [HttpClient] used by all features. The engine comes from the platform module. */
@Module
class NetworkModule {
    @Single
    fun httpClient(engine: HttpClientEngine, config: AppConfig): HttpClient =
        createHttpClient(engine = engine, config = config)
}
