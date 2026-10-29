package com.pisa.app.core.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js
import org.koin.core.module.Module
import org.koin.dsl.module
import org.w3c.dom.Worker

actual fun platformModule(): Module = module {
    single<HttpClientEngine> { Js.create() }
    single<RoomDatabase.Builder<AppDatabase>> {
        Room.databaseBuilder<AppDatabase>(name = AppDatabase.FILE_NAME)
            .setDriver(WebWorkerSQLiteDriver(createSqliteWorker()))
    }
}

/** Worker script from the local `sqlite-wasm-worker` npm package (composeApp/web-worker). */
@OptIn(ExperimentalWasmJsInterop::class)
private fun createSqliteWorker(): Worker =
    js("""new Worker(new URL("sqlite-wasm-worker/worker.js", import.meta.url))""")
