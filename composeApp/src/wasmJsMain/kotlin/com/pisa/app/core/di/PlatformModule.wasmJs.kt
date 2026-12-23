package com.pisa.app.core.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import com.pisa.app.core.auth.LocalStorageSecretStore
import com.pisa.app.core.auth.SecretStore
import com.pisa.app.core.database.AppDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.w3c.dom.Worker

@Module
actual class PlatformModule {
    @Single
    fun httpClientEngine(): HttpClientEngine = Js.create()

    @Single
    fun secretStore(): SecretStore = LocalStorageSecretStore()

    @Single
    fun databaseBuilder(): RoomDatabase.Builder<AppDatabase> =
        Room.databaseBuilder<AppDatabase>(name = AppDatabase.FILE_NAME)
            .setDriver(WebWorkerSQLiteDriver(createSqliteWorker()))
}

/** Worker script from the local `sqlite-wasm-worker` npm package (composeApp/web-worker). */
@OptIn(ExperimentalWasmJsInterop::class)
private fun createSqliteWorker(): Worker =
    js("""new Worker(new URL("sqlite-wasm-worker/worker.js", import.meta.url))""")
