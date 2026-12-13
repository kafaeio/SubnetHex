package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Ipv4Math
import com.example.domain.QuizTopic
import com.example.ui.theme.LocalSubnetColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.LearnQuizUiState
import com.example.ui.viewmodel.LearnSubTab
import java.text.NumberFormat
import java.util.Locale

@Composable
fun LearnQuizScreen(
    state: LearnQuizUiState,
    isProUnlocked: Boolean,
    onSubTabSelected: (LearnSubTab) -> Unit,
    onTopicSelected: (QuizTopic) -> Unit,
    onOptionSelected: (String) -> Unit,
    onCheckAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onResetScore: () -> Unit,
    onSelectExamLength: (Int) -> Unit,
    onStartExam: () -> Unit,
    onSelectExamAnswer: (String) -> Unit,
    onPreviousExamQuestion: () -> Unit,
    onNextExamQuestion: () -> Unit,
    onFinishExam: () -> Unit,
    onResetExam: () -> Unit,
    onClearMissedHistory: () -> Unit,
    onUnlockProClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                LearnSubTab.entries.forEachIndexed { index, subTab ->
                    val label = if (subTab.isProFeature && !isProUnlocked) {
                        "${subTab.label} ★"
                    } else {
                        subTab.label
                    }
                    SegmentedButton(
                        selected = state.activeSubTab == subTab,
                        onClick = { onSubTabSelected(subTab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = LearnSubTab.entries.size
                        ),
                        modifier = Modifier.testTag(
                            when (subTab) {
                                LearnSubTab.CHEAT_SHEET -> "subtab_cheat_sheet"
                                LearnSubTab.QUIZ -> "subtab_quiz"
                                LearnSubTab.MOCK_EXAM -> "subtab_mock_exam"
                            }
                        )
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            when (state.activeSubTab) {
                LearnSubTab.CHEAT_SHEET -> CheatSheetContent()
                LearnSubTab.QUIZ -> PracticeQuizContent(
                    state = state,
                    onTopicSelected = onTopicSelected,
                    onOptionSelected = onOptionSelected,
                    onCheckAnswer = onCheckAnswer,
                    onNextQuestion = onNextQuestion,
                    onResetScore = onResetScore
                )
                LearnSubTab.MOCK_EXAM -> MockExamContent(
                    isProUnlocked = isProUnlocked,
                    examState = state.mockExam,
                    missedHistory = state.missedHistory,
                    onSelectExamLength = onSelectExamLength,
                    onStartExam = onStartExam,
                    onSelectAnswer = onSelectExamAnswer,
                    onPreviousQuestion = onPreviousExamQuestion,
                    onNextQuestion = onNextExamQuestion,
                    onFinishExam = onFinishExam,
                    onResetExam = onResetExam,
                    onClearMissedHistory = onClearMissedHistory,
                    onUnlockProClick = {
                        onUnlockProClick("Take timed CCNA / Network+ mock exams and review missed questions with SubnetHex Pro.")
                    }
                )
            }
        }
    }
}

@Composable
private fun CheatSheetContent() {
    val semanticColors = LocalSubnetColors.current
    val maskRows = remember { Ipv4Math.subnetMaskOptions(8, 30) }
    val numberFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = semanticColors.warningAccent
                        )
                        Text(
                            text = "The Magic Number Shortcut",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = semanticColors.warningContainer
                    ) {
                        Text(
                            text = "Magic Number = 256 − Interesting Octet",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }

                    Text(
                        text = "1. Find the subnet mask for your CIDR prefix (e.g. /20 → 255.255.240.0).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "2. Pick the octet where the mask isn't 255 or 0 (or the last 255 on /8, /16, /24). Here Octet 3 = 240.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "3. Subtract from 256: 256 − 240 = 16. Subnets step by 16 in Octet 3 (0, 16, 32, 48...).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Example: 10.45.12.78/20 sits in block 0..15 → Network 10.45.0.0, Broadcast 10.45.15.255.",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = semanticColors.networkAccent
                    )
                }
            }
        }

        item {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = semanticColors.hostAccent
                        )
                        Text(
                            text = "Private IP Ranges (RFC 1918) & Special Blocks",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    CheatRangeRow("Class A Private", "10.0.0.0/8", "10.0.0.0 – 10.255.255.255")
                    CheatRangeRow("Class B Private", "172.16.0.0/12", "172.16.0.0 – 172.31.255.255")
                    CheatRangeRow("Class C Private", "192.168.0.0/16", "192.168.0.0 – 192.168.255.255")
                    HorizontalDivider(color = semanticColors.cardBorder)
                    CheatRangeRow("Loopback", "127.0.0.0/8", "127.0.0.1 localhost testing")
                    CheatRangeRow("Link-Local (APIPA)", "169.254.0.0/16", "Auto-IP when DHCP fails")
                    CheatRangeRow("CGNAT Shared", "100.64.0.0/10", "ISP carrier-grade NAT")
                }
            }
        }

        item {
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
                    Text(
                        text = "IPv6 Prefixes & Compression Rules",
                        style = MaterialTheme.typography.titleMedium
                    )
                    CheatRangeRow("Global Unicast", "2000::/3", "Public internet-routable IPv6")
                    CheatRangeRow("Unique Local (ULA)", "fc00::/7", "Private internal networks (fd00::/8)")
                    CheatRangeRow("Link-Local", "fe80::/10", "Single-link neighbor discovery & SLAAC")
                    CheatRangeRow("Multicast", "ff00::/8", "ff02::1 all nodes · ff02::2 routers")
                    CheatRangeRow("Documentation", "2001:db8::/32", "Reserved for examples & labs")
                    HorizontalDivider(color = semanticColors.cardBorder)
                    CheatRangeRow("ISP / Site / Home", "/32 · /48 · /56", "65,536 /64s in a /48 · 256 /64s in a /56")
                    CheatRangeRow("Standard LAN", "/64", "Required for SLAAC auto-configuration")
                    Text(
                        text = "RFC 5952 Compression: Drop leading zeros in each 16-bit hextet and replace the longest run of two or more all-zero hextets with :: (once per address).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, semanticColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CIDR-to-Subnet Mask Reference (/8 – /30)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CIDR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(0.55f)
                        )
                        Text(
                            text = "Subnet Mask",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1.4f)
                        )
                        Text(
                            text = "Usable Hosts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = semanticColors.cardBorder)
                    maskRows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "/${row.cidr}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.networkAccent,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(0.55f)
                            )
                            Text(
                                text = row.mask,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1.4f)
                            )
                            Text(
                                text = numberFormatter.format(row.usableHosts),
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.hostAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CheatRangeRow(
    title: String,
    cidr: String,
    detail: String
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = detail,
                    fontFamily = MonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = cidr,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PracticeQuizContent(
    state: LearnQuizUiState,
    onTopicSelected: (QuizTopic) -> Unit,
    onOptionSelected: (String) -> Unit,
    onCheckAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    onResetScore: () -> Unit
) {
    val semanticColors = LocalSubnetColors.current
    val question = state.currentQuestion

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quiz_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, semanticColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column {
                            Text(
                                text = "Score",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.score} / ${state.attempted}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = "Streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.streak}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.hostAccent
                            )
                        }
                    }

                    IconButton(
                        onClick = onResetScore,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset quiz score"
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuizTopic.entries.forEach { topic ->
                    FilterChip(
                        selected = state.selectedTopic == topic,
                        onClick = { onTopicSelected(topic) },
                        label = { Text(topic.label) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        item {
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
                            text = "Question #${state.questionNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semanticColors.networkContainer
                        ) {
                            Text(
                                text = question.targetCidrText,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = semanticColors.onNetworkContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = question.prompt,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.testTag("quiz_question_prompt")
                    )
                }
            }
        }

        items(question.options) { option ->
            val index = question.options.indexOf(option)
            val letter = ('A' + index).toString()
            val isSelected = state.selectedOption == option
            val isCorrectOption = option == question.correctAnswer

            val containerColor = when {
                state.isChecked && isCorrectOption -> semanticColors.hostContainer
                state.isChecked && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.errorContainer
                isSelected -> semanticColors.networkContainer
                else -> MaterialTheme.colorScheme.surface
            }

            val borderColor = when {
                state.isChecked && isCorrectOption -> semanticColors.hostAccent
                state.isChecked && isSelected && !isCorrectOption -> MaterialTheme.colorScheme.error
                isSelected -> semanticColors.networkAccent
                else -> semanticColors.cardBorder
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(enabled = !state.isChecked) { onOptionSelected(option) }
                    .testTag("quiz_option_$index"),
                shape = MaterialTheme.shapes.medium,
                color = containerColor,
                border = BorderStroke(if (isSelected || (state.isChecked && isCorrectOption)) 2.dp else 1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = option,
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    if (state.isChecked && isCorrectOption) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Correct answer",
                            tint = semanticColors.hostAccent
                        )
                    } else if (state.isChecked && isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Cancel,
                            contentDescription = "Incorrect choice",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            if (!state.isChecked) {
                Button(
                    onClick = onCheckAnswer,
                    enabled = state.selectedOption != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quiz_check_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(R.string.quiz_check_answer),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Button(
                    onClick = onNextQuestion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quiz_next_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(R.string.quiz_next_question),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        item {
            AnimatedVisibility(visible = state.isChecked) {
                Card(
                    modifier = Modifier.testTag("quiz_explanation_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (state.isCorrect == true) semanticColors.hostAccent else MaterialTheme.colorScheme.error
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (state.isCorrect == true) {
                                    semanticColors.hostAccent
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Text(
                                text = if (state.isCorrect == true) {
                                    "Correct! ${stringResource(R.string.quiz_explanation_title)}"
                                } else {
                                    "Not quite — ${stringResource(R.string.quiz_explanation_title)}"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        question.explanationSteps.forEach { step ->
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
