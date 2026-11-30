package com.pumpkincoding.starshipdispatch.feature.sector.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pumpkincoding.starshipdispatch.core.domain.game.GameActionError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameError
import com.pumpkincoding.starshipdispatch.core.domain.game.GameRepository
import com.pumpkincoding.starshipdispatch.core.domain.rules.TimeSkipError
import com.pumpkincoding.starshipdispatch.core.domain.util.Result
import com.pumpkincoding.starshipdispatch.core.presentation.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import starshipdispatch.feature.sector.presentation.generated.resources.Res
import starshipdispatch.feature.sector.presentation.generated.resources.scan_error
import starshipdispatch.feature.sector.presentation.generated.resources.scan_planet_locked

/** The Scan screen (GDD 2.3): the sector's planets and Deep Scan, from the current run. */
class ScanViewModel(
    private val repository: GameRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ScanState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.refresh()
            repository.run.collect { run ->
                _state.update { if (run == null) it.copy(isLoading = false, noRun = true, planets = emptyList()) else it.withRun(run) }
            }
        }
    }

    fun onAction(action: ScanAction) {
        when (action) {
            ScanAction.OnDeepScanClick -> deepScan(confirmed = false)
            ScanAction.OnConfirmDeepScan -> deepScan(confirmed = true)
            ScanAction.OnDismissConfirm -> _state.update { it.copy(confirmDeepScan = false) }
            ScanAction.OnErrorShown -> _state.update { it.copy(error = null) }
            ScanAction.OnLockedPlanetClick -> _state.update { it.copy(notice = UiText.Resource(Res.string.scan_planet_locked)) }
            ScanAction.OnNoticeShown -> _state.update { it.copy(notice = null) }
        }
    }

    private fun deepScan(confirmed: Boolean) {
        if (_state.value.isScanning) return
        _state.update { it.copy(isScanning = true, confirmDeepScan = false) }
        viewModelScope.launch {
            val result = repository.deepScan(confirmed)
            _state.update { s ->
                when (result) {
                    is Result.Success -> s.copy(isScanning = false)
                    is Result.Error -> {
                        val needsConfirmation = (result.error as? GameActionError.Refused)?.reason ==
                            GameError.TimeSkip(TimeSkipError.NeedsConfirmation)
                        if (needsConfirmation) {
                            s.copy(isScanning = false, confirmDeepScan = true)
                        } else {
                            s.copy(isScanning = false, error = UiText.Resource(Res.string.scan_error))
                        }
                    }
                }
            }
        }
    }
}
