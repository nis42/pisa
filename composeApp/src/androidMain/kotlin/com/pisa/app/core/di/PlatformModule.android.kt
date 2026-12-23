package com.pisa.app.core.di

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.auth.AndroidKeystoreSecretStore
import com.pisa.app.core.auth.SecretStore
import com.pisa.app.core.database.AppDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.dsl.KoinAppDeclaration

@Module
actual class PlatformModule {
    @Single
    fun httpClientEngine(): HttpClientEngine = OkHttp.create()

    @Single
    fun secretStore(context: Context): SecretStore = AndroidKeystoreSecretStore(context)

    /** [context] is registered by [androidKoinDeclaration]. */
    @Single
    fun databaseBuilder(context: Context): RoomDatabase.Builder<AppDatabase> {
        val appContext = context.applicationContext
        return Room.databaseBuilder<AppDatabase>(
            context = appContext,
            name = appContext.getDatabasePath(AppDatabase.FILE_NAME).absolutePath,
        ).setDriver(BundledSQLiteDriver())
    }
}

/** Android needs the [Context] in Koin for [androidContext]; passed to [com.pisa.app.App]. */
fun androidKoinDeclaration(context: Context): KoinAppDeclaration = {
    androidContext(context.applicationContext)
}
