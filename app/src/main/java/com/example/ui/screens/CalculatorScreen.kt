package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AddressScope
import com.example.domain.BitInfo
import com.example.domain.SubnetCalculation
import com.example.domain.SubnetMaskOption
import com.example.ui.theme.LocalSubnetColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.CalculatorUiState
import com.example.ui.viewmodel.IpVersionMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val QUICK_PRESET_IPS = listOf("10.0.0.1", "172.16.0.1", "192.168.1.1")

@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    isProUnlocked: Boolean,
    onIpVersionModeChanged: (IpVersionMode) -> Unit,
    onIpInputChanged: (String) -> Unit,
    onPresetSelected: (String) -> Unit,
    onCidrChanged: (Int) -> Unit,
    onIpv6InputChanged: (String) -> Unit,
    onIpv6PresetSelected: (String, Int?) -> Unit,
    onIpv6PrefixChanged: (Int) -> Unit,
    onRouteSummaryInputChanged: (String) -> Unit,
    onRouteSummaryPresetSelected: (String) -> Unit,
    onUnlockProClick: (String) -> Unit,
    onCopySuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val numberFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                IpVersionMode.entries.forEachIndexed { index, mode ->
                    val label = if (mode.isProFeature && !isProUnlocked) {
                        "${mode.label} ★"
                    } else {
                        mode.label
                    }
                    SegmentedButton(
                        selected = state.ipVersionMode == mode,
                        onClick = { onIpVersionModeChanged(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = IpVersionMode.entries.size
                        ),
                        modifier = Modifier.testTag(
                            when (mode) {
                                IpVersionMode.IPV4 -> "mode_ipv4"
                                IpVersionMode.IPV6 -> "mode_ipv6"
                                IpVersionMode.SUMMARIZE -> "mode_summarize"
                            }
                        )
                    ) {
                        Text(
                            text = label,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when (state.ipVersionMode) {
                IpVersionMode.IPV4 -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("calculator_lazy_list"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            IpInputAndPresetsCard(
                                ipInput = state.ipInput,
                                ipError = state.ipError,
                                onIpInputChanged = onIpInputChanged,
                                onPresetSelected = onPresetSelected
                            )
                        }

                        item {
                            CidrAndMaskCard(
                                cidr = state.cidr,
                                calculation = state.calculation,
                                maskOptions = state.maskOptions,
                                onCidrChanged = onCidrChanged,
                                numberFormatter = numberFormatter
                            )
                        }

                        item {
                            BinaryGridVisualizerCard(
                                calculation = state.calculation
                            )
                        }

                        item {
                            SummaryResultsSection(
                                calculation = state.calculation,
                                hasInputError = state.ipError != null,
                                numberFormatter = numberFormatter,
                                onCopyAll = {
                                    clipboardManager.setText(AnnotatedString(state.calculation.toClipboardText()))
                                    onCopySuccess()
                                }
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

                IpVersionMode.IPV6 -> {
                    Ipv6CalculatorContent(
                        state = state,
                        onIpv6InputChanged = onIpv6InputChanged,
                        onIpv6PresetSelected = onIpv6PresetSelected,
                        onIpv6PrefixChanged = onIpv6PrefixChanged,
                        onCopySuccess = onCopySuccess,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                IpVersionMode.SUMMARIZE -> {
                    RouteSummarizerContent(
                        isProUnlocked = isProUnlocked,
                        inputText = state.routeSummaryInput,
                        result = state.routeSummaryResult,
                        onInputChanged = onRouteSummaryInputChanged,
                        onPresetSelected = onRouteSummaryPresetSelected,
                        onUnlockProClick = {
                            onUnlockProClick("Aggregate multiple IPv4 networks into minimal supernets with SubnetHex Pro.")
                        },
                        onCopySuccess = onCopySuccess,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IpInputAndPresetsCard(
    ipInput: String,
    ipError: String?,
    onIpInputChanged: (String) -> Unit,
    onPresetSelected: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lan,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.ipv4_address_label),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedTextField(
                value = ipInput,
                onValueChange = onIpInputChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ip_address_input"),
                placeholder = {
                    Text(
                        text = stringResource(R.string.ipv4_address_hint),
                        fontFamily = MonoFontFamily
                    )
                },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                singleLine = true,
                isError = ipError != null,
                leadingIcon = {
                    Text(
                        text = "IP",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                },
                supportingText = if (ipError != null) {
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
                            Text(text = ipError)
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                shape = MaterialTheme.shapes.medium
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Presets:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                QUICK_PRESET_IPS.forEach { preset ->
                    AssistChip(
                        onClick = { onPresetSelected(preset) },
                        label = {
                            Text(
                                text = preset,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("preset_${preset.replace('.', '_')}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CidrAndMaskCard(
    cidr: Int,
    calculation: SubnetCalculation,
    maskOptions: List<SubnetMaskOption>,
    onCidrChanged: (Int) -> Unit,
    numberFormatter: NumberFormat
) {
    val semanticColors = LocalSubnetColors.current
    var dropdownExpanded by remember { mutableStateOf(false) }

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
                Column {
                    Text(
                        text = stringResource(R.string.cidr_prefix_label),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${numberFormatter.format(calculation.totalUsableHosts)} usable hosts · Block ${calculation.magicNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = semanticColors.networkContainer,
                    border = BorderStroke(1.dp, semanticColors.networkAccent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "/$cidr",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = semanticColors.onNetworkContainer,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("cidr_badge")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { onCidrChanged((cidr - 1).coerceAtLeast(8)) },
                    enabled = cidr > 8,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cidr_decrement_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease CIDR prefix"
                    )
                }

                Slider(
                    value = cidr.toFloat(),
                    onValueChange = { onCidrChanged(it.roundToInt().coerceIn(8, 30)) },
                    valueRange = 8f..30f,
                    steps = 21,
                    colors = SliderDefaults.colors(
                        thumbColor = semanticColors.networkAccent,
                        activeTrackColor = semanticColors.networkAccent,
                        inactiveTrackColor = semanticColors.hostContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cidr_slider")
                )

                FilledTonalIconButton(
                    onClick = { onCidrChanged((cidr + 1).coerceAtMost(30)) },
                    enabled = cidr < 30,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cidr_increment_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase CIDR prefix"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "/8 (Class A)",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "/16 (Class B)",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "/24 (Class C)",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "/30 (PtP)",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = MonoFontFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded }
            ) {
                OutlinedTextField(
                    value = "${calculation.subnetMask} (/$cidr)",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.subnet_mask_dropdown_label)) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("subnet_mask_dropdown"),
                    shape = MaterialTheme.shapes.medium
                )

                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    maskOptions.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "/${option.cidr} · ${option.mask}",
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (option.cidr == cidr) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = "${numberFormatter.format(option.usableHosts)} hosts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                onCidrChanged(option.cidr)
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BinaryGridVisualizerCard(
    calculation: SubnetCalculation
) {
    val semanticColors = LocalSubnetColors.current
    val octetsDecimal = remember(calculation.inputIp) {
        calculation.inputIp.split('.')
    }
    val networkBits = calculation.cidr
    val hostBits = 32 - calculation.cidr

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.binary_grid_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${networkBits}N / ${hostBits}H",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BitLegendItem(
                    color = semanticColors.networkAccent,
                    containerColor = semanticColors.networkContainer,
                    label = "${stringResource(R.string.network_bits_label)} ($networkBits)"
                )
                BitLegendItem(
                    color = semanticColors.hostAccent,
                    containerColor = semanticColors.hostContainer,
                    label = "${stringResource(R.string.host_bits_label)} ($hostBits)"
                )
            }

            // 4 Octet Blocks - 2x2 grid on phones, 4-across on wide tablets
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoByTwo = maxWidth < 620.dp
                if (twoByTwo) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OctetCard(
                                octetNumber = 1,
                                decimalValue = octetsDecimal.getOrElse(0) { "0" },
                                bits = calculation.octetBits[0],
                                isInteresting = calculation.interestingOctetIndex == 1,
                                modifier = Modifier.weight(1f)
                            )
                            OctetCard(
                                octetNumber = 2,
                                decimalValue = octetsDecimal.getOrElse(1) { "0" },
                                bits = calculation.octetBits[1],
                                isInteresting = calculation.interestingOctetIndex == 2,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OctetCard(
                                octetNumber = 3,
                                decimalValue = octetsDecimal.getOrElse(2) { "0" },
                                bits = calculation.octetBits[2],
                                isInteresting = calculation.interestingOctetIndex == 3,
                                modifier = Modifier.weight(1f)
                            )
                            OctetCard(
                                octetNumber = 4,
                                decimalValue = octetsDecimal.getOrElse(3) { "0" },
                                bits = calculation.octetBits[3],
                                isInteresting = calculation.interestingOctetIndex == 4,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (i in 0 until 4) {
                            OctetCard(
                                octetNumber = i + 1,
                                decimalValue = octetsDecimal.getOrElse(i) { "0" },
                                bits = calculation.octetBits[i],
                                isInteresting = calculation.interestingOctetIndex == (i + 1),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BitLegendItem(
    color: Color,
    containerColor: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(2.dp, color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OctetCard(
    octetNumber: Int,
    decimalValue: String,
    bits: List<BitInfo>,
    isInteresting: Boolean,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalSubnetColors.current
    val borderColor = if (isInteresting) {
        semanticColors.warningAccent.copy(alpha = 0.7f)
    } else {
        semanticColors.cardBorder
    }

    Surface(
        modifier = modifier.testTag("octet_card_$octetNumber"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Octet $octetNumber",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isInteresting) semanticColors.warningAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isInteresting) FontWeight.Bold else FontWeight.Medium
                )
                Text(
                    text = decimalValue,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                bits.forEach { bit ->
                    val bgColor by animateColorAsState(
                        targetValue = if (bit.isNetworkBit) {
                            semanticColors.networkContainer
                        } else {
                            semanticColors.hostContainer
                        },
                        animationSpec = tween(180),
                        label = "bitBg"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (bit.isNetworkBit) {
                            semanticColors.onNetworkContainer
                        } else {
                            semanticColors.onHostContainer
                        },
                        animationSpec = tween(180),
                        label = "bitText"
                    )
                    val strokeColor by animateColorAsState(
                        targetValue = if (bit.isNetworkBit) {
                            semanticColors.networkAccent.copy(alpha = 0.45f)
                        } else {
                            semanticColors.hostAccent.copy(alpha = 0.45f)
                        },
                        animationSpec = tween(180),
                        label = "bitBorder"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(bgColor)
                            .border(0.75.dp, strokeColor, RoundedCornerShape(5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bit.value.toString(),
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryResultsSection(
    calculation: SubnetCalculation,
    hasInputError: Boolean,
    numberFormatter: NumberFormat,
    onCopyAll: () -> Unit
) {
    val semanticColors = LocalSubnetColors.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.summary_section_title),
                style = MaterialTheme.typography.titleMedium
            )
            AnimatedVisibility(visible = hasInputError) {
                Text(
                    text = "Showing last valid IP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Class + Private/Public Scope Badges
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BadgePill(
                text = calculation.ipClass,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                icon = Icons.Filled.Lan
            )

            val isPrivate = calculation.addressScope == AddressScope.PRIVATE_RFC1918
            BadgePill(
                text = calculation.addressScope.badgeLabel,
                containerColor = if (isPrivate) semanticColors.hostContainer else semanticColors.networkContainer,
                contentColor = if (isPrivate) semanticColors.onHostContainer else semanticColors.onNetworkContainer,
                icon = if (isPrivate) Icons.Filled.Lock else Icons.Filled.Public
            )
        }

        // Two-column responsive metric cards
        val items = listOf(
            SummaryMetric(
                label = "Network Address",
                value = "${calculation.networkAddress}/${calculation.cidr}",
                accentColor = semanticColors.networkAccent
            ),
            SummaryMetric(
                label = "Broadcast Address",
                value = calculation.broadcastAddress,
                accentColor = semanticColors.warningAccent
            ),
            SummaryMetric(
                label = "First Usable Host",
                value = calculation.firstUsableHost,
                accentColor = semanticColors.hostAccent
            ),
            SummaryMetric(
                label = "Last Usable Host",
                value = calculation.lastUsableHost,
                accentColor = semanticColors.hostAccent
            ),
            SummaryMetric(
                label = "Total Usable Hosts",
                value = numberFormatter.format(calculation.totalUsableHosts),
                subtitle = "${numberFormatter.format(calculation.totalAddresses)} total IPs",
                accentColor = MaterialTheme.colorScheme.primary
            ),
            SummaryMetric(
                label = "Magic Number",
                value = "${calculation.magicNumber}",
                subtitle = "256 - ${calculation.interestingMaskOctet} (Octet ${calculation.interestingOctetIndex})",
                accentColor = semanticColors.warningAccent
            ),
            SummaryMetric(
                label = "Subnet Mask",
                value = calculation.subnetMask,
                accentColor = semanticColors.networkAccent
            ),
            SummaryMetric(
                label = "Wildcard Mask",
                value = calculation.wildcardMask,
                accentColor = MaterialTheme.colorScheme.tertiary
            )
        )

        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { metric ->
                    SummaryMetricCard(
                        metric = metric,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Button(
            onClick = onCopyAll,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("copy_all_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.copy_all_results),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private data class SummaryMetric(
    val label: String,
    val value: String,
    val subtitle: String? = null,
    val accentColor: Color
)

@Composable
private fun SummaryMetricCard(
    metric: SummaryMetric,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalSubnetColors.current
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semanticColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(metric.accentColor)
                )
                Text(
                    text = metric.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = metric.value,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metric.subtitle != null) {
                Text(
                    text = metric.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}
