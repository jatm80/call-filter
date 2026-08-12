package com.jatm.callfilter.screening

import android.telecom.Call
import android.telecom.CallScreeningService
import com.jatm.callfilter.CallFilterApplication
import com.jatm.callfilter.data.BlockedCallEntity
import com.jatm.callfilter.domain.NumberNormaliser
import com.jatm.callfilter.domain.RuleMatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class CallScreeningServiceImpl : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val allow = CallResponse.Builder().setDisallowCall(false).setRejectCall(false).setSkipCallLog(false).setSkipNotification(false).build()
        try {
            val app = application as CallFilterApplication
            val raw = callDetails.handle?.schemeSpecificPart
            val normaliser = NumberNormaliser()
            val number = normaliser.normaliseCompleteNumber(raw.orEmpty())
            val blockPrivate = runBlocking { app.settingsRepository.blockPrivateNumbers.first() }
            if (raw.isNullOrBlank()) {
                respondToCall(callDetails, if (blockPrivate) blockResponse() else allow)
                return
            }
            if (number == null) {
                respondToCall(callDetails, allow)
                return
            }
            val rules = runBlocking { app.ruleRepository.enabledRules() }
            val matched = RuleMatcher().findMatch(number, rules)
            if (matched != null) {
                runBlocking {
                    if (app.settingsRepository.historyEnabled.first()) {
                        app.database.blockedCallDao().insert(BlockedCallEntity(phoneNumber = number, ruleId = matched.id))
                        app.database.blockedCallDao().trimTo()
                    }
                }
                respondToCall(callDetails, blockResponse())
            } else respondToCall(callDetails, allow)
        } catch (_: Exception) { respondToCall(callDetails, allow) }
    }
    private fun blockResponse(): CallResponse = CallResponse.Builder().setDisallowCall(true).setRejectCall(true).setSkipCallLog(false).setSkipNotification(true).build()
}
