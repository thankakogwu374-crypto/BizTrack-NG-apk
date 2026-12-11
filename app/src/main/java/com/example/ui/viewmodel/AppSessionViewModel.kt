package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.BusinessEntity
import com.example.data.repository.BizTrackRepository
import com.example.security.AppPreferencesState
import com.example.security.SessionPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppStartupDestination {
    data object Splash : AppStartupDestination
    data object BusinessSetup : AppStartupDestination
    data object CreatePin : AppStartupDestination
    data object VerifyPin : AppStartupDestination
    data object MainApp : AppStartupDestination
}

class AppSessionViewModel(
    private val repository: BizTrackRepository,
    private val sessionPreferences: SessionPreferences
) : ViewModel() {

    val business: StateFlow<BusinessEntity?> = repository.observeBusiness()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val preferences: StateFlow<AppPreferencesState> = sessionPreferences.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferencesState())

    private val _destination = MutableStateFlow<AppStartupDestination>(AppStartupDestination.Splash)
    val destination: StateFlow<AppStartupDestination> = _destination.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            delay(1100L)
            val existing = repository.getBusiness()
            _destination.value = when {
                existing == null -> AppStartupDestination.BusinessSetup
                existing.pinEnabled -> AppStartupDestination.VerifyPin
                else -> AppStartupDestination.MainApp
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun saveInitialBusinessSetup(
        businessName: String,
        ownerName: String,
        phoneNumber: String,
        address: String,
        businessType: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            try {
                repository.saveBusinessProfile(
                    businessName = businessName,
                    ownerName = ownerName,
                    phoneNumber = phoneNumber,
                    address = address,
                    businessType = businessType
                )
                _destination.value = AppStartupDestination.CreatePin
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to save business details."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createInitialPin(pin: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            try {
                repository.setLocalPin(pin)
                _destination.value = AppStartupDestination.MainApp
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to save PIN."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun skipInitialPin() {
        viewModelScope.launch {
            repository.disablePin()
            _destination.value = AppStartupDestination.MainApp
        }
    }

    fun verifyPin(enteredPin: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            try {
                val ok = repository.verifyLocalPin(enteredPin)
                if (ok) {
                    _destination.value = AppStartupDestination.MainApp
                } else {
                    _errorMessage.value = "Incorrect PIN. Please try again."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun lockApp() {
        viewModelScope.launch {
            val current = repository.getBusiness()
            if (current?.pinEnabled == true) {
                _errorMessage.value = null
                _destination.value = AppStartupDestination.VerifyPin
            }
        }
    }

    class Factory(
        private val repository: BizTrackRepository,
        private val sessionPreferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppSessionViewModel(repository, sessionPreferences) as T
        }
    }
}
