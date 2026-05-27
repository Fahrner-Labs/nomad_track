package com.fahrnerlabs.nomadtrack.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fahrnerlabs.nomadtrack.domain.model.Visa
import com.fahrnerlabs.nomadtrack.domain.repository.VisaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VisaDetailViewModel(
    private val visaId: Long,
    private val visaRepository: VisaRepository,
) : ViewModel() {

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted.asStateFlow()

    private val refreshTrigger = MutableStateFlow(0)

    val visa: StateFlow<Visa?> = flow {
        refreshTrigger.collect {
            emit(visaRepository.getById(visaId))
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SUBSCRIPTION_TIMEOUT_MS),
        initialValue = null,
    )

    fun refresh() {
        refreshTrigger.value = refreshTrigger.value + 1
    }

    fun delete() {
        viewModelScope.launch {
            visaRepository.deleteById(visaId)
            _deleted.value = true
        }
    }

    private companion object {
        const val SUBSCRIPTION_TIMEOUT_MS = 5_000L
    }
}
