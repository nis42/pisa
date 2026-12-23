package com.pisa.app.core.di

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.auth.SecretStore
import com.pisa.app.core.auth.createDesktopSecretStore
import com.pisa.app.core.database.AppDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import java.io.File

@Module
actual class PlatformModule {
    @Single
    fun httpClientEngine(): HttpClientEngine = OkHttp.create()

    @Single
    fun secretStore(): SecretStore = createDesktopSecretStore()

    @Single
    fun databaseBuilder(): RoomDatabase.Builder<AppDatabase> {
        val dbFile = File(System.getProperty("user.home"), ".pisa/${AppDatabase.FILE_NAME}")
        dbFile.parentFile?.mkdirs()
        return Room.databaseBuilder<AppDatabase>(name = dbFile.absolutePath)
            .setDriver(BundledSQLiteDriver())
    }
}
