package com.jatm.callfilter.screening

import android.telecom.Call
import android.telecom.CallScreeningService
import com.jatm.callfilter.CallFilterApplication
import com.jatm.callfilter.domain.NumberNormaliser
import com.jatm.callfilter.domain.RuleMatcher

class CallScreeningServiceImpl : CallScreeningService() {
    private val normaliser = NumberNormaliser()
    private val matcher = RuleMatcher()
    override fun onScreenCall(callDetails: Call.Details) {
        val allow = allowResponse()
        try {
            val app = application as CallFilterApplication
            // State is maintained asynchronously by the application. Never block this callback on storage.
            val state = app.screeningStateRepository.state.value
            val raw = callDetails.handle?.schemeSpecificPart

            if (raw.isNullOrBlank()) {
                if (state.blockPrivateNumbers) recordAndBlock(app, null, null, state.historyEnabled, callDetails) else respondToCall(callDetails, allow)
                return
            }

            val number = normaliser.normaliseCompleteNumber(raw)
            if (number == null) {
                respondToCall(callDetails, allow)
                return
            }

            val matched = matcher.findMatch(number, state.enabledRules)
            if (matched == null) {
                respondToCall(callDetails, allow)
                return
            }

            recordAndBlock(app, number, matched.id, state.historyEnabled, callDetails)
        } catch (exception: Exception) {
            (application as? CallFilterApplication)?.diagnostics?.record("Call screening failed open", exception)
            respondToCall(callDetails, allow)
        }
    }

    private fun recordAndBlock(app: CallFilterApplication, number: String?, ruleId: Long?, historyEnabled: Boolean, callDetails: Call.Details) {
        respondToCall(callDetails, blockResponse())
        if (historyEnabled) app.recordBlockedCall(number, ruleId)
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
