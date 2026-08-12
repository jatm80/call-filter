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
        val allow = allowResponse()
        try {
            val app = application as CallFilterApplication
            val raw = callDetails.handle?.schemeSpecificPart
            val blockPrivate = runBlocking { app.settingsRepository.blockPrivateNumbers.first() }

            if (raw.isNullOrBlank()) {
                if (blockPrivate) recordAndBlock(app, null, null, callDetails) else respondToCall(callDetails, allow)
                return
            }

            val number = NumberNormaliser().normaliseCompleteNumber(raw)
            if (number == null) {
                respondToCall(callDetails, allow)
                return
            }

            val matched = RuleMatcher().findMatch(number, runBlocking { app.ruleRepository.enabledRules() })
            if (matched == null) {
                respondToCall(callDetails, allow)
                return
            }

            recordAndBlock(app, number, matched.id, callDetails)
        } catch (_: Exception) {
            respondToCall(callDetails, allow)
        }
    }

    private fun recordAndBlock(app: CallFilterApplication, number: String?, ruleId: Long?, callDetails: Call.Details) {
        runBlocking {
            if (app.settingsRepository.historyEnabled.first()) {
                app.database.blockedCallDao().insert(BlockedCallEntity(phoneNumber = number ?: "Private/unknown", ruleId = ruleId))
                app.database.blockedCallDao().trimTo()
            }
        }
        respondToCall(callDetails, blockResponse())
    }

    private fun allowResponse(): CallResponse = CallResponse.Builder()
        .setDisallowCall(false)
        .setRejectCall(false)
        .setSkipCallLog(false)
        .setSkipNotification(false)
        .build()

    private fun blockResponse(): CallResponse = CallResponse.Builder()
        .setDisallowCall(true)
        .setRejectCall(true)
        .setSkipCallLog(false)
        .setSkipNotification(true)
        .build()
}
