package com.pisa.app.feature.greeting.data.remote

import com.pisa.app.core.config.AppConfig
import com.pisa.app.core.network.createHttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KtorGreetingRemoteDataSourceTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun dataSource(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): KtorGreetingRemoteDataSource {
        val engine = MockEngine { request ->
            requests += request
            handler(request)
        }
        return KtorGreetingRemoteDataSource(createHttpClient(engine, AppConfig(apiBaseUrl = "https://test.example/api/")))
    }

    @Test
    fun `fetchGreeting GETs the endpoint relative to the base URL`() = runTest {
        // Given
        val dataSource = dataSource {
            respond("""{"message":"Hallo"}""", headers = headersOf(HttpHeaders.ContentType, "application/json"))
        }

        // When
        val result = dataSource.fetchGreeting()

        // Then
        assertEquals(HttpMethod.Get, requests.single().method)
        assertEquals("https://test.example/api/greeting", requests.single().url.toString())
        assertEquals(GreetingDto("Hallo"), result)
    }

    @Test
    fun `pushGreeting PUTs the greeting as JSON`() = runTest {
        // Given
        val dataSource = dataSource { respond("") }

        // When
        dataSource.pushGreeting(GreetingDto("Servus"))

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("https://test.example/api/greeting", request.url.toString())
        assertEquals("""{"message":"Servus"}""", (request.body as TextContent).text)
    }
}
