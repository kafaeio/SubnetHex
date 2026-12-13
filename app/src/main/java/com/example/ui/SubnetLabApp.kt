package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.ProUpgradeSheet
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.LearnQuizScreen
import com.example.ui.screens.VlsmScreen
import com.example.ui.theme.LocalSubnetColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.CalculatorViewModel
import com.example.ui.viewmodel.LearnQuizViewModel
import com.example.ui.viewmodel.ProViewModel
import com.example.ui.viewmodel.VlsmViewModel
import kotlinx.coroutines.launch

enum class AppTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CALCULATOR(
        titleRes = R.string.nav_calculator,
        selectedIcon = Icons.Filled.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_tab_calculator"
    ),
    VLSM(
        titleRes = R.string.nav_vlsm,
        selectedIcon = Icons.Filled.AccountTree,
        unselectedIcon = Icons.Outlined.AccountTree,
        testTag = "nav_tab_vlsm"
    ),
    LEARN_QUIZ(
        titleRes = R.string.nav_learn,
        selectedIcon = Icons.Filled.School,
        unselectedIcon = Icons.Outlined.School,
        testTag = "nav_tab_learn"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubnetLabApp(
    themeMode: ThemeMode,
    onCycleThemeMode: () -> Unit,
    calculatorViewModel: CalculatorViewModel = viewModel(),
    vlsmViewModel: VlsmViewModel = viewModel(),
    learnQuizViewModel: LearnQuizViewModel = viewModel(),
    proViewModel: ProViewModel = viewModel()
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.CALCULATOR) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val semanticColors = LocalSubnetColors.current

    val calcState by calculatorViewModel.uiState.collectAsStateWithLifecycle()
    val vlsmState by vlsmViewModel.uiState.collectAsStateWithLifecycle()
    val learnQuizState by learnQuizViewModel.uiState.collectAsStateWithLifecycle()

    val isProUnlocked by proViewModel.isProUnlocked.collectAsStateWithLifecycle()
    val isProPurchased by proViewModel.isProPurchased.collectAsStateWithLifecycle()
    val isDebugPreviewPro by proViewModel.isDebugPreviewPro.collectAsStateWithLifecycle()
    val billingState by proViewModel.billingState.collectAsStateWithLifecycle()
    val showUpgradeSheet by proViewModel.showUpgradeSheet.collectAsStateWithLifecycle()
    val upgradeReason by proViewModel.upgradeReason.collectAsStateWithLifecycle()

    fun showToastMessage(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = selectedTab != AppTab.CALCULATOR) {
        selectedTab = AppTab.CALCULATOR
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "IPv4 · IPv6",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isProUnlocked) {
                                semanticColors.hostContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isProUnlocked) semanticColors.hostAccent else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { proViewModel.openUpgradeSheet(null) }
                                .testTag("pro_upgrade_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isProUnlocked) Icons.Filled.CheckCircle else Icons.Filled.WorkspacePremium,
                                    contentDescription = if (isProUnlocked) "SubnetHex Pro active" else "Upgrade to SubnetHex Pro",
                                    tint = if (isProUnlocked) semanticColors.hostAccent else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isProUnlocked) "Pro ✓" else "PRO",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isProUnlocked) semanticColors.onHostContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        IconButton(
                            onClick = onCycleThemeMode,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = when (themeMode) {
                                    ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                    ThemeMode.LIGHT -> Icons.Filled.LightMode
                                    ThemeMode.DARK -> Icons.Filled.DarkMode
                                },
                                contentDescription = stringResource(R.string.theme_toggle_desc)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    selectedTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    selectedTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    AppTab.CALCULATOR -> CalculatorScreen(
                        state = calcState,
                        isProUnlocked = isProUnlocked,
                        onIpVersionModeChanged = calculatorViewModel::onIpVersionModeChanged,
                        onIpInputChanged = calculatorViewModel::onIpInputChanged,
                        onPresetSelected = calculatorViewModel::onPresetSelected,
                        onCidrChanged = calculatorViewModel::onCidrChanged,
                        onIpv6InputChanged = calculatorViewModel::onIpv6InputChanged,
                        onIpv6PresetSelected = calculatorViewModel::onIpv6PresetSelected,
                        onIpv6PrefixChanged = calculatorViewModel::onIpv6PrefixChanged,
                        onRouteSummaryInputChanged = calculatorViewModel::onRouteSummaryInputChanged,
                        onRouteSummaryPresetSelected = calculatorViewModel::loadRouteSummaryPreset,
                        onUnlockProClick = proViewModel::openUpgradeSheet,
                        onCopySuccess = {
                            showToastMessage(context.getString(R.string.copied_snackbar))
                        },
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.VLSM -> VlsmScreen(
                        state = vlsmState,
                        isProUnlocked = isProUnlocked,
                        onPlanNameChanged = vlsmViewModel::onPlanNameChanged,
                        onBaseBlockChanged = vlsmViewModel::onBaseBlockChanged,
                        onBasePresetSelected = vlsmViewModel::onBasePresetSelected,
                        onNewVlanNameChanged = vlsmViewModel::onNewVlanNameChanged,
                        onNewVlanHostsChanged = vlsmViewModel::onNewVlanHostsChanged,
                        onAddVlan = vlsmViewModel::addVlan,
                        onRemoveVlan = vlsmViewModel::removeVlan,
                        onUpdateVlanHosts = vlsmViewModel::updateVlanHosts,
                        onResetSample = vlsmViewModel::loadSampleScenario,
                        onSavePlan = vlsmViewModel::saveCurrentPlan,
                        onLoadPlan = { plan ->
                            vlsmViewModel.loadSavedPlan(plan)
                            showToastMessage("Loaded \"${plan.name}\"")
                        },
                        onDeletePlan = vlsmViewModel::deleteSavedPlan,
                        onExportFormatSelected = vlsmViewModel::onExportFormatSelected,
                        onCopyExportSuccess = {
                            showToastMessage("Export copied to clipboard")
                        },
                        onSaveSuccess = {
                            showToastMessage("VLSM plan saved")
                        },
                        onUnlockProClick = proViewModel::openUpgradeSheet,
                        modifier = Modifier.weight(1f)
                    )

                    AppTab.LEARN_QUIZ -> LearnQuizScreen(
                        state = learnQuizState,
                        isProUnlocked = isProUnlocked,
                        onSubTabSelected = learnQuizViewModel::onSubTabSelected,
                        onTopicSelected = learnQuizViewModel::onTopicSelected,
                        onOptionSelected = learnQuizViewModel::onOptionSelected,
                        onCheckAnswer = learnQuizViewModel::checkAnswer,
                        onNextQuestion = learnQuizViewModel::nextQuestion,
                        onResetScore = learnQuizViewModel::resetScore,
                        onSelectExamLength = learnQuizViewModel::selectExamLength,
                        onStartExam = learnQuizViewModel::startMockExam,
                        onSelectExamAnswer = learnQuizViewModel::selectExamAnswer,
                        onPreviousExamQuestion = learnQuizViewModel::previousExamQuestion,
                        onNextExamQuestion = learnQuizViewModel::nextExamQuestion,
                        onFinishExam = { learnQuizViewModel.finishMockExam(timedOut = false) },
                        onResetExam = learnQuizViewModel::resetMockExamToSetup,
                        onClearMissedHistory = learnQuizViewModel::clearMissedHistory,
                        onUnlockProClick = proViewModel::openUpgradeSheet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showUpgradeSheet) {
        ProUpgradeSheet(
            isProUnlocked = isProUnlocked,
            isProPurchased = isProPurchased,
            isDebugPreviewPro = isDebugPreviewPro,
            billingState = billingState,
            upgradeReason = upgradeReason,
            onDismiss = proViewModel::dismissUpgradeSheet,
            onPurchaseClick = {
                context.findActivity()?.let { activity ->
                    proViewModel.launchPurchase(activity)
                }
            },
            onRestoreClick = proViewModel::restorePurchases,
            onDebugPreviewToggle = proViewModel::setDebugPreviewPro
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
