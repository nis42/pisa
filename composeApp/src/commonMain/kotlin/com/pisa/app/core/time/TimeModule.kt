package com.pisa.app.core.time

import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import kotlin.time.Clock

/** Provides the [Clock]; injected instead of calling `Clock.System` so tests can control time. */
@Module
class TimeModule {
    @Single
    fun clock(): Clock = Clock.System
}
