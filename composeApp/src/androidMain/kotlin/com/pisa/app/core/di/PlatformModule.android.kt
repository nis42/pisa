package com.pisa.app.core.di

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.pisa.app.core.database.AppDatabase
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<HttpClientEngine> { OkHttp.create() }
    single<RoomDatabase.Builder<AppDatabase>> {
        val context = androidContext().applicationContext
        Room.databaseBuilder<AppDatabase>(
            context = context,
            name = context.getDatabasePath(AppDatabase.FILE_NAME).absolutePath,
        ).setDriver(BundledSQLiteDriver())
    }
}

/** Android needs the [Context] in Koin for [androidContext]; passed to [com.pisa.app.App]. */
fun androidKoinDeclaration(context: Context): KoinAppDeclaration = {
    androidContext(context.applicationContext)
}
