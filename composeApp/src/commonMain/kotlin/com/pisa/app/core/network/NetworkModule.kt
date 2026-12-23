package com.pisa.app.core.network

import com.pisa.app.core.auth.AccessTokenProvider
import com.pisa.app.core.auth.AccessTokenProvider.RefreshResult
import com.pisa.app.core.auth.RefreshRequestDto
import com.pisa.app.core.auth.SessionStore
import com.pisa.app.core.auth.TokenResponseDto
import com.pisa.app.core.auth.toSession
import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.util.AppLog
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import kotlin.time.Clock

/**
 * Path segment of the Supabase REST API (PostgREST); requests to it are sent with the user's token.
 * Matched without a leading slash: depending on when the plugin runs, the path may still be relative.
 */
private const val REST_PATH_SEGMENT = "rest/v1/"

/**
 * Adds `Authorization: Bearer <access token>` to REST requests while a user is signed in; without a
 * session only the `apikey` header goes out, which acts as the anonymous role.
 */
private class SessionAuthConfig {
    lateinit var tokens: AccessTokenProvider
}

private val SessionAuth = createClientPlugin("SessionAuth", ::SessionAuthConfig) {
    val tokens = pluginConfig.tokens
    onRequest { request, _ ->
        if (request.url.encodedPath.contains(REST_PATH_SEGMENT)) {
            tokens.validAccessToken()?.let { request.bearerAuth(it) }
        }
    }
}

/**
 * Builds the shared [HttpClient]. Requests use paths relative to [AppConfig.apiBaseUrl]
 * (e.g. `get("rest/v1/questions")`), so features never hardcode hosts. Every request carries the
 * public `apikey`; REST requests also carry the signed-in user's token (see [SessionAuth]).
 */
fun createHttpClient(
    engine: HttpClientEngine,
    config: AppConfig,
    sessionStore: SessionStore? = null,
    clock: Clock = Clock.System,
): HttpClient {
    lateinit var client: HttpClient
    client = HttpClient(engine) {
        defaultRequest {
            url(config.apiBaseUrl)
            header(API_KEY_HEADER, config.apiKey)
        }
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                },
            )
        }
        install(Logging) { level = LogLevel.INFO }
        if (sessionStore != null) {
            install(SessionAuth) {
                tokens = AccessTokenProvider(sessionStore, clock) { session ->
                    // `client` is assigned by the time the first request (and so a refresh) happens.
                    val response = client.post("auth/v1/token") {
                        parameter("grant_type", "refresh_token")
                        contentType(ContentType.Application.Json)
                        setBody(RefreshRequestDto(session.refreshToken))
                    }
                    when {
                        response.status.isSuccess() -> RefreshResult.Refreshed(response.body<TokenResponseDto>().toSession())
                        response.status == HttpStatusCode.BadRequest ||
                            response.status == HttpStatusCode.Unauthorized ||
                            response.status == HttpStatusCode.Forbidden -> {
                            // The error body names the reason (e.g. refresh_token_already_used); it holds no secrets.
                            AppLog.warn("Session", "refresh request answered ${response.status}: ${response.bodyAsText()}")
                            RefreshResult.Rejected
                        }
                        else -> {
                            AppLog.warn("Session", "refresh request answered ${response.status}")
                            RefreshResult.Unavailable
                        }
                    }
                }
            }
        }
    }
    return client
}

private const val API_KEY_HEADER = "apikey"

/** Shared [HttpClient] used by all features. The engine comes from the platform module. */
@Module
class NetworkModule {
    @Single
    fun httpClient(
        engine: HttpClientEngine,
        config: AppConfig,
        sessionStore: SessionStore,
        clock: Clock,
    ): HttpClient = createHttpClient(engine = engine, config = config, sessionStore = sessionStore, clock = clock)
}
