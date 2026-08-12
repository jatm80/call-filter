package com.jatm.callfilter

import android.app.Application
import com.jatm.callfilter.data.AppDatabase
import com.jatm.callfilter.data.RuleRepository
import com.jatm.callfilter.settings.SettingsRepository

class CallFilterApplication : Application() {
    val database by lazy { AppDatabase.get(this) }
    val ruleRepository by lazy { RuleRepository(database.ruleDao()) }
    val settingsRepository by lazy { SettingsRepository(this) }
}
