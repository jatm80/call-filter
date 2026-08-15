package com.jatm.callfilter

import android.app.Application
import com.jatm.callfilter.data.AppDatabase
import com.jatm.callfilter.data.BlockedCallEntity
import com.jatm.callfilter.data.RuleRepository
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

    override fun onCreate() {
        super.onCreate()
        // Start loading state before the first screening callback; an unloaded cache fails open.
        screeningStateRepository
    }

    fun recordBlockedCall(phoneNumber: String?, ruleId: Long?) {
        applicationScope.launch {
            try {
                database.blockedCallDao().insert(BlockedCallEntity(phoneNumber = phoneNumber ?: "Private/unknown", ruleId = ruleId))
                database.blockedCallDao().trimTo()
            } catch (_: Exception) {
                // History must never affect call screening.
            }
        }
    }
}
