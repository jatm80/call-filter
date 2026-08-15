package com.jatm.callfilter.screening

import com.jatm.callfilter.data.RuleRepository
import com.jatm.callfilter.domain.Rule
import com.jatm.callfilter.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ScreeningState(
    val blockPrivateNumbers: Boolean = false,
    val historyEnabled: Boolean = true,
    val enabledRules: List<Rule> = emptyList(),
)

/** Keeps call-screening inputs in memory so binder callbacks never wait for disk I/O. */
class ScreeningStateRepository(
    ruleRepository: RuleRepository,
    settingsRepository: SettingsRepository,
    scope: CoroutineScope,
) {
    private val mutableState = MutableStateFlow(ScreeningState())
    val state: StateFlow<ScreeningState> = mutableState.asStateFlow()

    init {
        scope.launch {
            combine(
                settingsRepository.blockPrivateNumbers,
                settingsRepository.historyEnabled,
                ruleRepository.observeRules(),
            ) { blockPrivateNumbers, historyEnabled, rules ->
                ScreeningState(blockPrivateNumbers, historyEnabled, rules.filter { it.enabled })
            }.collect { mutableState.value = it }
        }
    }
}
