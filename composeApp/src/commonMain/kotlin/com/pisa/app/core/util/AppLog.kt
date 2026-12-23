package com.pisa.app.core.util

/**
 * Minimal logging to standard output (the Run console on desktop, Logcat on Android, the Xcode console on
 * iOS, the browser console on web). Exists so that failures that are deliberately not shown to the user,
 * such as a failed background sync, are still visible while developing. Never log secrets or tokens.
 */
object AppLog {
    fun info(tag: String, message: String) {
        println("I/$tag: $message")
    }

    fun warn(tag: String, message: String, throwable: Throwable? = null) {
        println("W/$tag: $message")
        if (throwable != null) println(throwable.stackTraceToString())
    }
}
