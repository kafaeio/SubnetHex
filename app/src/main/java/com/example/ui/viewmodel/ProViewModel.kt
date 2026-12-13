package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.billing.BillingManager
import com.example.billing.BillingUiState
import com.example.data.ProPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ProPreferencesRepository.getInstance(application)
    private val billingManager = BillingManager(application, prefsRepo)

    val isProUnlocked: StateFlow<Boolean> = prefsRepo.isProUnlocked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isProPurchased: StateFlow<Boolean> = prefsRepo.isProPurchased
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isDebugPreviewPro: StateFlow<Boolean> = prefsRepo.isDebugPreviewPro
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val billingState: StateFlow<BillingUiState> = billingManager.billingState

    private val _showUpgradeSheet = MutableStateFlow(false)
    val showUpgradeSheet: StateFlow<Boolean> = _showUpgradeSheet.asStateFlow()

    private val _upgradeReason = MutableStateFlow<String?>(null)
    val upgradeReason: StateFlow<String?> = _upgradeReason.asStateFlow()

    fun openUpgradeSheet(reason: String? = null) {
        _upgradeReason.value = reason
        _showUpgradeSheet.value = true
    }

    fun dismissUpgradeSheet() {
        _showUpgradeSheet.value = false
        billingManager.clearMessage()
    }

    fun launchPurchase(activity: Activity) {
        billingManager.launchProPurchase(activity)
    }

    fun restorePurchases() {
        billingManager.queryExistingPurchases(showFeedback = true)
    }

    fun setDebugPreviewPro(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setDebugPreviewPro(enabled)
        }
    }
}
