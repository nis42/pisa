package com.pisa.app.feature.greeting.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

/** Backend access for greetings. Only the repository talks to it. */
interface GreetingRemoteDataSource {
    suspend fun fetchGreeting(): GreetingDto
    suspend fun pushGreeting(greeting: GreetingDto)
}

class KtorGreetingRemoteDataSource(
    private val httpClient: HttpClient,
) : GreetingRemoteDataSource {
    override suspend fun fetchGreeting(): GreetingDto =
        httpClient.get(PATH).body()

    override suspend fun pushGreeting(greeting: GreetingDto) {
        httpClient.put(PATH) {
            contentType(ContentType.Application.Json)
            setBody(greeting)
        }
    }

    private companion object {
        const val PATH = "greeting"
    }
}
