package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProPreferencesRepository
import com.example.data.SavedVlsmPlan
import com.example.domain.VlanRequirement
import com.example.domain.VlsmExportFormat
import com.example.domain.VlsmExporter
import com.example.domain.VlsmPlanResult
import com.example.domain.VlsmPlanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VlsmUiState(
    val planName: String = "Office Branch LAN",
    val baseBlockInput: String = "192.168.10.0/24",
    val requirements: List<VlanRequirement> = defaultRequirements(),
    val newVlanName: String = "",
    val newVlanHosts: String = "",
    val addError: String? = null,
    val planResult: VlsmPlanResult = VlsmPlanner.plan("192.168.10.0/24", defaultRequirements()),
    val selectedExportFormat: VlsmExportFormat = VlsmExportFormat.CISCO_IOS,
    val savedPlans: List<SavedVlsmPlan> = emptyList()
) {
    val exportedText: String
        get() = VlsmExporter.export(planName, planResult, selectedExportFormat)
}

private fun defaultRequirements(): List<VlanRequirement> = listOf(
    VlanRequirement(id = "vlan-1", name = "Management", requiredHosts = 50),
    VlanRequirement(id = "vlan-2", name = "Cameras", requiredHosts = 20),
    VlanRequirement(id = "vlan-3", name = "Guest Wi-Fi", requiredHosts = 100)
)

class VlsmViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = ProPreferencesRepository.getInstance(application)
    private val _draftState = MutableStateFlow(VlsmUiState())

    val uiState: StateFlow<VlsmUiState> = combine(
        _draftState,
        prefsRepo.savedVlsmPlans
    ) { draft, saved ->
        draft.copy(savedPlans = saved)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VlsmUiState())

    fun onPlanNameChanged(name: String) {
        _draftState.update { it.copy(planName = name.take(36)) }
    }

    fun onBaseBlockChanged(input: String) {
        val sanitized = input.filter { it.isDigit() || it == '.' || it == '/' }.take(18)
        _draftState.update { current ->
            current.copy(
                baseBlockInput = sanitized,
                planResult = VlsmPlanner.plan(sanitized, current.requirements)
            )
        }
    }

    fun onBasePresetSelected(presetBlock: String) {
        _draftState.update { current ->
            current.copy(
                baseBlockInput = presetBlock,
                planResult = VlsmPlanner.plan(presetBlock, current.requirements)
            )
        }
    }

    fun onNewVlanNameChanged(name: String) {
        _draftState.update { it.copy(newVlanName = name.take(28), addError = null) }
    }

    fun onNewVlanHostsChanged(hosts: String) {
        val digits = hosts.filter { it.isDigit() }.take(7)
        _draftState.update { it.copy(newVlanHosts = digits, addError = null) }
    }

    fun addVlan() {
        _draftState.update { current ->
            val trimmedName = current.newVlanName.trim()
            val hosts = current.newVlanHosts.toIntOrNull()
            if (trimmedName.isEmpty()) {
                return@update current.copy(addError = "Enter a department or VLAN name")
            }
            if (hosts == null || hosts <= 0) {
                return@update current.copy(addError = "Enter at least 1 required host")
            }
            val updated = current.requirements + VlanRequirement(
                id = UUID.randomUUID().toString(),
                name = trimmedName,
                requiredHosts = hosts
            )
            current.copy(
                requirements = updated,
                newVlanName = "",
                newVlanHosts = "",
                addError = null,
                planResult = VlsmPlanner.plan(current.baseBlockInput, updated)
            )
        }
    }

    fun removeVlan(id: String) {
        _draftState.update { current ->
            val updated = current.requirements.filterNot { it.id == id }
            current.copy(
                requirements = updated,
                planResult = VlsmPlanner.plan(current.baseBlockInput, updated)
            )
        }
    }

    fun updateVlanHosts(id: String, rawHosts: String) {
        val digits = rawHosts.filter { it.isDigit() }.take(7)
        val newHosts = digits.toIntOrNull() ?: 0
        _draftState.update { current ->
            val updated = current.requirements.map { req ->
                if (req.id == id) req.copy(requiredHosts = newHosts) else req
            }
            current.copy(
                requirements = updated,
                planResult = VlsmPlanner.plan(current.baseBlockInput, updated)
            )
        }
    }

    fun loadSampleScenario() {
        val sample = defaultRequirements()
        _draftState.update {
            it.copy(
                planName = "Office Branch LAN",
                baseBlockInput = "192.168.10.0/24",
                requirements = sample,
                newVlanName = "",
                newVlanHosts = "",
                addError = null,
                planResult = VlsmPlanner.plan("192.168.10.0/24", sample)
            )
        }
    }

    fun onExportFormatSelected(format: VlsmExportFormat) {
        _draftState.update { it.copy(selectedExportFormat = format) }
    }

    fun saveCurrentPlan() {
        val current = _draftState.value
        if (!current.planResult.isValidBase || current.requirements.isEmpty()) return
        val plan = SavedVlsmPlan(
            id = UUID.randomUUID().toString(),
            name = current.planName.ifBlank { "VLSM Plan (${current.baseBlockInput})" },
            baseBlock = current.baseBlockInput,
            requirements = current.requirements,
            savedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            prefsRepo.saveVlsmPlan(plan)
        }
    }

    fun loadSavedPlan(plan: SavedVlsmPlan) {
        _draftState.update { current ->
            current.copy(
                planName = plan.name,
                baseBlockInput = plan.baseBlock,
                requirements = plan.requirements,
                newVlanName = "",
                newVlanHosts = "",
                addError = null,
                planResult = VlsmPlanner.plan(plan.baseBlock, plan.requirements)
            )
        }
    }

    fun deleteSavedPlan(planId: String) {
        viewModelScope.launch {
            prefsRepo.deleteVlsmPlan(planId)
        }
    }
}
