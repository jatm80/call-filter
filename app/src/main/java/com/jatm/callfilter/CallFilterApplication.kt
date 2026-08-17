package com.jatm.callfilter

import android.app.Application
import com.jatm.callfilter.data.AppDatabase
import com.jatm.callfilter.data.BlockedCallEntity
import com.jatm.callfilter.data.RuleRepository
import com.jatm.callfilter.diagnostics.LocalDiagnostics
import com.jatm.callfilter.screening.ScreeningStateRepository
import com.jatm.callfilter.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CallFilterApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database by lazy { AppDatabase.get(this) }
    val ruleRepository by lazy { RuleRepository(database.ruleDao()) }
    val settingsRepository by lazy { SettingsRepository(this) }
    val screeningStateRepository by lazy { ScreeningStateRepository(ruleRepository, settingsRepository, applicationScope) }
    val diagnostics by lazy { LocalDiagnostics(this) }

    override fun onCreate() {
        super.onCreate()
        diagnostics.record("Application started")
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            diagnostics.record("Uncaught exception on ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        // Start loading state before the first screening callback; an unloaded cache fails open.
        screeningStateRepository
    }

    fun recordBlockedCall(phoneNumber: String?, ruleId: Long?) {
        applicationScope.launch {
            try {
                database.blockedCallDao().insert(BlockedCallEntity(phoneNumber = phoneNumber ?: "Private/unknown", ruleId = ruleId))
                database.blockedCallDao().trimTo()
            } catch (exception: Exception) {
                // History must never affect call screening.
                diagnostics.record("Unable to record blocked call", exception)
            }
        }
    }
}
