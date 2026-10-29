package com.pisa.app.feature.greeting.fake

import com.pisa.app.feature.greeting.data.remote.GreetingDto
import com.pisa.app.feature.greeting.data.remote.GreetingRemoteDataSource

/** Simulates the backend; set [isOnline] to `false` to make every call fail. */
class FakeGreetingRemoteDataSource(var serverGreeting: GreetingDto) : GreetingRemoteDataSource {
    var isOnline: Boolean = true
    val pushed: MutableList<GreetingDto> = mutableListOf()

    override suspend fun fetchGreeting(): GreetingDto {
        ensureOnline()
        return serverGreeting
    }

    override suspend fun pushGreeting(greeting: GreetingDto) {
        ensureOnline()
        pushed += greeting
        serverGreeting = greeting
    }

    private fun ensureOnline() {
        if (!isOnline) throw IllegalStateException("offline")
    }
}
