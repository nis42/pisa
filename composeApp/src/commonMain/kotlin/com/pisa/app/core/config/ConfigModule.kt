package com.pisa.app.core.config

import com.pisa.app.BuildKonfig
import org.koin.core.module.Module
import org.koin.dsl.module

/** Exposes the generated [BuildKonfig] values as an injectable [AppConfig]. */
val configModule: Module = module {
    single { AppConfig(apiBaseUrl = BuildKonfig.API_BASE_URL) }
}
