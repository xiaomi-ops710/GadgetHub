package com.amiami.gadgethub

import android.app.Application
import com.amiami.gadgethub.util.CrashReportStore

/**
 * Custom Application class installing a global uncaught exception handler that
 * synchronously persists a sanitized crash report for display on next launch.
 */
class GadgetHubApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val record = CrashReportStore.captureFromThrowable(
                    threadName = thread.name,
                    throwable = throwable,
                )
                CrashReportStore.savePendingSync(this@GadgetHubApplication, record)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
