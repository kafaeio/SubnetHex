package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AllocationStatus
import com.example.domain.UnallocatedBlock
import com.example.domain.VlanRequirement
import com.example.domain.VlsmPlanResult
import com.example.domain.VlsmSubnetAllocation
import com.example.ui.theme.LocalSubnetColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.VlsmUiState
import java.text.NumberFormat
import java.util.Locale

private val BASE_BLOCK_PRESETS = listOf(
    "192.168.10.0/24",
    "172.16.0.0/22",
    "10.0.0.0/16"
)

@Composable
fun VlsmScreen(
    state: VlsmUiState,
    isProUnlocked: Boolean,
    onPlanNameChanged: (String) -> Unit,
    onBaseBlockChanged: (String) -> Unit,
    onBasePresetSelected: (String) -> Unit,
    onNewVlanNameChanged: (String) -> Unit,
    onNewVlanHostsChanged: (String) -> Unit,
    onAddVlan: () -> Unit,
    onRemoveVlan: (String) -> Unit,
    onUpdateVlanHosts: (String, String) -> Unit,
    onResetSample: () -> Unit,
    onSavePlan: () -> Unit,
    onLoadPlan: (com.example.data.SavedVlsmPlan) -> Unit,
    onDeletePlan: (String) -> Unit,
    onExportFormatSelected: (com.example.domain.VlsmExportFormat) -> Unit,
    onCopyExportSuccess: () -> Unit,
    onSaveSuccess: () -> Unit,
    onUnlockProClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val numberFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val semanticColors = LocalSubnetColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("vlsm_lazy_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BaseBlockInputCard(
                    baseBlockInput = state.baseBlockInput,
                    planResult = state.planResult,
                    onBaseBlockChanged = onBaseBlockChanged,
                    onBasePresetSelected = onBasePresetSelected,
                    numberFormatter = numberFormatter
                )
            }

            item {
                AddVlanCard(
                    newName = state.newVlanName,
                    newHosts = state.newVlanHosts,
                    addError = state.addError,
                    requirements = state.requirements,
                    onNameChanged = onNewVlanNameChanged,
                    onHostsChanged = onNewVlanHostsChanged,
                    onAddVlan = onAddVlan,
                    onUpdateVlanHosts = onUpdateVlanHosts,
                    onRemoveVlan = onRemoveVlan,
                    onResetSample = onResetSample
                )
            }

            if (state.planResult.isValidBase) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.vlsm_allocations_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Largest → Smallest",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (state.planResult.allocations.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, semanticColors.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No VLANs added yet",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Add a department and required host count above to carve optimal CIDR blocks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = state.planResult.allocations,
                        key = { _, item -> item.id }
                    ) { index, allocation ->
                        AllocationCard(
                            rank = index + 1,
                            allocation = allocation,
                            numberFormatter = numberFormatter
                        )
                    }
                }

                item {
                    UnallocatedSpaceCard(
                        planResult = state.planResult,
                        numberFormatter = numberFormatter
                    )
                }

                item {
                    VlsmProToolsCard(
                        state = state,
                        isProUnlocked = isProUnlocked,
                        onPlanNameChanged = onPlanNameChanged,
                        onSavePlan = onSavePlan,
                        onLoadPlan = onLoadPlan,
                        onDeletePlan = onDeletePlan,
                        onExportFormatSelected = onExportFormatSelected,
                        onCopyExportSuccess = onCopyExportSuccess,
                        onSaveSuccess = onSaveSuccess,
                        onUnlockProClick = {
                            onUnlockProClick("Save VLSM plans and export Cisco IOS, MikroTik, CSV & Markdown with SubnetHex Pro.")
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BaseBlockInputCard(
    baseBlockInput: String,
    planResult: VlsmPlanResult,
    onBaseBlockChanged: (String) -> Unit,
    onBasePresetSelected: (String) -> Unit,
    numberFormatter: NumberFormat
) {
    val semanticColors = LocalSubnetColors.current
    val focusManager = LocalFocusManager.current

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountTree,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.vlsm_base_label),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedTextField(
                value = baseBlockInput,
                onValueChange = onBaseBlockChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vlsm_base_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.vlsm_base_hint),
                        fontFamily = MonoFontFamily
                    )
                },
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                singleLine = true,
                isError = !planResult.isValidBase,
                supportingText = if (!planResult.isValidBase && planResult.errorMessage != null) {
                    {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(planResult.errorMessage)
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                shape = MaterialTheme.shapes.medium
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BASE_BLOCK_PRESETS.forEach { preset ->
                    AssistChip(
                        onClick = { onBasePresetSelected(preset) },
                        label = {
                            Text(
                                text = preset,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }

            if (planResult.isValidBase) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Base: ${planResult.baseNetworkAddress}/${planResult.baseCidr} (${numberFormatter.format(planResult.baseTotalAddresses)} IPs)",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(planResult.utilizationPercent * 100).toInt()}% used",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (planResult.hasOverflow) {
                                MaterialTheme.colorScheme.error
                            } else {
                                semanticColors.hostAccent
                            }
                        )
                    }

                    LinearProgressIndicator(
                        progress = { planResult.utilizationPercent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (planResult.hasOverflow) {
                            MaterialTheme.colorScheme.error
                        } else {
                            semanticColors.networkAccent
                        },
                        trackColor = semanticColors.hostContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun AddVlanCard(
    newName: String,
    newHosts: String,
    addError: String?,
    requirements: List<VlanRequirement>,
    onNameChanged: (String) -> Unit,
    onHostsChanged: (String) -> Unit,
    onAddVlan: () -> Unit,
    onUpdateVlanHosts: (String, String) -> Unit,
    onRemoveVlan: (String) -> Unit,
    onResetSample: () -> Unit
) {
    val semanticColors = LocalSubnetColors.current
    val focusManager = LocalFocusManager.current

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vlsm_add_title),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onResetSample,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.vlsm_reset_sample),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = onNameChanged,
                    label = { Text(stringResource(R.string.vlsm_name_label)) },
                    placeholder = { Text("e.g. Engineering") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("vlsm_name_input"),
                    shape = MaterialTheme.shapes.medium
                )
                OutlinedTextField(
                    value = newHosts,
                    onValueChange = onHostsChanged,
                    label = { Text("Hosts") },
                    placeholder = { Text("30") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onAddVlan()
                        }
                    ),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("vlsm_hosts_input"),
                    shape = MaterialTheme.shapes.medium
                )
            }

            if (addError != null) {
                Text(
                    text = addError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    onAddVlan()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("vlsm_add_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Department / VLAN",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (requirements.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Requirements (${requirements.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    requirements.forEach { req ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, semanticColors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = req.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = if (req.requiredHosts == 0) "" else req.requiredHosts.toString(),
                                    onValueChange = { onUpdateVlanHosts(req.id, it) },
                                    singleLine = true,
                                    suffix = { Text("hosts", style = MaterialTheme.typography.labelSmall) },
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(126.dp),
                                    shape = MaterialTheme.shapes.small
                                )
                                IconButton(
                                    onClick = { onRemoveVlan(req.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("remove_vlan_${req.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove ${req.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationCard(
    rank: Int,
    allocation: VlsmSubnetAllocation,
    numberFormatter: NumberFormat
) {
    val semanticColors = LocalSubnetColors.current
    val isAllocated = allocation.status == AllocationStatus.ALLOCATED

    Card(
        modifier = Modifier.testTag("vlsm_allocation_$rank"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isAllocated) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAllocated) semanticColors.cardBorder else MaterialTheme.colorScheme.error
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isAllocated) semanticColors.networkContainer else MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = "#$rank",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAllocated) semanticColors.onNetworkContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = allocation.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Requested ${numberFormatter.format(allocation.requiredHosts)} hosts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isAllocated) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = semanticColors.hostContainer
                    ) {
                        Text(
                            text = "/${allocation.cidr} · ${numberFormatter.format(allocation.usableHosts)} usable",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = semanticColors.onHostContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (allocation.status == AllocationStatus.INVALID_REQUIREMENT) {
                                "Invalid host count"
                            } else {
                                "Insufficient space"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isAllocated) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VlsmDetailRow("Network", "${allocation.networkAddress}/${allocation.cidr}")
                        VlsmDetailRow("Subnet Mask", allocation.subnetMask)
                        VlsmDetailRow(
                            "Usable Range",
                            "${allocation.firstUsableHost} – ${allocation.lastUsableHost}"
                        )
                        VlsmDetailRow("Broadcast", allocation.broadcastAddress)
                        VlsmDetailRow(
                            "Spare Capacity",
                            "${numberFormatter.format(allocation.unusedHosts)} unused hosts"
                        )
                    }
                }
            } else {
                Text(
                    text = "Requires a /${allocation.cidr} block (${numberFormatter.format(allocation.totalAddresses)} IPs), which exceeds the remaining space in the base network.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun VlsmDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun UnallocatedSpaceCard(
    planResult: VlsmPlanResult,
    numberFormatter: NumberFormat
) {
    val semanticColors = LocalSubnetColors.current

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vlsm_unallocated_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${numberFormatter.format(planResult.totalRemainingAddresses)} IPs free",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = semanticColors.hostAccent
                )
            }

            if (planResult.unallocatedBlocks.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = semanticColors.hostAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "100% of address space is allocated with zero leftover blocks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                planResult.unallocatedBlocks.forEach { block ->
                    UnallocatedBlockRow(block = block, numberFormatter = numberFormatter)
                }
            }
        }
    }
}

@Composable
private fun UnallocatedBlockRow(
    block: UnallocatedBlock,
    numberFormatter: NumberFormat
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${block.networkAddress}/${block.cidr}",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = block.rangeText,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${numberFormatter.format(block.addressCount)} IPs",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
