package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MissedQuizRecord
import com.example.ui.theme.LocalSubnetColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.ExamPhase
import com.example.ui.viewmodel.MockExamState
import java.util.Locale

@Composable
fun MockExamContent(
    isProUnlocked: Boolean,
    examState: MockExamState,
    missedHistory: List<MissedQuizRecord>,
    onSelectExamLength: (Int) -> Unit,
    onStartExam: () -> Unit,
    onSelectAnswer: (String) -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextQuestion: () -> Unit,
    onFinishExam: () -> Unit,
    onResetExam: () -> Unit,
    onClearMissedHistory: () -> Unit,
    onUnlockProClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalSubnetColors.current

    if (!isProUnlocked) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, semanticColors.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Timed CCNA / Network+ Mock Exam (Pro)",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = "Simulate real certification exam pressure with 10 or 20 mixed IPv4 & IPv6 questions under a countdown timer, plus persistent missed-question review.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onUnlockProClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("unlock_mock_exam_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock SubnetHex Pro")
                    }
                }
            }
        }
        return
    }

    when (examState.phase) {
        ExamPhase.SETUP -> {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("mock_exam_setup_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Timed Certification Drill",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Mixes IPv4 subnetting, Magic Number math, and IPv6 prefix/compression questions. Passing score: 80%.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                FilterChip(
                                    selected = examState.questionCount == 10,
                                    onClick = { onSelectExamLength(10) },
                                    label = { Text("10 Questions · 5:00") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                FilterChip(
                                    selected = examState.questionCount == 20,
                                    onClick = { onSelectExamLength(20) },
                                    label = { Text("20 Questions · 10:00") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }

                            Button(
                                onClick = onStartExam,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("start_mock_exam_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Timed Exam")
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Missed Question Review (${missedHistory.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (missedHistory.isNotEmpty()) {
                            IconButton(
                                onClick = onClearMissedHistory,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear missed history",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (missedHistory.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, semanticColors.cardBorder)
                        ) {
                            Text(
                                text = "No missed questions logged yet. Any missed Practice Quiz or Mock Exam questions will appear here for targeted review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(missedHistory) { rec ->
                        MissedHistoryCard(record = rec)
                    }
                }
            }
        }

        ExamPhase.RUNNING -> {
            val question = examState.questions[examState.currentIndex]
            val selectedOpt = examState.answers[examState.currentIndex]
            val progress = (examState.currentIndex + 1).toFloat() / examState.questions.size.toFloat()

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("mock_exam_running_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${examState.currentIndex + 1} of ${examState.questions.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (examState.remainingSeconds <= 60) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                semanticColors.networkContainer
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = formatSeconds(examState.remainingSeconds),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                item {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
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
                                text = question.targetCidrText,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = question.prompt,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.testTag("exam_question_prompt")
                            )
                        }
                    }
                }

                items(question.options) { opt ->
                    val idx = question.options.indexOf(opt)
                    val isSelected = selectedOpt == opt
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelectAnswer(opt) }
                            .testTag("exam_option_$idx"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) semanticColors.networkContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) semanticColors.networkAccent else semanticColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ('A' + idx).toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = opt,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPreviousQuestion,
                            enabled = examState.currentIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Previous")
                        }
                        if (examState.currentIndex < examState.questions.lastIndex) {
                            Button(
                                onClick = onNextQuestion,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("exam_next_button")
                            ) {
                                Text("Next")
                            }
                        } else {
                            Button(
                                onClick = onFinishExam,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("exam_submit_button")
                            ) {
                                Text("Submit Exam")
                            }
                        }
                    }
                }
            }
        }

        ExamPhase.FINISHED -> {
            val total = examState.results.size.coerceAtLeast(1)
            val correctCount = examState.results.count { it.isCorrect }
            val percent = (correctCount * 100) / total
            val passed = percent >= 80
            val missedList = examState.results.filterNot { it.isCorrect }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("mock_exam_results_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (passed) semanticColors.hostContainer else MaterialTheme.colorScheme.errorContainer
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (passed) semanticColors.hostAccent else MaterialTheme.colorScheme.error
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
                                    contentDescription = null,
                                    tint = if (passed) semanticColors.hostAccent else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = if (passed) "Exam Passed! ($percent%)" else "Needs Review ($percent%)",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$correctCount / $total correct" + if (examState.timedOut) " · Time expired" else "",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = onResetExam,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("New Mock Exam")
                    }
                }

                if (missedList.isNotEmpty()) {
                    item {
                        Text(
                            text = "Missed Questions (${missedList.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(missedList) { item ->
                        MissedHistoryCard(
                            record = MissedQuizRecord(
                                prompt = item.question.prompt,
                                chosenAnswer = item.selectedOption ?: "Skipped",
                                correctAnswer = item.question.correctAnswer,
                                explanationSteps = item.question.explanationSteps,
                                timestampMillis = 0L
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissedHistoryCard(record: MissedQuizRecord) {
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = record.prompt,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Your answer: ${record.chosenAnswer}",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Text(
                text = "Correct answer: ${record.correctAnswer}",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = semanticColors.hostAccent
            )
            record.explanationSteps.forEach { step ->
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
