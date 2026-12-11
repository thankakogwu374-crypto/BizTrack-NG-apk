package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.entity.BusinessEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.repository.BackupRepository
import com.example.data.repository.BizTrackRepository
import com.example.data.repository.FinancialPeriodReport
import com.example.security.AppPreferencesState
import com.example.security.SessionPreferences
import com.example.util.DateUtils
import com.example.worker.DailyInventoryCheckWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ReportPeriod(val label: String) {
    DAILY("Daily (Today)"),
    WEEKLY("This Week"),
    MONTHLY("This Month"),
    ALL_TIME("All Time")
}

data class ReportsUiState(
    val period: ReportPeriod = ReportPeriod.DAILY,
    val business: BusinessEntity? = null,
    val report: FinancialPeriodReport? = null,
    val debtors: List<CustomerEntity> = emptyList(),
    val totalOutstandingDebtKobo: Long = 0L
)

class ReportsViewModel(private val repository: BizTrackRepository) : ViewModel() {

    private val _period = MutableStateFlow(ReportPeriod.DAILY)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val reportFlow = _period.flatMapLatest { period ->
        val now = System.currentTimeMillis()
        val end = DateUtils.endOfTodayMillis(now)
        val start = when (period) {
            ReportPeriod.DAILY -> DateUtils.startOfTodayMillis(now)
            ReportPeriod.WEEKLY -> DateUtils.startOfWeekMillis(now)
            ReportPeriod.MONTHLY -> DateUtils.startOfMonthMillis(now)
            ReportPeriod.ALL_TIME -> 0L
        }
        repository.observeFinancialReport(start, end)
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        _period,
        repository.observeBusiness(),
        reportFlow,
        repository.observeDebtors(),
        repository.observeTotalOutstandingDebt()
    ) { period, business, report, debtors, totalDebt ->
        ReportsUiState(
            period = period,
            business = business,
            report = report,
            debtors = debtors,
            totalOutstandingDebtKobo = totalDebt
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportsUiState())

    fun selectPeriod(period: ReportPeriod) {
        _period.value = period
    }

    class Factory(private val repository: BizTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(repository) as T
        }
    }
}

data class SettingsUiState(
    val business: BusinessEntity? = null,
    val preferences: AppPreferencesState = AppPreferencesState(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false
)

class SettingsViewModel(
    private val repository: BizTrackRepository,
    private val backupRepository: BackupRepository,
    private val sessionPreferences: SessionPreferences
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _isBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        repository.observeBusiness(),
        sessionPreferences.preferencesFlow,
        _statusMessage,
        _errorMessage,
        _isBusy
    ) { business, prefs, status, error, busy ->
        SettingsUiState(
            business = business,
            preferences = prefs,
            statusMessage = status,
            errorMessage = error,
            isBusy = busy
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun updateBusinessProfile(
        businessName: String,
        ownerName: String,
        phoneNumber: String,
        address: String,
        businessType: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                repository.saveBusinessProfile(businessName, ownerName, phoneNumber, address, businessType)
                _statusMessage.value = "Business profile updated."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Failed to update business profile."
            }
        }
    }

    fun updateCurrencyDisplay(symbol: String, code: String) {
        viewModelScope.launch {
            try {
                repository.updateCurrencySettings(symbol, code)
                _statusMessage.value = "Currency display updated to $symbol ($code)."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Unable to update currency."
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            sessionPreferences.setDarkTheme(enabled)
        }
    }

    fun setupOrChangePin(
        currentPin: String?,
        newPin: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                val business = repository.getBusiness()
                if (business?.pinEnabled == true) {
                    val ok = repository.verifyLocalPin(currentPin.orEmpty())
                    if (!ok) {
                        _errorMessage.value = "Current PIN is incorrect."
                        return@launch
                    }
                }
                repository.setLocalPin(newPin)
                _statusMessage.value = "Security PIN updated."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Could not update PIN."
            }
        }
    }

    fun disablePin(currentPin: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _errorMessage.value = null
            try {
                val ok = repository.verifyLocalPin(currentPin)
                if (!ok) {
                    _errorMessage.value = "Current PIN is incorrect."
                    return@launch
                }
                repository.disablePin()
                _statusMessage.value = "PIN lock disabled."
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Could not disable PIN."
            }
        }
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            try {
                val json = withContext(Dispatchers.IO) { backupRepository.exportToJson() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open backup destination.")
                }
                sessionPreferences.recordBackupTimestamp(System.currentTimeMillis())
                _statusMessage.value = "Offline backup exported successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Backup export failed."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun restoreBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("Could not read backup file.")
                }
                withContext(Dispatchers.IO) {
                    backupRepository.restoreFromJson(json)
                }
                _statusMessage.value = "Backup restored successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Invalid or corrupted backup file."
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun runInventoryAuditNow(context: Context) {
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<DailyInventoryCheckWorker>().build()
        )
        _statusMessage.value = "Offline stock & debt audit scheduled."
    }

    class Factory(
        private val repository: BizTrackRepository,
        private val backupRepository: BackupRepository,
        private val sessionPreferences: SessionPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, backupRepository, sessionPreferences) as T
        }
    }
}
