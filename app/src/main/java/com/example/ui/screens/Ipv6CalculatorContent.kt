package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.HextetInfo
import com.example.domain.Ipv6Calculation
import com.example.domain.Ipv6Scope
import com.example.ui.theme.LocalSubnetColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.CalculatorUiState
import kotlin.math.roundToInt

private data class Ipv6Preset(val label: String, val address: String, val prefix: Int)

private val IPV6_PRESETS = listOf(
    Ipv6Preset("2001:db8::1", "2001:db8::1", 48),
    Ipv6Preset("fe80::1", "fe80::1", 64),
    Ipv6Preset("fd00::1", "fd00::1", 64),
    Ipv6Preset("::1", "::1", 128)
)

private val IPV6_PREFIX_CHIPS = listOf(32, 48, 56, 64, 128)

@Composable
fun Ipv6CalculatorContent(
    state: CalculatorUiState,
    onIpv6InputChanged: (String) -> Unit,
    onIpv6PresetSelected: (String, Int?) -> Unit,
    onIpv6PrefixChanged: (Int) -> Unit,
    onCopySuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .testTag("ipv6_lazy_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Ipv6InputCard(
                    ipv6Input = state.ipv6Input,
                    ipv6Error = state.ipv6Error,
                    onIpv6InputChanged = onIpv6InputChanged,
                    onPresetSelected = onIpv6PresetSelected
                )
            }

            item {
                Ipv6PrefixCard(
                    prefixLength = state.ipv6PrefixLength,
                    calculation = state.ipv6Calculation,
                    onPrefixChanged = onIpv6PrefixChanged
                )
            }

            item {
                Ipv6HextetMapCard(calculation = state.ipv6Calculation)
            }

            item {
                Ipv6SummarySection(
                    calculation = state.ipv6Calculation,
                    hasError = state.ipv6Error != null,
                    onCopyAll = {
                        clipboardManager.setText(AnnotatedString(state.ipv6Calculation.toClipboardText()))
                        onCopySuccess()
                    }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun Ipv6InputCard(
    ipv6Input: String,
    ipv6Error: String?,
    onIpv6InputChanged: (String) -> Unit,
    onPresetSelected: (String, Int?) -> Unit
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
                    text = "IPv6 Address",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedTextField(
                value = ipv6Input,
                onValueChange = onIpv6InputChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ipv6_address_input"),
                placeholder = {
                    Text(
                        text = "e.g. 2001:db8::1",
                        fontFamily = MonoFontFamily
                    )
                },
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                singleLine = true,
                isError = ipv6Error != null,
                leadingIcon = {
                    Text(
                        text = "v6",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = MonoFontFamily,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                },
                supportingText = if (ipv6Error != null) {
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
                            Text(text = ipv6Error)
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
                Text(
                    text = "Presets:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IPV6_PRESETS.forEach { preset ->
                    AssistChip(
                        onClick = { onPresetSelected(preset.address, preset.prefix) },
                        label = {
                            Text(
                                text = preset.label,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ipv6_preset_${preset.label.replace(':', '_')}")
                    )
                }
            }
        }
    }
}

@Composable
private fun Ipv6PrefixCard(
    prefixLength: Int,
    calculation: Ipv6Calculation,
    onPrefixChanged: (Int) -> Unit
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Prefix Length",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = calculation.slash64CountDisplay?.let { "$it (/64 LANs)" }
                            ?: "${calculation.totalAddressesDisplay} addresses",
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
                        text = "/$prefixLength",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = semanticColors.onNetworkContainer,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("ipv6_prefix_badge")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalIconButton(
                    onClick = { onPrefixChanged((prefixLength - 1).coerceAtLeast(8)) },
                    enabled = prefixLength > 8,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ipv6_prefix_decrement")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Decrease IPv6 prefix length"
                    )
                }

                Slider(
                    value = prefixLength.toFloat(),
                    onValueChange = { onPrefixChanged(it.roundToInt().coerceIn(8, 128)) },
                    valueRange = 8f..128f,
                    colors = SliderDefaults.colors(
                        thumbColor = semanticColors.networkAccent,
                        activeTrackColor = semanticColors.networkAccent,
                        inactiveTrackColor = semanticColors.hostContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ipv6_prefix_slider")
                )

                FilledTonalIconButton(
                    onClick = { onPrefixChanged((prefixLength + 1).coerceAtMost(128)) },
                    enabled = prefixLength < 128,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ipv6_prefix_increment")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Increase IPv6 prefix length"
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IPV6_PREFIX_CHIPS.forEach { preset ->
                    FilterChip(
                        selected = prefixLength == preset,
                        onClick = { onPrefixChanged(preset) },
                        label = {
                            Text(
                                text = "/$preset",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun Ipv6HextetMapCard(calculation: Ipv6Calculation) {
    val semanticColors = LocalSubnetColors.current
    val networkBits = calculation.prefixLength
    val interfaceBits = 128 - networkBits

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
                    text = "128-Bit Hextet & Nibble Map",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${networkBits}P / ${interfaceBits}I",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Ipv6LegendDot(
                    color = semanticColors.networkAccent,
                    container = semanticColors.networkContainer,
                    label = "Prefix ($networkBits bits)"
                )
                Ipv6LegendDot(
                    color = semanticColors.hostAccent,
                    container = semanticColors.hostContainer,
                    label = "Interface ID ($interfaceBits bits)"
                )
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                calculation.hextets.chunked(columns).forEachIndexed { rowIdx, rowHextets ->
                    if (rowIdx == 0) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            calculation.hextets.chunked(columns).forEach { chunk ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    chunk.forEach { hextet ->
                                        HextetCard(
                                            hextet = hextet,
                                            modifier = Modifier.weight(1f)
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
}

@Composable
private fun Ipv6LegendDot(color: Color, container: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(container)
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
private fun HextetCard(
    hextet: HextetInfo,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalSubnetColors.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, semanticColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "H${hextet.index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${hextet.networkBitsCount}/16",
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hextet.networkBitsCount == 16) {
                        semanticColors.networkAccent
                    } else if (hextet.networkBitsCount == 0) {
                        semanticColors.hostAccent
                    } else {
                        semanticColors.warningAccent
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                hextet.nibbles.forEach { nibble ->
                    val bgModifier = when (nibble.networkBitsCount) {
                        4 -> Modifier.background(semanticColors.networkContainer)
                        0 -> Modifier.background(semanticColors.hostContainer)
                        else -> Modifier.background(
                            Brush.horizontalGradient(
                                listOf(semanticColors.networkContainer, semanticColors.hostContainer)
                            )
                        )
                    }
                    val borderColor = when (nibble.networkBitsCount) {
                        4 -> semanticColors.networkAccent.copy(alpha = 0.5f)
                        0 -> semanticColors.hostAccent.copy(alpha = 0.5f)
                        else -> semanticColors.warningAccent.copy(alpha = 0.7f)
                    }
                    val textColor = when (nibble.networkBitsCount) {
                        4 -> semanticColors.onNetworkContainer
                        0 -> semanticColors.onHostContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .then(bgModifier)
                            .border(0.75.dp, borderColor, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = nibble.hexChar.toString(),
                            fontFamily = MonoFontFamily,
                            fontSize = 14.sp,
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

@Composable
private fun Ipv6SummarySection(
    calculation: Ipv6Calculation,
    hasError: Boolean,
    onCopyAll: () -> Unit
) {
    val semanticColors = LocalSubnetColors.current
    val isPrivate = calculation.scope == Ipv6Scope.UNIQUE_LOCAL || calculation.scope == Ipv6Scope.LINK_LOCAL

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "IPv6 Summary",
                style = MaterialTheme.typography.titleMedium
            )
            AnimatedVisibility(visible = hasError) {
                Text(
                    text = "Showing last valid IPv6",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (isPrivate) semanticColors.hostContainer else semanticColors.networkContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isPrivate) Icons.Filled.Lock else Icons.Filled.Public,
                    contentDescription = null,
                    tint = if (isPrivate) semanticColors.onHostContainer else semanticColors.onNetworkContainer,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = calculation.scope.badgeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPrivate) semanticColors.onHostContainer else semanticColors.onNetworkContainer
                )
            }
        }

        Ipv6WideCard("Compressed (RFC 5952)", "${calculation.compressedAddress}/${calculation.prefixLength}", semanticColors.networkAccent)
        Ipv6WideCard("Expanded (128-bit)", calculation.expandedAddress, MaterialTheme.colorScheme.primary)
        Ipv6WideCard("Network Prefix", "${calculation.networkCompressed}/${calculation.prefixLength}", semanticColors.networkAccent)
        Ipv6WideCard("Range Start", calculation.networkExpanded, semanticColors.hostAccent)
        Ipv6WideCard("Range End", calculation.rangeEndExpanded, semanticColors.warningAccent)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Ipv6StatCard(
                label = "Total Addresses",
                value = calculation.totalAddressesDisplay,
                modifier = Modifier.weight(1f)
            )
            Ipv6StatCard(
                label = "/64 Subnets",
                value = calculation.slash64CountDisplay ?: "N/A (> /64)",
                modifier = Modifier.weight(1f)
            )
        }

        Ipv6WideCard("Solicited-Node Multicast", calculation.solicitedNodeMulticast, MaterialTheme.colorScheme.tertiary)

        Button(
            onClick = onCopyAll,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("ipv6_copy_all_button"),
            shape = MaterialTheme.shapes.medium
        ) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Copy All Results",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun Ipv6WideCard(label: String, value: String, accentColor: Color) {
    val semanticColors = LocalSubnetColors.current
    Card(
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
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun Ipv6StatCard(label: String, value: String, modifier: Modifier = Modifier) {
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
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
